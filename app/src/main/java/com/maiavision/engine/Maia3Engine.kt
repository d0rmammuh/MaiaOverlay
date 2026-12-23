package com.maiavision.engine

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.util.Log
import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.Piece
import com.maiavision.chess.PieceType
import com.maiavision.chess.Square
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.exp

/**
 * Offline Maia-3 Chessformer inference engine via ONNX Runtime Mobile.
 *
 * Follows CSSLab/maia3 input/output tensor conventions:
 * 1. Board perspective: Always encoded from the side-to-move's perspective.
 *    When Black is to move, squares are mirrored vertically (rank -> 7 - rank)
 *    and piece colors are swapped (own pieces = channels 0..5, opponent = channels 6..11).
 * 2. Piece channel order per square (a1..h8, 12 channels):
 *    [Own P, Own N, Own B, Own R, Own Q, Own K, Opp P, Opp N, Opp B, Opp R, Opp Q, Opp K]
 * 3. Supported ONNX token shapes (auto-detected from session.inputInfo):
 *    - Single-board export: [1, 64, 12] float32 (current board only)
 *    - 8-history export:    [1, 64, 96] or [1, 64, 97] float32 (8 recent boards * 12 channels
 *      ordered newest-to-oldest, with optional 97th padding/valid-history channel).
 * 4. Continuous ELO inputs (600..2600):
 *    Auto-detects input names (`elo_self`/`self_elo`, `elo_oppo`/`oppo_elo`) and
 *    tensor dtype (FLOAT or INT64).
 * 5. Policy output (`logits_move` / `policy`):
 *    - 4352-class Maia-3 move vocabulary:
 *      * Indices 0..4095: base moves `fromIdx * 64 + toIdx` (non-promotions & queen promotions)
 *      * Indices 4096..4351: 256 promotion entries `(promoPieceOffset * 64 + fromFile * 8 + toFile)`
 *        or explicit underpromotion slots matching CSSLab/maia3 `get_all_possible_moves`.
 *    - Illegal moves are masked to -Inf using MoveGenerator before numerically stable softmax.
 */
data class MaiaDiagnosticsSnapshot(
    val isLoaded: Boolean = false,
    val fileName: String = "",
    val filePath: String = "",
    val fileSizeBytes: Long = 0L,
    val tokenInputName: String = "tokens",
    val tokenShape: String = "[1, 64, 12]",
    val eloInputs: String = "None",
    val policyOutputName: String = "logits_move",
    val threadCount: Int = 2,
    val totalInferences: Int = 0,
    val lastInferenceMs: Long = 0L,
    val avgInferenceMs: Long = 0L,
    val lastTopMove: String = "",
    val lastTopProbPct: Int = 0,
    val lastEloUsed: Int = 0,
    val lastError: String? = null,
    val healthStatus: String = "Not Loaded"
)

data class MaiaDualResult(
    val maia1: EngineMoveRecommendation? = null,
    val maia2: EngineMoveRecommendation? = null,
    val maia1Top3: List<EngineMoveRecommendation> = emptyList()
)

class Maia3Engine : AutoCloseable {

    private val mutex = Mutex()
    private var ortEnv: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var loadedModelPath: String? = null

    private var tokenInputName: String = "tokens"
    private var tokenChannels: Int = 12
    private var selfEloInputName: String? = null
    private var oppoEloInputName: String? = null
    private var eloIsInt64: Boolean = false
    private var policyOutputName: String = "logits_move"
    private var supportsDynamicBatch: Boolean = true

    private var loadedFileName: String = ""
    private var loadedFileSizeBytes: Long = 0L
    private var activeThreadCount: Int = 2
    private var totalInferences: Int = 0
    private var cumulativeInferenceMs: Long = 0L
    private var lastInferenceMs: Long = 0L
    private var lastTopMove: String = ""
    private var lastTopProbPct: Int = 0
    private var lastEloUsed: Int = 0
    private var lastError: String? = null

