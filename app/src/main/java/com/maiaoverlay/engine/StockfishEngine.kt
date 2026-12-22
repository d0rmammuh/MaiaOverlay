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

/**
 * Manages the native Stockfish binary packaged in `nativeLibraryDir/libstockfish.so`
 * (compatible with Android 10+ W^X security rules).
 * Communicates asynchronously over UCI and supports immediate search cancellation.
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

    /**
     * Immediately sends `stop` to abort any ongoing search so a new position
     * can begin without waiting for the previous depth/movetime.
     */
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
    ): EngineMoveRecommendation? = withContext(Dispatchers.IO) {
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
                var bestMoveUci: String? = null

                while (true) {
                    val line = br.readLine() ?: break
                    if (line.startsWith("info ") && line.contains(" score ")) {
                        parseScore(line)?.let { (cp, mate) ->
                            lastCp = cp
                            lastMate = mate
                        }
                    } else if (line.startsWith("bestmove ")) {
                        val tokens = line.split(' ')
                        bestMoveUci = tokens.getOrNull(1)
                        break
                    }
                }

                val move = bestMoveUci?.let { Move.fromUci(it) } ?: return@withLock null

                // Convert UCI side-to-move score to standard White-perspective evaluation tag
                val perspectiveSign = if (sideToMove == Color.WHITE) 1 else -1
                val whiteCp = lastCp?.times(perspectiveSign)
                val whiteMate = lastMate?.times(perspectiveSign)

                val tag = formatEvalTag(whiteCp, whiteMate)
                EngineMoveRecommendation(
                    source = EngineSource.STOCKFISH,
                    move = move,
                    tagText = tag,
                    centipawns = whiteCp,
                    mateIn = whiteMate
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

    private fun formatEvalTag(cp: Int?, mate: Int?): String {
        if (mate != null) {
            return if (mate > 0) "+M$mate" else "-M${kotlin.math.abs(mate)}"
        }
        if (cp != null) {
            val pawns = cp / 100.0
            return String.format("%+.1f", pawns)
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
