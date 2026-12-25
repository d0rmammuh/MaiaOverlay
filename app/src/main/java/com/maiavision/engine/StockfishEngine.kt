package com.maiavision.engine

import android.util.Log
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class StockfishOutput(
    val recommendation: EngineMoveRecommendation,
    val threatMove: Move? = null,
    val altRecommendations: List<EngineMoveRecommendation> = emptyList(),
    val pvLine: List<String> = emptyList()
)

private data class PvLineData(
    val moveUci: String,
    val replyUci: String?,
    val pvMoves: List<String>,
    val cp: Int?,
    val mate: Int?
)

/**
 * Manages the native Stockfish binary packaged in `nativeLibraryDir/libstockfish.so`
 * (compatible with Android 10+ W^X security rules).
 *
 * v19.2 Pro Hardening:
 * - Dedicated [writeLock] around all UCI writes so `stop` never interleaves with `position fen`.
 * - Mandatory `isready` / `readyok` barrier before every search so cancelled Bullet/Blitz
 *   searches can NEVER leak a stale `info` or `bestmove` into the next position.
 * - Auto-scaled 64 MB Hash on high-RAM devices (e.g., OnePlus Pad 4) for sharper MultiPV-3 tactics.
 */
class StockfishEngine : AutoCloseable {

    private val mutex = Mutex()
    private val writeLock = Any()
    private var process: Process? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private val isSearching = AtomicBoolean(false)
    private var currentMultiPv: Int = 3
    private var currentLimitStrength: Boolean = false
    private var currentUciElo: Int = 3190

    val isRunning: Boolean get() = process?.isAlive == true

    suspend fun start(binaryFile: File): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (process?.isAlive == true) return@withLock true
            if (!binaryFile.exists() || !binaryFile.canExecute()) {
                Log.w(TAG, "Stockfish binary missing or not executable: ${binaryFile.absolutePath}")
                return@withLock false
            }