    val isLoaded: Boolean get() = session != null
    var modelSummary: String = "Unloaded"
        private set

    fun getDiagnostics(): MaiaDiagnosticsSnapshot {
        val eloDesc = buildList {
            selfEloInputName?.let { add(it) }
            oppoEloInputName?.let { add(it) }
        }.let { list ->
            if (list.isEmpty()) "None" else "${list.joinToString(", ")} (${if (eloIsInt64) "INT64" else "FLOAT32"})"
        }
        val avgMs = if (totalInferences > 0) cumulativeInferenceMs / totalInferences else 0L
        val health = when {
            !isLoaded && lastError != null -> "Error"
            !isLoaded -> "Not Loaded"
            lastError != null -> "Warning"
            totalInferences > 0 -> "Healthy • Active"
            else -> "Loaded • Standby"
        }
        return MaiaDiagnosticsSnapshot(
            isLoaded = isLoaded,
            fileName = loadedFileName,
            filePath = loadedModelPath ?: "",
            fileSizeBytes = loadedFileSizeBytes,
            tokenInputName = tokenInputName,
            tokenShape = "[1, 64, $tokenChannels]",
            eloInputs = eloDesc,
            policyOutputName = policyOutputName,
            threadCount = activeThreadCount,
            totalInferences = totalInferences,
            lastInferenceMs = lastInferenceMs,
            avgInferenceMs = avgMs,
            lastTopMove = lastTopMove,
            lastTopProbPct = lastTopProbPct,
            lastEloUsed = lastEloUsed,
            lastError = lastError,
            healthStatus = health
        )
    }

    suspend fun unloadModel() = mutex.withLock {
        closeInternal()
        lastError = null
        modelSummary = "Unloaded"
    }

    suspend fun runSelfTest(elo: Int = 1500): MaiaDiagnosticsSnapshot {
        val startBoard = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
            ?: return getDiagnostics()
        val res = analyzeDualEloWithTopMoves(
            board = startBoard,
            history = listOf(startBoard),
            elo1 = elo.coerceIn(600, 2600),
            elo2 = (elo + 200).coerceIn(600, 2600)
        )
        if (res.maia1 == null && isLoaded && lastError == null) {
            lastError = "Self-test returned no legal policy output"
        }
        return getDiagnostics()
    }

    suspend fun loadModel(
        modelFile: File,
        preferredThreads: Int = 4,
        forceReload: Boolean = false
    ): Boolean = mutex.withLock {
        if (!modelFile.exists()) return@withLock false
        if (!forceReload && loadedModelPath == modelFile.absolutePath && session != null) return@withLock true

        closeInternal()
        try {
            val env = OrtEnvironment.getEnvironment()
            val maxThreads = preferredThreads.coerceIn(2, 6)
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, maxThreads)
            val opts = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setIntraOpNumThreads(threads)
                setInterOpNumThreads(1)
                setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
            }
            val newSession = env.createSession(modelFile.absolutePath, opts)
            inspectModelMetadata(newSession)

