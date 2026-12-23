package com.maiavision.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.maiavision.chess.Move
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

data class CloudEvalResult(
    val recommendation: EngineMoveRecommendation,
    val threatMove: Move? = null,
    val altRecommendations: List<EngineMoveRecommendation> = emptyList(),
    val pvLine: List<String> = emptyList()
)

/**
 * Online Cloud Stockfish analyzer using:
 * 1. Lichess Cloud Eval API (free, depth 30-50, instant for known positions)
 * 2. Stockfish.online REST API fallback (depth 14 for novel positions)
 *
 * Returns null immediately when offline or on timeout so EngineCoordinator
 * seamlessly falls back to the local offline Stockfish binary.
 */
class CloudStockfishEngine(private val context: Context) {

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun analyze(fen: String, depth: Int = 14): CloudEvalResult? = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) return@withContext null

        // 1. Try Lichess Cloud Eval first (ultra-fast depth 30+ cache)
        queryLichessCloudEval(fen, timeoutMs = 850)?.let { return@withContext it }

        // 2. Fallback to Stockfish.online API only when local Stockfish is unavailable
        queryStockfishOnline(fen, depth.coerceIn(10, 15))
    }

    /**
     * Ultra-fast Lichess Cloud Eval lookup (500ms budget) used in parallel with Local Stockfish
     * during Blitz & Rapid so novel positions NEVER stall waiting on cloud APIs.
     */
    suspend fun queryLichessFast(fen: String, timeoutMs: Int = 500): CloudEvalResult? = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) return@withContext null
        queryLichessCloudEval(fen, timeoutMs = timeoutMs)
    }

    private fun queryLichessCloudEval(fen: String, timeoutMs: Int = 850): CloudEvalResult? {
        return try {
            val encodedFen = URLEncoder.encode(fen, "UTF-8")
            val url = URL("https://lichess.org/api/cloud-eval?fen=$encodedFen&multiPv=3")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MaiaVision-Android/2.0")
            }
            try {
                if (conn.responseCode != 200) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val pvs = json.optJSONArray("pvs") ?: return null
                if (pvs.length() == 0) return null
                val pv0 = pvs.getJSONObject(0)
                val movesStr = pv0.optString("moves", "").trim()
                val moveTokens = movesStr.split(' ').filter { it.isNotBlank() }
                val bestMove = moveTokens.firstOrNull()?.let { Move.fromUci(it) } ?: return null
                val threatMove = moveTokens.getOrNull(1)?.let { Move.fromUci(it) }

                val cp = if (pv0.has("cp")) pv0.getInt("cp") else null
                val mate = if (pv0.has("mate")) pv0.getInt("mate") else null
                val tag = formatEvalTag(cp, mate)

                val alts = ArrayList<EngineMoveRecommendation>(2)
                for (i in 1 until minOf(pvs.length(), 3)) {
                    val pvi = pvs.optJSONObject(i) ?: continue
                    val altTokens = pvi.optString("moves", "").trim().split(' ').filter { it.isNotBlank() }
                    val altMove = altTokens.firstOrNull()?.let { Move.fromUci(it) } ?: continue
                    val altCp = if (pvi.has("cp")) pvi.getInt("cp") else null
                    val altMate = if (pvi.has("mate")) pvi.getInt("mate") else null
                    alts.add(
                        EngineMoveRecommendation(
                            source = EngineSource.STOCKFISH,
                            move = altMove,
                            tagText = formatEvalTag(altCp, altMate),
                            centipawns = altCp,
                            mateIn = altMate
                        )
                    )
                }

                CloudEvalResult(
                    recommendation = EngineMoveRecommendation(
                        source = EngineSource.STOCKFISH,
                        move = bestMove,
                        tagText = tag,
                        centipawns = cp,
                        mateIn = mate
                    ),
                    threatMove = threatMove,
                    altRecommendations = alts,
                    pvLine = moveTokens.take(3)
                )
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.d(TAG, "Lichess cloud-eval miss/timeout: ${e.message}")
            null
        }
    }

    private fun queryStockfishOnline(fen: String, depth: Int): CloudEvalResult? {
        return try {
            val encodedFen = URLEncoder.encode(fen, "UTF-8")
            val url = URL("https://stockfish.online/api/s/v2.php?fen=$encodedFen&depth=$depth")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 1300
                readTimeout = 1800
                requestMethod = "GET"
                setRequestProperty("User-Agent", "MaiaVision-Android/2.0")
            }
            try {
                if (conn.responseCode != 200) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                if (!json.optBoolean("success", false)) return null

                // "bestmove e2e4 ponder e7e5"
                val bestMoveRaw = json.optString("bestmove", "")
                val parts = bestMoveRaw.split(' ').filter { it.isNotBlank() }
                val uci = if (parts.firstOrNull() == "bestmove") parts.getOrNull(1) else parts.firstOrNull()
                val bestMove = uci?.let { Move.fromUci(it) } ?: return null

                val contTokens = json.optString("continuation", "").trim().split(' ')
                val threatMove = contTokens.getOrNull(1)?.let { Move.fromUci(it) }

                val mate = if (!json.isNull("mate")) json.optInt("mate") else null
                val evalPawns = if (!json.isNull("evaluation")) json.optDouble("evaluation") else Double.NaN
                val cp = if (!evalPawns.isNaN()) (evalPawns * 100.0).toInt() else null

                CloudEvalResult(
                    recommendation = EngineMoveRecommendation(
                        source = EngineSource.STOCKFISH,
                        move = bestMove,
                        tagText = formatEvalTag(cp, mate),
                        centipawns = cp,
                        mateIn = mate
                    ),
                    threatMove = threatMove,
                    pvLine = contTokens.filter { it.isNotBlank() }.take(3)
                )
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.d(TAG, "Stockfish.online timeout/error: ${e.message}")
            null
        }
    }

    private fun formatEvalTag(cp: Int?, mate: Int?): String {
        if (mate != null) {
            return if (mate > 0) "+M$mate" else "-M${abs(mate)}"
        }
        if (cp != null) {
            return String.format("%+.1f", cp / 100.0)
        }
        return "☁SF"
    }

    companion object {
        private const val TAG = "CloudStockfishEngine"
    }
}