            try {
                val proc = ProcessBuilder(binaryFile.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val br = BufferedReader(InputStreamReader(proc.inputStream))
                val bw = BufferedWriter(OutputStreamWriter(proc.outputStream))

                process = proc
                reader = br
                writer = bw

                sendLine(bw, "uci")
                if (!waitForToken(br, "uciok", 3_000L)) {
                    stopProcessInternal()
                    return@withLock false
                }

                val cores = Runtime.getRuntime().availableProcessors()
                val threads = (cores / 2).coerceIn(2, 4)
                val hashMb = if (Runtime.getRuntime().maxMemory() >= 256L * 1024L * 1024L) 64 else 32
                sendLine(bw, "setoption name Threads value $threads")
                sendLine(bw, "setoption name Hash value $hashMb")
                sendLine(bw, "setoption name MultiPV value 3")
                currentMultiPv = 3
                sendLine(bw, "isready")
                if (!waitForToken(br, "readyok", 3_000L)) {
                    stopProcessInternal()
                    return@withLock false
                }

                Log.i(TAG, "Stockfish UCI engine started (threads=$threads, Hash=${hashMb}MB, MultiPV=3)")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start Stockfish process", e)
                stopProcessInternal()
                false
            }
        }
    }

    fun cancelActiveSearch() {
        if (isSearching.get()) {
            synchronized(writeLock) {
                try {
                    writer?.let {
                        it.write("stop\n")
                        it.flush()
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    suspend fun analyze(
        fen: String,
        sideToMove: Color,
        depth: Int,
        moveTimeMs: Int,
        useMoveTime: Boolean,
        multiPv: Int = 3,
        fullStrength: Boolean = true,
        customElo: Int = 3190,
        legalMoves: Set<Move>? = null
    ): StockfishOutput? = withContext(Dispatchers.IO) {
        cancelActiveSearch()
        mutex.withLock {
            val br = reader ?: return@withLock null
            val bw = writer ?: return@withLock null
            if (process?.isAlive != true) {
                stopProcessInternal()
                return@withLock null
            }

            try {
                // UCI Barrier: drain any leftover lines from a cancelled previous search
                sendLine(bw, "isready")
                if (!waitForToken(br, "readyok", 1_200L)) {
                    Log.w(TAG, "Stockfish readyok timeout before search; restarting process on next request")
                    stopProcessInternal()
                    return@withLock null
                }

                val desiredPv = multiPv.coerceIn(1, 3)
                var optionsDirty = false
                if (desiredPv != currentMultiPv) {
                    sendLine(bw, "setoption name MultiPV value $desiredPv")
                    currentMultiPv = desiredPv
                    optionsDirty = true
                }
                val desiredLimit = !fullStrength
                val desiredElo = customElo.coerceIn(1320, 3190)
                if (desiredLimit != currentLimitStrength) {
                    sendLine(bw, "setoption name UCI_LimitStrength value ${if (desiredLimit) "true" else "false"}")
                    currentLimitStrength = desiredLimit
                    optionsDirty = true
                }
                if (desiredLimit && desiredElo != currentUciElo) {
                    sendLine(bw, "setoption name UCI_Elo value $desiredElo")
                    currentUciElo = desiredElo
                    optionsDirty = true
                }
                if (optionsDirty) {
                    sendLine(bw, "isready")
                    if (!waitForToken(br, "readyok", 1_200L)) {
                        stopProcessInternal()
                        return@withLock null
                    }
                }

                isSearching.set(true)
                sendLine(bw, "position fen $fen")
                val goCmd = if (useMoveTime) {
                    "go movetime ${moveTimeMs.coerceIn(90, 5000)} depth ${depth.coerceIn(8, 24)}"
                } else {
                    "go depth ${depth.coerceIn(6, 24)}"
                }
                sendLine(bw, goCmd)

                val pvMap = LinkedHashMap<Int, PvLineData>(4)
                var bestMoveUci: String? = null
                var ponderUci: String? = null

                var hitEof = false
                while (true) {
                    val line = br.readLine()
                    if (line == null) { hitEof = true; break }
                    if (line.startsWith("info ") && line.contains(" pv ")) {
                        parseInfoPvLine(line)?.let { (pvIdx, data) ->
                            pvMap[pvIdx] = data
                        }
                    } else if (line.startsWith("bestmove ")) {
                        val tokens = line.split(' ')
                        bestMoveUci = tokens.getOrNull(1)
                        val ponderIdx = tokens.indexOf("ponder")
                        if (ponderIdx >= 0) ponderUci = tokens.getOrNull(ponderIdx + 1)
                        break
                    }
                }

                if (hitEof) {
                    Log.w(TAG, "Stockfish process exited during search; cleaned up for auto-restart")
                    stopProcessInternal()
                    return@withLock null
                }

                val perspectiveSign = if (sideToMove == Color.WHITE) 1 else -1

                val pv1 = pvMap[1]
                val primaryMoveUci = pv1?.moveUci ?: bestMoveUci
                val primaryMove = primaryMoveUci?.let { Move.fromUci(it) } ?: return@withLock null
                if (legalMoves != null && primaryMove !in legalMoves) {
                    Log.w(TAG, "Discarding stale/illegal Stockfish move ${primaryMove.toUci()} for FEN $fen")
                    return@withLock null
                }

                val primaryWhiteCp = pv1?.cp?.times(perspectiveSign)
                val primaryWhiteMate = pv1?.mate?.times(perspectiveSign)
                val threat = (ponderUci ?: pv1?.replyUci)?.let { Move.fromUci(it) }

                val alts = ArrayList<EngineMoveRecommendation>(2)
                for (rank in 2..desiredPv) {
                    val pvd = pvMap[rank] ?: continue
                    val altMove = Move.fromUci(pvd.moveUci) ?: continue
                    if (altMove == primaryMove) continue
                    if (legalMoves != null && altMove !in legalMoves) continue
                    val wCp = pvd.cp?.times(perspectiveSign)
                    val wMate = pvd.mate?.times(perspectiveSign)
                    alts.add(
                        EngineMoveRecommendation(
                            source = EngineSource.STOCKFISH,
                            move = altMove,
                            tagText = formatEvalTag(wCp, wMate),
                            centipawns = wCp,
                            mateIn = wMate
                        )
                    )
                }

                StockfishOutput(
                    recommendation = EngineMoveRecommendation(
                        source = EngineSource.STOCKFISH,
                        move = primaryMove,
                        tagText = formatEvalTag(primaryWhiteCp, primaryWhiteMate),
                        centipawns = primaryWhiteCp,
                        mateIn = primaryWhiteMate
                    ),
                    threatMove = threat,
                    altRecommendations = alts,
                    pvLine = pv1?.pvMoves ?: emptyList()
                )
            } catch (e: Exception) {
                Log.e(TAG, "Stockfish UCI analysis error", e)
                stopProcessInternal()
                null
            } finally {
                isSearching.set(false)
            }
        }
    }

    private fun parseInfoPvLine(line: String): Pair<Int, PvLineData>? {
        val tokens = line.split(' ').filter { it.isNotBlank() }
        val pvIdxPos = tokens.indexOf("pv")
        if (pvIdxPos < 0 || pvIdxPos + 1 >= tokens.size) return null

        val firstMove = tokens[pvIdxPos + 1]
        val secondMove = tokens.getOrNull(pvIdxPos + 2)
        val pvMoves = tokens.subList(pvIdxPos + 1, minOf(tokens.size, pvIdxPos + 4))

        val mpvPos = tokens.indexOf("multipv")
        val mpvRank = if (mpvPos >= 0 && mpvPos + 1 < tokens.size) {
            tokens[mpvPos + 1].toIntOrNull() ?: 1
        } else {
            1
        }

        var cp: Int? = null
        var mate: Int? = null
        val scorePos = tokens.indexOf("score")
        if (scorePos >= 0 && scorePos + 2 < tokens.size) {
            val kind = tokens[scorePos + 1]
            val value = tokens[scorePos + 2].toIntOrNull()
            if (value != null) {
                when (kind) {
                    "cp" -> cp = value
                    "mate" -> mate = value
                }
            }
        }

        return mpvRank to PvLineData(
            moveUci = firstMove,
            replyUci = secondMove,
            pvMoves = pvMoves,
            cp = cp,
            mate = mate
        )
    }

    private fun formatEvalTag(cp: Int?, mate: Int?): String {
        if (mate != null) {
            return if (mate > 0) "+M$mate" else "-M${abs(mate)}"
        }
        if (cp != null) {
            return String.format("%+.1f", cp / 100.0)
        }
        return "SF"
    }

    private fun sendLine(bw: BufferedWriter, cmd: String) {
        synchronized(writeLock) {
            bw.write(cmd)
            bw.newLine()
            bw.flush()
        }
    }

    private fun waitForToken(br: BufferedReader, expected: String, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val line = br.readLine() ?: return false
            if (line.trim() == expected) return true
        }
        return false
    }

    private fun stopProcessInternal() {
        synchronized(writeLock) {
            try {
                writer?.write("quit\n")
                writer?.flush()
            } catch (_: Exception) {
            }
            try {
                writer?.close()
            } catch (_: Exception) {
            }
            writer = null
        }
        try {
            reader?.close()
        } catch (_: Exception) {
        }
        val proc = process
        try {
            proc?.destroy()
        } catch (_: Exception) {
        }
        try {
            if (proc != null && !proc.waitFor(1200L, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly()
                proc.waitFor(800L, TimeUnit.MILLISECONDS)
            }
        } catch (_: Exception) {
            try { proc?.destroyForcibly() } catch (_: Exception) {}
        }
        process = null
        reader = null
        currentMultiPv = 3
        isSearching.set(false)
    }

    override fun close() {
        stopProcessInternal()
    }

    companion object {
        private const val TAG = "StockfishEngine"
    }
}
