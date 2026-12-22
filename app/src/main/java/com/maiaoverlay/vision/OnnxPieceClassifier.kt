package com.maiaoverlay.vision

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.graphics.Bitmap
import android.util.Log
import com.maiaoverlay.chess.Color
import com.maiaoverlay.chess.Piece
import com.maiaoverlay.chess.PieceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.exp

/**
 * 13-class chess square piece classifier powered by ONNX Runtime Mobile.
 *
 * Class index mapping:
 * 0 = empty
 * 1 = wP, 2 = wN, 3 = wB, 4 = wR, 5 = wQ, 6 = wK
 * 7 = bP, 8 = bN, 9 = bB, 10 = bR, 11 = bQ, 12 = bK
 *
 * Dynamically inspects ONNX input metadata to support both:
 * - NCHW: [batch, 3, H, W]
 * - NHWC: [batch, H, W, 3]
 * Runs a single [64, ...] batch inference when batch dim is dynamic or 64,
 * or falls back to sequential batch-1 inference if the model fixes batch=1.
 */
class OnnxPieceClassifier(
    private val minPieceConfidence: Float = 0.45f
) : BoardRecognizer {

    private val mutex = Mutex()
    private var ortEnv: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var loadedModelPath: String? = null

    private var inputName: String = "input"
    private var isNchw: Boolean = true
    private var inputHeight: Int = 64
    private var inputWidth: Int = 64
    private var supportsBatch64: Boolean = true

    override val isReady: Boolean get() = session != null

    suspend fun loadModel(modelFile: File): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!modelFile.exists()) return@withLock false
            if (loadedModelPath == modelFile.absolutePath && session != null) return@withLock true

            closeInternal()
            try {
                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
                }
                val newSession = env.createSession(modelFile.absolutePath, opts)
                inspectMetadata(newSession)

                ortEnv = env
                session = newSession
                loadedModelPath = modelFile.absolutePath
                Log.i(
                    TAG,
                    "Loaded piece classifier: input=$inputName, layout=${if (isNchw) "NCHW" else "NHWC"}, " +
                        "size=${inputWidth}x${inputHeight}, batch64=$supportsBatch64"
                )
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load piece classifier ONNX model", e)
                closeInternal()
                false
            }
        }
    }

    override suspend fun recognizeBoard(boardBitmap: Bitmap): Array<Array<Piece?>>? =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                val activeSession = session ?: return@withLock null
                val env = ortEnv ?: return@withLock null
                if (boardBitmap.width < 32 || boardBitmap.height < 32) return@withLock null

                try {
                    if (supportsBatch64) {
                        runBatch64Inference(env, activeSession, boardBitmap)
                    } else {
                        runSingleSquareInference(env, activeSession, boardBitmap)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Piece classification inference failed", e)
                    null
                }
            }
        }

    private fun runBatch64Inference(
        env: OrtEnvironment,
        session: OrtSession,
        boardBitmap: Bitmap
    ): Array<Array<Piece?>> {
        val squareFloats = 3 * inputHeight * inputWidth
        val batchBuffer = FloatArray(64 * squareFloats)
        val pixelScratch = IntArray(inputWidth * inputHeight)

        val sqW = boardBitmap.width / 8f
        val sqH = boardBitmap.height / 8f

        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val batchIdx = row * 8 + col
                extractSquareIntoBuffer(
                    boardBitmap = boardBitmap,
                    row = row,
                    col = col,
                    sqW = sqW,
                    sqH = sqH,
                    pixelScratch = pixelScratch,
                    dest = batchBuffer,
                    destOffset = batchIdx * squareFloats
                )
            }
        }

        val shape = if (isNchw) {
            longArrayOf(64L, 3L, inputHeight.toLong(), inputWidth.toLong())
        } else {
            longArrayOf(64L, inputHeight.toLong(), inputWidth.toLong(), 3L)
        }

        val grid = Array(8) { arrayOfNulls<Piece>(8) }
        OnnxTensor.createTensor(env, FloatBuffer.wrap(batchBuffer), shape).use { tensor ->
            session.run(mapOf(inputName to tensor)).use { result ->
                val raw = result[0].value
                val logits2d = extractLogitsBatch(raw, 64)
                for (i in 0 until 64) {
                    val row = i / 8
                    val col = i % 8
                    grid[row][col] = decodeClassLogits(logits2d[i])
                }
            }
        }
        return grid
    }

    private fun runSingleSquareInference(
        env: OrtEnvironment,
        session: OrtSession,
        boardBitmap: Bitmap
    ): Array<Array<Piece?>> {
        val squareFloats = 3 * inputHeight * inputWidth
        val singleBuffer = FloatArray(squareFloats)
        val pixelScratch = IntArray(inputWidth * inputHeight)

        val sqW = boardBitmap.width / 8f
        val sqH = boardBitmap.height / 8f
        val shape = if (isNchw) {
            longArrayOf(1L, 3L, inputHeight.toLong(), inputWidth.toLong())
        } else {
            longArrayOf(1L, inputHeight.toLong(), inputWidth.toLong(), 3L)
        }

        val grid = Array(8) { arrayOfNulls<Piece>(8) }
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                extractSquareIntoBuffer(
                    boardBitmap = boardBitmap,
                    row = row,
                    col = col,
                    sqW = sqW,
                    sqH = sqH,
                    pixelScratch = pixelScratch,
                    dest = singleBuffer,
                    destOffset = 0
                )
                OnnxTensor.createTensor(env, FloatBuffer.wrap(singleBuffer), shape).use { tensor ->
                    session.run(mapOf(inputName to tensor)).use { result ->
                        val logits = extractLogitsBatch(result[0].value, 1)[0]
                        grid[row][col] = decodeClassLogits(logits)
                    }
                }
            }
        }
        return grid
    }

    private fun extractSquareIntoBuffer(
        boardBitmap: Bitmap,
        row: Int,
        col: Int,
        sqW: Float,
        sqH: Float,
        pixelScratch: IntArray,
        dest: FloatArray,
        destOffset: Int
    ) {
        val left = (col * sqW).toInt().coerceIn(0, boardBitmap.width - 1)
        val top = (row * sqH).toInt().coerceIn(0, boardBitmap.height - 1)
        val width = sqW.toInt().coerceAtLeast(1).coerceAtMost(boardBitmap.width - left)
        val height = sqH.toInt().coerceAtLeast(1).coerceAtMost(boardBitmap.height - top)

        val cropped = Bitmap.createBitmap(boardBitmap, left, top, width, height)
        val resized = if (cropped.width != inputWidth || cropped.height != inputHeight) {
            Bitmap.createScaledBitmap(cropped, inputWidth, inputHeight, true)
        } else {
            cropped
        }

        try {
            resized.getPixels(pixelScratch, 0, inputWidth, 0, 0, inputWidth, inputHeight)
            val area = inputWidth * inputHeight
            if (isNchw) {
                val rOffset = destOffset
                val gOffset = destOffset + area
                val bOffset = destOffset + 2 * area
                for (p in 0 until area) {
                    val argb = pixelScratch[p]
                    dest[rOffset + p] = ((argb ushr 16) and 0xFF) / 255.0f
                    dest[gOffset + p] = ((argb ushr 8) and 0xFF) / 255.0f
                    dest[bOffset + p] = (argb and 0xFF) / 255.0f
                }
            } else {
                var idx = destOffset
                for (p in 0 until area) {
                    val argb = pixelScratch[p]
                    dest[idx++] = ((argb ushr 16) and 0xFF) / 255.0f
                    dest[idx++] = ((argb ushr 8) and 0xFF) / 255.0f
                    dest[idx++] = (argb and 0xFF) / 255.0f
                }
            }
        } finally {
            if (resized !== cropped) {
                resized.recycle()
            }
            cropped.recycle()
        }
    }

    private fun decodeClassLogits(logits: FloatArray): Piece? {
        if (logits.size < 13) return null
        var maxIdx = 0
        var maxVal = logits[0]
        for (i in 1 until 13) {
            if (logits[i] > maxVal) {
                maxVal = logits[i]
                maxIdx = i
            }
        }
        if (maxIdx == 0) return null

        // Softmax confidence check to suppress uncertain empty-square hallucinations
        var sumExp = 0.0
        for (i in 0 until 13) {
            sumExp += exp((logits[i] - maxVal).toDouble())
        }
        val confidence = (1.0 / sumExp).toFloat()
        if (confidence < minPieceConfidence) return null

        return CLASS_INDEX_TO_PIECE[maxIdx]
    }

    private fun extractLogitsBatch(raw: Any?, expectedBatch: Int): Array<FloatArray> {
        return when (raw) {
            is Array<*> -> Array(expectedBatch) { i ->
                (raw.getOrNull(i) as? FloatArray) ?: FloatArray(13)
            }
            is FloatArray -> {
                val stride = (raw.size / expectedBatch).coerceAtLeast(13)
                Array(expectedBatch) { i ->
                    val start = i * stride
                    val end = (start + stride).coerceAtMost(raw.size)
                    raw.copyOfRange(start, end)
                }
            }
            else -> Array(expectedBatch) { FloatArray(13) }
        }
    }

    private fun inspectMetadata(session: OrtSession) {
        val firstEntry = session.inputInfo.entries.first()
        inputName = firstEntry.key
        val tensorInfo = firstEntry.value.info as? TensorInfo ?: return
        val shape = tensorInfo.shape

        if (shape.size == 4) {
            val batchDim = shape[0]
            supportsBatch64 = (batchDim <= 0L || batchDim == 64L)

            if (shape[1] == 3L) {
                isNchw = true
                inputHeight = if (shape[2] > 0L) shape[2].toInt() else 64
                inputWidth = if (shape[3] > 0L) shape[3].toInt() else 64
            } else if (shape[3] == 3L) {
                isNchw = false
                inputHeight = if (shape[1] > 0L) shape[1].toInt() else 64
                inputWidth = if (shape[2] > 0L) shape[2].toInt() else 64
            }
        }
    }

    private fun closeInternal() {
        try {
            session?.close()
        } catch (_: Exception) {
        }
        session = null
        loadedModelPath = null
    }

    override fun close() {
        closeInternal()
    }

    companion object {
        private const val TAG = "OnnxPieceClassifier"

        private val CLASS_INDEX_TO_PIECE: Array<Piece?> = arrayOf(
            null,
            Piece(Color.WHITE, PieceType.PAWN),
            Piece(Color.WHITE, PieceType.KNIGHT),
            Piece(Color.WHITE, PieceType.BISHOP),
            Piece(Color.WHITE, PieceType.ROOK),
            Piece(Color.WHITE, PieceType.QUEEN),
            Piece(Color.WHITE, PieceType.KING),
            Piece(Color.BLACK, PieceType.PAWN),
            Piece(Color.BLACK, PieceType.KNIGHT),
            Piece(Color.BLACK, PieceType.BISHOP),
            Piece(Color.BLACK, PieceType.ROOK),
            Piece(Color.BLACK, PieceType.QUEEN),
            Piece(Color.BLACK, PieceType.KING)
        )
    }
}