            ortEnv = env
            session = newSession
            loadedModelPath = modelFile.absolutePath
            loadedFileName = modelFile.name
            loadedFileSizeBytes = modelFile.length()
            activeThreadCount = threads
            totalInferences = 0
            cumulativeInferenceMs = 0L
            lastInferenceMs = 0L
            lastTopMove = ""
            lastTopProbPct = 0
            lastEloUsed = 0
            lastError = null
            modelSummary = "tokens[1,64,$tokenChannels] • out=$policyOutputName"
            Log.i(
                TAG,
                "Loaded Maia-3 ONNX: tokens=$tokenInputName(C=$tokenChannels), " +
                    "selfElo=$selfEloInputName, oppoElo=$oppoEloInputName, " +
                    "eloInt64=$eloIsInt64, policyOut=$policyOutputName"
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load Maia-3 ONNX model", e)
            closeInternal()
            lastError = e.message ?: "Failed to initialize ONNX session"
            false
        }
    }

    /**
     * Runs two consecutive fast inferences for [elo1] and [elo2] on the same board tensor.
     */
    suspend fun analyzeDualEloWithTopMoves(
        board: ChessBoard,
        history: List<ChessBoard>,
        elo1: Int,
        elo2: Int
    ): MaiaDualResult = mutex.withLock {
        val activeSession = session ?: return@withLock MaiaDualResult()
        val env = ortEnv ?: return@withLock MaiaDualResult()

        val legalMoves = MoveGenerator.generateLegalMoves(board)
        if (legalMoves.isEmpty()) return@withLock MaiaDualResult()

        val startNs = System.nanoTime()
        val mirrorForBlack = board.sideToMove == Color.BLACK
        val tokenData = encodeTokens(board, history, tokenChannels, mirrorForBlack)
        val cElo1 = elo1.coerceIn(600, 2600)
        val cElo2 = elo2.coerceIn(600, 2600)

        var top3Elo1: List<EngineMoveRecommendation> = emptyList()
        var rec2: EngineMoveRecommendation? = null

        // Fast-path: Single batched ONNX forward pass [2, 64, C] for both ELO-1 & ELO-2 at once
        if (supportsDynamicBatch && (selfEloInputName != null || oppoEloInputName != null)) {
            val batched = runBatchedDualEloTopK(
                env = env,
                session = activeSession,
                tokenData = tokenData,
                legalMoves = legalMoves,
                mirrorForBlack = mirrorForBlack,
                elo1 = cElo1,
                elo2 = cElo2
            )
            if (batched != null) {
                top3Elo1 = batched.first
                rec2 = batched.second
            }
        }

        // Automatic fallback for fixed-batch-1 models
        if (top3Elo1.isEmpty()) {
            val tokenShape = longArrayOf(1L, 64L, tokenChannels.toLong())
            OnnxTensor.createTensor(env, FloatBuffer.wrap(tokenData), tokenShape).use { tokenTensor ->
                top3Elo1 = runSingleEloTopK(
                    env = env,
                    session = activeSession,
                    tokenTensor = tokenTensor,
                    legalMoves = legalMoves,
                    mirrorForBlack = mirrorForBlack,
                    elo = cElo1,
                    source = EngineSource.MAIA_ELO_1,
                    k = 3
                )
                rec2 = if (cElo2 == cElo1) {
                    top3Elo1.firstOrNull()?.copy(source = EngineSource.MAIA_ELO_2)
                } else {
                    runSingleEloTopK(
                        env = env,
                        session = activeSession,
                        tokenTensor = tokenTensor,
                        legalMoves = legalMoves,
                        mirrorForBlack = mirrorForBlack,
                        elo = cElo2,
                        source = EngineSource.MAIA_ELO_2,
                        k = 1
                    ).firstOrNull()
                }
            }
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val top1 = top3Elo1.firstOrNull()
        if (top1 != null) {
            totalInferences += 1
            cumulativeInferenceMs += elapsedMs
            lastInferenceMs = elapsedMs
            lastTopMove = top1.move.toUci()
            lastTopProbPct = ((top1.probability ?: 0f) * 100f).toInt().coerceIn(1, 99)
            lastEloUsed = cElo1
            lastError = null
        }
        MaiaDualResult(
            maia1 = top1,
            maia2 = rec2,
            maia1Top3 = top3Elo1
        )
    }

    suspend fun analyzeDualElo(
        board: ChessBoard,
        history: List<ChessBoard>,
        elo1: Int,
        elo2: Int
    ): Pair<EngineMoveRecommendation?, EngineMoveRecommendation?> {
        val r = analyzeDualEloWithTopMoves(board, history, elo1, elo2)
        return r.maia1 to r.maia2
    }

    private fun runSingleEloTopK(
        env: OrtEnvironment,
        session: OrtSession,
        tokenTensor: OnnxTensor,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo: Int,
        source: EngineSource,
        k: Int
    ): List<EngineMoveRecommendation> {
        val inputs = LinkedHashMap<String, OnnxTensor>(3)
        val createdTensors = ArrayList<OnnxTensor>(2)
        inputs[tokenInputName] = tokenTensor

        return try {
            selfEloInputName?.let { name ->
                val t = createEloTensor(env, elo, eloIsInt64)
                createdTensors.add(t)
                inputs[name] = t
            }
            oppoEloInputName?.let { name ->
                val t = createEloTensor(env, elo, eloIsInt64)
                createdTensors.add(t)
                inputs[name] = t
            }

            session.run(inputs).use { result ->
                val rawOut = result.get(policyOutputName).orElse(result[0])
                val logits = extractLogits1D(rawOut.value) ?: return emptyList()
                selectTopKLegalMoves(logits, legalMoves, mirrorForBlack, elo, source, k)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Maia-3 inference failed for ELO $elo", e)
            lastError = e.message ?: "Inference error"
            emptyList()
        } finally {
            createdTensors.forEach { it.close() }
        }
    }

    private fun selectTopKLegalMoves(
        logits: FloatArray,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo: Int,
        source: EngineSource,
        k: Int
    ): List<EngineMoveRecommendation> {
        val legalLogits = FloatArray(legalMoves.size)
        var maxLogit = Float.NEGATIVE_INFINITY

        for (i in legalMoves.indices) {
            val canonicalMove = if (mirrorForBlack) legalMoves[i].mirrorVertically() else legalMoves[i]
            val idx = mapMoveToPolicyIndex(canonicalMove, logits.size)
            val logit = if (idx in logits.indices) logits[idx] else -1e9f
            legalLogits[i] = logit
            if (logit > maxLogit) maxLogit = logit
        }

        if (maxLogit == Float.NEGATIVE_INFINITY) return emptyList()

        var sumExp = 0.0
        val exps = DoubleArray(legalMoves.size)
        for (i in legalLogits.indices) {
            val e = exp((legalLogits[i] - maxLogit).toDouble())
            exps[i] = e
            sumExp += e
        }

        val scored = ArrayList<Pair<Int, Double>>(legalMoves.size)
        for (i in exps.indices) {
            val prob = if (sumExp > 0.0) exps[i] / sumExp else 0.0
            scored.add(i to prob)
        }
        scored.sortByDescending { it.second }

        val limit = k.coerceAtMost(scored.size)
        val out = ArrayList<EngineMoveRecommendation>(limit)
        for (rank in 0 until limit) {
            val (moveIdx, prob) = scored[rank]
            if (rank > 0 && prob < 0.04) break
            val pct = (prob * 100.0).toInt().coerceIn(1, 99)
            out.add(
                EngineMoveRecommendation(
                    source = source,
                    move = legalMoves[moveIdx],
                    tagText = "$pct%",
                    probability = prob.toFloat(),
                    elo = elo
                )
            )
        }
        return out
    }

    @Suppress("unused")
    private suspend fun analyzeDualEloLegacy(
        board: ChessBoard,
        history: List<ChessBoard>,
        elo1: Int,
        elo2: Int
    ): Pair<EngineMoveRecommendation?, EngineMoveRecommendation?> = mutex.withLock {
        val activeSession = session ?: return@withLock (null to null)
        val env = ortEnv ?: return@withLock (null to null)

        val legalMoves = MoveGenerator.generateLegalMoves(board)
        if (legalMoves.isEmpty()) return@withLock (null to null)

        val mirrorForBlack = board.sideToMove == Color.BLACK
        val tokenData = encodeTokens(board, history, tokenChannels, mirrorForBlack)
        val tokenShape = longArrayOf(1L, 64L, tokenChannels.toLong())

        OnnxTensor.createTensor(env, FloatBuffer.wrap(tokenData), tokenShape).use { tokenTensor ->
            val rec1 = runSingleElo(
                env = env,
                session = activeSession,
                tokenTensor = tokenTensor,
                legalMoves = legalMoves,
                mirrorForBlack = mirrorForBlack,
                elo = elo1.coerceIn(600, 2600),
                source = EngineSource.MAIA_ELO_1
            )
            val rec2 = runSingleElo(
                env = env,
                session = activeSession,
                tokenTensor = tokenTensor,
                legalMoves = legalMoves,
                mirrorForBlack = mirrorForBlack,
                elo = elo2.coerceIn(600, 2600),
                source = EngineSource.MAIA_ELO_2
            )
            rec1 to rec2
        }
    }

    private fun runSingleElo(
        env: OrtEnvironment,
        session: OrtSession,
        tokenTensor: OnnxTensor,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo: Int,
        source: EngineSource
    ): EngineMoveRecommendation? {
        val inputs = LinkedHashMap<String, OnnxTensor>(3)
        val createdTensors = ArrayList<OnnxTensor>(2)
        inputs[tokenInputName] = tokenTensor

        try {
            selfEloInputName?.let { name ->
                val t = createEloTensor(env, elo, eloIsInt64)
                createdTensors.add(t)
                inputs[name] = t
            }
            oppoEloInputName?.let { name ->
                val t = createEloTensor(env, elo, eloIsInt64)
                createdTensors.add(t)
                inputs[name] = t
            }

            session.run(inputs).use { result ->
                val rawOut = result.get(policyOutputName).orElse(result[0])
                val logits = extractLogits1D(rawOut.value) ?: return null
                return selectTopLegalMove(logits, legalMoves, mirrorForBlack, elo, source)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Maia-3 inference failed for ELO $elo", e)
            return null
        } finally {
            createdTensors.forEach { it.close() }
        }
    }

    private fun selectTopLegalMove(
        logits: FloatArray,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo: Int,
        source: EngineSource
    ): EngineMoveRecommendation? {
        val legalIndices = IntArray(legalMoves.size)
        val legalLogits = FloatArray(legalMoves.size)
        var maxLogit = Float.NEGATIVE_INFINITY

        for (i in legalMoves.indices) {
            val canonicalMove = if (mirrorForBlack) legalMoves[i].mirrorVertically() else legalMoves[i]
            val idx = mapMoveToPolicyIndex(canonicalMove, logits.size)
            legalIndices[i] = idx
            val logit = if (idx in logits.indices) logits[idx] else -1e9f
            legalLogits[i] = logit
            if (logit > maxLogit) maxLogit = logit
        }

        if (maxLogit == Float.NEGATIVE_INFINITY) return null

        // Numerically stable softmax restricted strictly to legal moves
        var sumExp = 0.0
        val exps = DoubleArray(legalMoves.size)
        for (i in legalLogits.indices) {
            val e = exp((legalLogits[i] - maxLogit).toDouble())
            exps[i] = e
            sumExp += e
        }

        var bestIdx = 0
        var bestProb = -1.0
        for (i in exps.indices) {
            val prob = if (sumExp > 0.0) exps[i] / sumExp else 0.0
            if (prob > bestProb) {
                bestProb = prob
                bestIdx = i
            }
        }

        val pct = (bestProb * 100.0).toInt().coerceIn(1, 99)
        return EngineMoveRecommendation(
            source = source,
            move = legalMoves[bestIdx],
            tagText = "$pct%",
            probability = bestProb.toFloat(),
            elo = elo
        )
    }

    /**
     * Maps a side-to-move-canonical move (always White moving up the board) to its
     * index in the Maia-3 policy head:
     * - 0..4095: `fromSquare.index * 64 + toSquare.index` (standard moves + queen promotions)
     * - 4096..4351: promotion move slots (when policySize >= 4352):
     *   4 promotion types (N=0, B=1, R=2, Q=3) * 64 (fromFile * 8 + toFile)
     */
    private fun mapMoveToPolicyIndex(move: Move, policySize: Int): Int {
        val baseIndex = move.from.index * 64 + move.to.index
        val promo = move.promotion ?: return baseIndex

        if (policySize >= 4352 && promo != PieceType.QUEEN) {
            val promoOffset = when (promo) {
                PieceType.KNIGHT -> 0
                PieceType.BISHOP -> 1
                PieceType.ROOK -> 2
                PieceType.QUEEN -> 3
                else -> 3
            }
            val promoSlot = 4096 + promoOffset * 64 + (move.from.file * 8 + move.to.file)
            if (promoSlot < policySize) return promoSlot
        }
        return baseIndex
    }

    private fun encodeTokens(
        currentBoard: ChessBoard,
        history: List<ChessBoard>,
        channels: Int,
        mirrorForBlack: Boolean
    ): FloatArray {
        val out = FloatArray(64 * channels)
        val numHistoryFrames = (channels / 12).coerceAtLeast(1)
        val activeColor = currentBoard.sideToMove

        // Build newest-to-oldest frames, repeating currentBoard if history is shorter
        val frames = ArrayList<ChessBoard>(numHistoryFrames)
        if (history.isEmpty()) {
            repeat(numHistoryFrames) { frames.add(currentBoard) }
        } else {
            val recent = history.takeLast(numHistoryFrames).reversed()
            frames.addAll(recent)
            while (frames.size < numHistoryFrames) {
                frames.add(frames.last())
            }
        }

        for (frameIdx in 0 until numHistoryFrames) {
            val frameBoard = frames[frameIdx]
            val channelBase = frameIdx * 12
            for (sqIdx in 0 until 64) {
                val srcSq = if (mirrorForBlack) Square(sqIdx).mirrorVertically() else Square(sqIdx)
                val piece = frameBoard.pieceAt(srcSq) ?: continue
                val plane = pieceToChannel(piece, activeColor)
                out[sqIdx * channels + channelBase + plane] = 1.0f
            }
        }

        // If 97th channel exists (history validity / metadata channel), mark active squares
        if (channels == 97) {
            for (sqIdx in 0 until 64) {
                out[sqIdx * channels + 96] = 1.0f
            }
        }

        return out
    }

    private fun pieceToChannel(piece: Piece, sideToMove: Color): Int {
        val base = when (piece.type) {
            PieceType.PAWN -> 0
            PieceType.KNIGHT -> 1
            PieceType.BISHOP -> 2
            PieceType.ROOK -> 3
            PieceType.QUEEN -> 4
            PieceType.KING -> 5
        }
        return if (piece.color == sideToMove) base else base + 6
    }

    private fun runBatchedDualEloTopK(
        env: OrtEnvironment,
        session: OrtSession,
        tokenData: FloatArray,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo1: Int,
        elo2: Int
    ): Pair<List<EngineMoveRecommendation>, EngineMoveRecommendation?>? {
        val batchTokens = FloatArray(tokenData.size * 2)
        System.arraycopy(tokenData, 0, batchTokens, 0, tokenData.size)
        System.arraycopy(tokenData, 0, batchTokens, tokenData.size, tokenData.size)
        val tokenShape = longArrayOf(2L, 64L, tokenChannels.toLong())
        val inputs = LinkedHashMap<String, OnnxTensor>(3)
        val created = ArrayList<OnnxTensor>(3)
        return try {
            val tokTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(batchTokens), tokenShape)
            created.add(tokTensor)
            inputs[tokenInputName] = tokTensor

            selfEloInputName?.let { name ->
                val t = createBatchEloTensor(env, elo1, elo2, eloIsInt64)
                created.add(t)
                inputs[name] = t
            }
            oppoEloInputName?.let { name ->
                val t = createBatchEloTensor(env, elo1, elo2, eloIsInt64)
                created.add(t)
                inputs[name] = t
            }

            session.run(inputs).use { result ->
                val rawOut = result.get(policyOutputName).orElse(result[0])
                val batchArr = rawOut.value as? Array<*> ?: return null
                if (batchArr.size < 2) return null
                val logits0 = batchArr[0] as? FloatArray ?: return null
                val logits1 = batchArr[1] as? FloatArray ?: return null
                val top3 = selectTopKLegalMoves(logits0, legalMoves, mirrorForBlack, elo1, EngineSource.MAIA_ELO_1, 3)
                val rec2 = selectTopKLegalMoves(logits1, legalMoves, mirrorForBlack, elo2, EngineSource.MAIA_ELO_2, 1).firstOrNull()
                top3 to rec2
            }
        } catch (e: Exception) {
            supportsDynamicBatch = false
            Log.i(TAG, "Model uses fixed batch=1; switching to sequential dual-ELO (${e.message})")
            null
        } finally {
            created.forEach { it.close() }
        }
    }

    private fun createBatchEloTensor(env: OrtEnvironment, elo1: Int, elo2: Int, asInt64: Boolean): OnnxTensor {
        return if (asInt64) {
            OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(elo1.toLong(), elo2.toLong())), longArrayOf(2L))
        } else {
            OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(elo1.toFloat(), elo2.toFloat())), longArrayOf(2L))
        }
    }

    private fun createEloTensor(env: OrtEnvironment, elo: Int, asInt64: Boolean): OnnxTensor {
        return if (asInt64) {
            OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(elo.toLong())), longArrayOf(1L))
        } else {
            OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(elo.toFloat())), longArrayOf(1L))
        }
    }

    private fun inspectModelMetadata(session: OrtSession) {
        tokenInputName = "tokens"
        tokenChannels = 12
        selfEloInputName = null
        oppoEloInputName = null
        eloIsInt64 = false

        for ((name, nodeInfo) in session.inputInfo) {
            val tensorInfo = nodeInfo.info as? TensorInfo ?: continue
            val shape = tensorInfo.shape
            val lower = name.lowercase()

            when {
                shape.size == 3 && (shape[1] == 64L || lower.contains("token") || lower.contains("board")) -> {
                    tokenInputName = name
                    tokenChannels = if (shape[2] > 0) shape[2].toInt() else 12
                    supportsDynamicBatch = shape[0] <= 0L
                }
                lower.contains("self") || lower == "elo" || lower == "elo_1" -> {
                    selfEloInputName = name
                    eloIsInt64 = tensorInfo.type == OnnxJavaType.INT64
                }
                lower.contains("oppo") || lower.contains("opp") || lower == "elo_2" -> {
                    oppoEloInputName = name
                    eloIsInt64 = tensorInfo.type == OnnxJavaType.INT64
                }
            }
        }

        // Choose policy output (prefer logits_move / policy / largest 1D vector)
        policyOutputName = session.outputNames.firstOrNull {
            val l = it.lowercase()
            l.contains("move") || l.contains("policy") || l.contains("logit")
        } ?: session.outputNames.first()
    }

    private fun extractLogits1D(value: Any?): FloatArray? = when (value) {
        is Array<*> -> (value.firstOrNull() as? FloatArray)
        is FloatArray -> value
        else -> null
    }

    private fun closeInternal() {
        try {
            session?.close()
        } catch (_: Exception) {
        }
        session = null
        loadedModelPath = null
        loadedFileName = ""
        loadedFileSizeBytes = 0L
        totalInferences = 0
        cumulativeInferenceMs = 0L
        lastInferenceMs = 0L
        lastTopMove = ""
        lastTopProbPct = 0
        lastEloUsed = 0
    }

    override fun close() {
        closeInternal()
    }

    companion object {
        private const val TAG = "Maia3Engine"
    }
}
