package com.maiaoverlay.engine

import android.util.Log
import com.maiaoverlay.chess.Color
import com.maiaoverlay.chess.Move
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

data class StockfishOutput(
    val recommendation: EngineMoveRecommendation,
    val threatMove: Move? = null
)

/**
 * Manages the native Stockfish binary packaged in `nativeLibraryDir/libstockfish.so`
 * (compatible with Android 10+ W^X security rules).
 * Communicates asynchronously over UCI, parses bestmove + ponder/PV threat move,
 * and supports immediate search cancellation.
 */
class StockfishEngine : AutoCloseable {

    private val mutex = Mutex()
    private var process: Process? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private val isSearching = AtomicBoolean(false)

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

                val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
                sendLine(bw, "setoption name Threads value $threads")
                sendLine(bw, "setoption name Hash value 32")
                sendLine(bw, "isready")
                if (!waitForToken(br, "readyok", 3_000L)) {
                    stopProcessInternal()
                    return@withLock false
                }

                Log.i(TAG, "Stockfish UCI engine started (threads=$threads)")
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
            try {
                writer?.let {
                    it.write("stop\n")
                    it.flush()
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun analyze(
        fen: String,
        sideToMove: Color,
        depth: Int,
        moveTimeMs: Int,
        useMoveTime: Boolean
    ): StockfishOutput? = withContext(Dispatchers.IO) {
        cancelActiveSearch()
        mutex.withLock {
            val br = reader ?: return@withLock null
            val bw = writer ?: return@withLock null
            if (process?.isAlive != true) return@withLock null

            isSearching.set(true)
            try {
                sendLine(bw, "position fen $fen")
                val goCmd = if (useMoveTime) {
                    "go movetime ${moveTimeMs.coerceIn(100, 5000)}"
                } else {
                    "go depth ${depth.coerceIn(6, 26)}"
                }
                sendLine(bw, goCmd)

                var lastCp: Int? = null
                var lastMate: Int? = null
                var lastPvReply: String? = null
                var bestMoveUci: String? = null
                var ponderUci: String? = null

                while (true) {
                    val line = br.readLine() ?: break
                    if (line.startsWith("info ")) {
                        if (line.contains(" score ")) {
                            parseScore(line)?.let { (cp, mate) ->
                                lastCp = cp
                                lastMate = mate
                            }
                        }
                        parseSecondPvMove(line)?.let { lastPvReply = it }
                    } else if (line.startsWith("bestmove ")) {
                        val tokens = line.split(' ')
                        bestMoveUci = tokens.getOrNull(1)
                        val ponderIdx = tokens.indexOf("ponder")
                        if (ponderIdx >= 0) ponderUci = tokens.getOrNull(ponderIdx + 1)
                        break
                    }
                }

                val move = bestMoveUci?.let { Move.fromUci(it) } ?: return@withLock null
                val threat = (ponderUci ?: lastPvReply)?.let { Move.fromUci(it) }

                val perspectiveSign = if (sideToMove == Color.WHITE) 1 else -1
                val whiteCp = lastCp?.times(perspectiveSign)
                val whiteMate = lastMate?.times(perspectiveSign)

                StockfishOutput(
                    recommendation = EngineMoveRecommendation(
                        source = EngineSource.STOCKFISH,
                        move = move,
                        tagText = formatEvalTag(whiteCp, whiteMate),
                        centipawns = whiteCp,
                        mateIn = whiteMate
                    ),
                    threatMove = threat
                )
            } catch (e: Exception) {
                Log.e(TAG, "Stockfish UCI analysis error", e)
                null
            } finally {
                isSearching.set(false)
            }
        }
    }

    private fun parseScore(line: String): Pair<Int?, Int?>? {
        val tokens = line.split(' ')
        val scoreIdx = tokens.indexOf("score")
        if (scoreIdx < 0 || scoreIdx + 2 >= tokens.size) return null
        val kind = tokens[scoreIdx + 1]
        val value = tokens[scoreIdx + 2].toIntOrNull() ?: return null
        return when (kind) {
            "cp" -> value to null
            "mate" -> null to value
            else -> null
        }
    }

    private fun parseSecondPvMove(line: String): String? {
        val tokens = line.split(' ')
        val pvIdx = tokens.indexOf("pv")
        if (pvIdx < 0 || pvIdx + 2 >= tokens.size) return null
        return tokens[pvIdx + 2]
    }

    private fun formatEvalTag(cp: Int?, mate: Int?): String {
        if (mate != null) {
            return if (mate > 0) "+M$mate" else "-M${kotlin.math.abs(mate)}"
        }
        if (cp != null) {
            return String.format("%+.1f", cp / 100.0)
        }
        return "SF"
    }

    private fun sendLine(bw: BufferedWriter, cmd: String) {
        bw.write(cmd)
        bw.newLine()
        bw.flush()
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
        try {
            writer?.write("quit\n")
            writer?.flush()
        } catch (_: Exception) {
        }
        try {
            reader?.close()
        } catch (_: Exception) {
        }
        try {
            writer?.close()
        } catch (_: Exception) {
        }
        try {
            process?.destroy()
        } catch (_: Exception) {
        }
        process = null
        reader = null
        writer = null
        isSearching.set(false)
    }

    override fun close() {
        stopProcessInternal()
    }

    companion object {
        private const val TAG = "StockfishEngine"
    }
}
