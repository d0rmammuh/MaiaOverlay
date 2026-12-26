package com.maiavision.engine

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.util.Log
import com.maiavision.chess.BoardInsightsAnalyzer
import com.maiavision.chess.ChessBoard
import com.maiavision.chess.WdlProbs
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.Piece
import com.maiavision.chess.PieceType
import com.maiavision.chess.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.nio.FloatBuffer
import java.nio.IntBuffer
import java.nio.LongBuffer
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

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
    val maia1Top3: List<EngineMoveRecommendation> = emptyList(),
    val maia2Top3: List<EngineMoveRecommendation> = emptyList(),
    val maiaWdl: WdlProbs? = null,
    val maiaEvalWhiteCp: Int? = null
)

/** Maia Value-head expected score (including half draw credit) and predicted opponent reply. */
data class MaiaCandidateEvaluation(
    val move: Move,
    val expectedScore: Float,
    val opponentReply: Move?
)

/** Pure policy/value blend used by Human Lookahead; kept separate for direct unit testing. */
internal object MaiaScoringPolicy {
    fun blendCandidate(
        policyProbability: Float,
        valueScore: Float,
        maxPolicy: Float,
        minValue: Float,
        maxValue: Float,
        policyWeightPct: Int,
        isEndgame: Boolean = false
    ): Float {
        val userPolicy = policyWeightPct.coerceIn(55, 85) / 100f
        val policyWeight = if (isEndgame) minOf(userPolicy, 0.60f) else userPolicy
        val valueWeight = 1f - policyWeight
        val polNorm = (policyProbability.coerceAtLeast(0.01f) / maxPolicy.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        val spread = maxValue - minValue
        val valNorm = if (spread >= 0.03f) {
            ((valueScore - minValue) / spread).coerceIn(0f, 1f)
        } else {
            (valueScore / maxValue.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        }
        return policyWeight * polNorm + valueWeight * valNorm
    }
}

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
    private var eloIsInt32: Boolean = false
    private var policyOutputName: String = "logits_move"
    private var valueOutputName: String? = null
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
    ): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!modelFile.exists() || modelFile.length() < 1024L) {
                lastError = "Model file missing or empty: ${modelFile.name}"
                return@withLock false
            }
            if (!forceReload && loadedModelPath == modelFile.absolutePath && session != null) return@withLock true

            closeInternal()
            val isLargeModel = modelFile.length() > 100L * 1024L * 1024L
            val maxThreads = preferredThreads.coerceIn(2, 6)
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, maxThreads)

            fun createWith(optLevel: OrtSession.SessionOptions.OptLevel, nThreads: Int, memPattern: Boolean, tryXnnpack: Boolean = true): OrtSession {
                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(optLevel)
                    setIntraOpNumThreads(nThreads)
                    setInterOpNumThreads(1)
                    setMemoryPatternOptimization(memPattern)
                    setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
                    if (tryXnnpack) {
                        // ARM64 NEON / FP16 XNNPACK acceleration (safe fallback to CPU if unsupported)
                        runCatching {
                            addXnnpack(mapOf("intra_op_num_threads" to "$nThreads"))
                        }
                    }
                }
                return env.createSession(modelFile.absolutePath, opts)
            }

            try {
                val env = OrtEnvironment.getEnvironment()
                var usedThreads = threads
                val newSession = try {
                    // For large 79M models (>100MB), BASIC_OPT avoids RAM spikes during graph optimization
                    val firstOpt = if (isLargeModel) {
                        OrtSession.SessionOptions.OptLevel.BASIC_OPT
                    } else {
                        OrtSession.SessionOptions.OptLevel.ALL_OPT
                    }
                    createWith(firstOpt, threads, memPattern = !isLargeModel)
                } catch (firstErr: Throwable) {
                    Log.w(TAG, "Primary ONNX load failed for ${modelFile.name}, retrying low-RAM mode", firstErr)
                    usedThreads = 2
                    createWith(OrtSession.SessionOptions.OptLevel.NO_OPT, 2, memPattern = false, tryXnnpack = false)
                }
                inspectModelMetadata(newSession)

                ortEnv = env
                session = newSession
                loadedModelPath = modelFile.absolutePath
                loadedFileName = modelFile.name
                loadedFileSizeBytes = modelFile.length()
                activeThreadCount = usedThreads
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
                    "Loaded Maia-3 ONNX (${modelFile.name}): tokens=$tokenInputName(C=$tokenChannels), " +
                        "selfElo=$selfEloInputName, oppoElo=$oppoEloInputName, " +
                        "eloInt64=$eloIsInt64, policyOut=$policyOutputName, threads=$usedThreads"
                )
                // v20.2 Silent ONNX Pre-Warmup (eliminates cold-start lag on move #1)
                runCatching {
                    val startPos = ChessBoard.startingPosition()
                    val warmTok = encodeTokens(startPos, listOf(startPos), tokenChannels, false)
                    val warmShape = longArrayOf(1L, 64L, tokenChannels.toLong())
                    OnnxTensor.createTensor(env, FloatBuffer.wrap(warmTok), warmShape).use { tokT ->
                        val warmInputs = LinkedHashMap<String, OnnxTensor>(3)
                        val warmCreated = ArrayList<OnnxTensor>(2)
                        warmInputs[tokenInputName] = tokT
                        selfEloInputName?.let { n -> createEloTensor(env, 2000, eloIsInt64).also { warmCreated.add(it); warmInputs[n] = it } }
                        oppoEloInputName?.let { n -> createEloTensor(env, 2000, eloIsInt64).also { warmCreated.add(it); warmInputs[n] = it } }
                        try {
                            newSession.run(warmInputs).use { }
                        } finally {
                            warmCreated.forEach { runCatching { it.close() } }
                        }
                    }
                }
                true
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to load Maia-3 ONNX model: ${modelFile.name}", e)
                closeInternal()
                lastError = "${modelFile.name}: ${e.message ?: e.javaClass.simpleName}"
                false
            }
        }
    }

    /**
     * Runs two consecutive fast inferences for [elo1] and [elo2] on the same board tensor.
     */
    suspend fun analyzeDualEloWithTopMoves(
        board: ChessBoard,
        history: List<ChessBoard>,
        elo1: Int,
        elo2: Int,
        oppoElo: Int? = null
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
        val cOppo = (oppoElo ?: cElo1).coerceIn(600, 2600)

        var top3Elo1: List<EngineMoveRecommendation> = emptyList()
        var top3Elo2: List<EngineMoveRecommendation> = emptyList()
        var rec2: EngineMoveRecommendation? = null
        var valueLogits0: FloatArray? = null

        // Fast-path: Single batched ONNX forward pass [2, 64, C] for both ELO-1 & ELO-2 at once
        if (supportsDynamicBatch && (selfEloInputName != null || oppoEloInputName != null)) {
            val batched = runBatchedDualEloTopK(
                env = env,
                session = activeSession,
                tokenData = tokenData,
                legalMoves = legalMoves,
                mirrorForBlack = mirrorForBlack,
                elo1 = cElo1,
                elo2 = cElo2,
                oppoElo = cOppo
            )
            if (batched != null) {
                top3Elo1 = batched.first
                top3Elo2 = batched.second
                valueLogits0 = batched.third
                rec2 = top3Elo2.firstOrNull()
            }
        }

        // Automatic fallback for fixed-batch-1 models
        if (top3Elo1.isEmpty()) {
            val tokenShape = longArrayOf(1L, 64L, tokenChannels.toLong())
            OnnxTensor.createTensor(env, FloatBuffer.wrap(tokenData), tokenShape).use { tokenTensor ->
                val res1 = runSingleEloTopKWithValue(
                    env = env,
                    session = activeSession,
                    tokenTensor = tokenTensor,
                    legalMoves = legalMoves,
                    mirrorForBlack = mirrorForBlack,
                    elo = cElo1,
                    oppoElo = cOppo,
                    source = EngineSource.MAIA_ELO_1,
                    k = 4
                )
                top3Elo1 = res1.first
                valueLogits0 = res1.second
                top3Elo2 = if (cElo2 == cElo1) {
                    top3Elo1.map { it.copy(source = EngineSource.MAIA_ELO_2, elo = cElo2) }
                } else {
                    runSingleEloTopK(
                        env = env,
                        session = activeSession,
                        tokenTensor = tokenTensor,
                        legalMoves = legalMoves,
                        mirrorForBlack = mirrorForBlack,
                        elo = cElo2,
                        oppoElo = cOppo,
                        source = EngineSource.MAIA_ELO_2,
                        k = 4
                    )
                }
                rec2 = top3Elo2.firstOrNull()
            }
        }

        val wdlAndCp = valueLogits0?.let { decodeWhiteWdlAndCp(it, sideToMoveIsWhite = !mirrorForBlack) }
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
            maia1Top3 = top3Elo1,
            maia2Top3 = top3Elo2,
            maiaWdl = wdlAndCp?.first,
            maiaEvalWhiteCp = wdlAndCp?.second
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

    /**
     * Maia policy-only top legal moves for a chosen side/self ELO. Used by Smart premove to
     * predict the opponent's most likely replies without running two full dual analyses.
     */
    suspend fun predictTopMovesForBoard(
        board: ChessBoard,
        history: List<ChessBoard>,
        sideElo: Int,
        opponentElo: Int,
        limit: Int = 3
    ): List<EngineMoveRecommendation> = mutex.withLock {
        val activeSession = session ?: return@withLock emptyList()
        val env = ortEnv ?: return@withLock emptyList()
        val legalMoves = MoveGenerator.generateLegalMoves(board)
        if (legalMoves.isEmpty()) return@withLock emptyList()

        val mirrorForBlack = board.sideToMove == Color.BLACK
        val tokenData = encodeTokens(board, history, tokenChannels, mirrorForBlack)
        val cSideElo = sideElo.coerceIn(600, 2600)
        val cOppoElo = opponentElo.coerceIn(600, 2600)
        return@withLock OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(tokenData),
            longArrayOf(1L, 64L, tokenChannels.toLong())
        ).use { tokenTensor ->
            runSingleEloTopK(
                env = env,
                session = activeSession,
                tokenTensor = tokenTensor,
                legalMoves = legalMoves,
                mirrorForBlack = mirrorForBlack,
                elo = cSideElo,
                oppoElo = cOppoElo,
                source = EngineSource.MAIA_ELO_1,
                k = limit.coerceIn(1, 8)
            )
        }
    }

    private fun runSingleEloTopKWithValue(
        env: OrtEnvironment,
        session: OrtSession,
        tokenTensor: OnnxTensor,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo: Int,
        oppoElo: Int = elo,
        source: EngineSource,
        k: Int
    ): Pair<List<EngineMoveRecommendation>, FloatArray?> {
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
                val t = createEloTensor(env, oppoElo, eloIsInt64)
                createdTensors.add(t)
                inputs[name] = t
            }

            session.run(inputs).use { result ->
                val rawOut = result.get(policyOutputName).orElse(result[0])
                val logits = extractLogits1D(rawOut.value) ?: return emptyList<EngineMoveRecommendation>() to null
                val moves = selectTopKLegalMoves(logits, legalMoves, mirrorForBlack, elo, source, k)
                val vLogits = valueOutputName?.let { vn ->
                    val rawV = result.get(vn).orElse(null)?.value
                    when (rawV) {
                        is FloatArray -> rawV
                        is Array<*> -> rawV.firstOrNull() as? FloatArray
                        else -> null
                    }
                }
                moves to vLogits
            }
        } catch (e: Exception) {
            Log.e(TAG, "Maia-3 inference failed for ELO $elo", e)
            lastError = e.message ?: "Inference error"
            emptyList<EngineMoveRecommendation>() to null
        } finally {
            createdTensors.forEach { it.close() }
        }
    }

    private fun runSingleEloTopK(
        env: OrtEnvironment,
        session: OrtSession,
        tokenTensor: OnnxTensor,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo: Int,
        oppoElo: Int = elo,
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
                val t = createEloTensor(env, oppoElo, eloIsInt64)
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

        // Official CSSLab/maia3 4352-class promotion head:
        // 4096..4351 = 4096 + (fromFile * 8 + toFile) * 4 + {Q=0, R=1, B=2, N=3}
        if (policySize >= 4352) {
            val promoOffset = when (promo) {
                PieceType.QUEEN -> 0
                PieceType.ROOK -> 1
                PieceType.BISHOP -> 2
                PieceType.KNIGHT -> 3
                else -> 0
            }
            val promoSlot = 4096 + (move.from.file * 8 + move.to.file) * 4 + promoOffset
            if (promoSlot in 0 until policySize) return promoSlot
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

        // Official Maia-3 8-history order: oldest-first (padding leading slots with earliest board)
        val frames = ArrayList<ChessBoard>(numHistoryFrames)
        if (history.isEmpty()) {
            repeat(numHistoryFrames) { frames.add(currentBoard) }
        } else {
            val recent = history.takeLast(numHistoryFrames)
            val padCount = (numHistoryFrames - recent.size).coerceAtLeast(0)
            val oldest = recent.first()
            repeat(padCount) { frames.add(oldest) }
            frames.addAll(recent)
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

        // 97th channel is the zero clock column per official Maia-3 spec (already 0.0f in FloatArray)
        if (channels == 97) {
            for (sqIdx in 0 until 64) {
                out[sqIdx * channels + 96] = 0.0f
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


    /**
     * Maia-3 Human Lookahead (v19.3):
     * Evaluates Maia-3's own top-N human candidate moves by running a single batched forward pass
     * through Maia-3's Value Head (`logits_value` = [loss, draw, win]) on the resulting positions.
     * Re-ranks human moves by combining Maia intuition (prior) + Maia human win-probability,
     * keeping play 100% human-like while eliminating 0-ply reflex blunders!
     */
    private fun countTotalPieces(board: ChessBoard): Int {
        var c = 0
        for (i in 0 until 64) {
            if (board.pieceAtIndex(i) != null) c++
        }
        return c
    }

    /**
     * Maia Vision v20.0 — 2-Ply Opponent-Reply Human Lookahead + Endgame Precision:
     * 1) Pass 1: Evaluates Maia's top candidates after our move in 1 batched ONNX pass [N, 64, C],
     *    reading BOTH 1-ply Value Head (win%) AND Opponent's #1 most likely human reply.
     * 2) Pass 2: Applies each opponent human reply and runs 1 batched Value Head pass [N, 64, C]
     *    to evaluate our resulting position 2 plies deep — catching 2-move traps, forks, and counterattacks
     *    purely with Maia-3's own neural network!
     * 3) Endgame Precision: When <= 8 pieces remain, boosts Value Head weight so Maia converts cleanly.
     */
    suspend fun refineWithHumanLookahead(
        board: ChessBoard,
        history: List<ChessBoard>,
        candidates: List<EngineMoveRecommendation>,
        selfElo: Int,
        oppoElo: Int? = null,
        maxCandidates: Int = 5,
        policyWeightPct: Int = 65
    ): List<EngineMoveRecommendation> = mutex.withLock {
        val activeSession = session ?: return@withLock candidates
        val env = ortEnv ?: return@withLock candidates
        if (valueOutputName == null || candidates.size < 2) return@withLock candidates

        val toEval = candidates.take(maxCandidates.coerceIn(2, 5))
        val cSelf = selfElo.coerceIn(600, 2600)
        val cOppo = (oppoElo ?: cSelf).coerceIn(600, 2600)
        val isEndgame = countTotalPieces(board) <= 8

        val childBoards = ArrayList<ChessBoard>(toEval.size)
        val childTokens = ArrayList<FloatArray>(toEval.size)
        for (cand in toEval) {
            val nextBoard = try {
                board.applyMove(cand.move)
            } catch (_: Exception) {
                return@withLock candidates
            }
            val nextHist = ArrayList<ChessBoard>(history.size + 1).apply {
                addAll(history)
                add(nextBoard)
            }
            val mirrorForOpp = nextBoard.sideToMove == Color.BLACK
            childBoards.add(nextBoard)
            childTokens.add(encodeTokens(nextBoard, nextHist, tokenChannels, mirrorForOpp))
        }

        // Pass 1: Batched [N, 64, C] -> Opponent 1-ply win% AND opponent's #1 most likely human reply
        val pass1 = runBatchPolicyAndValue(
            env = env,
            session = activeSession,
            tokenList = childTokens,
            boards = childBoards,
            selfElo = cOppo,
            oppoElo = cSelf
        ) ?: return@withLock candidates

        val our1PlyWin = FloatArray(toEval.size) { i -> (1.0f - pass1[i].first).coerceIn(0f, 1f) }

        // Pass 2 (2-Ply Opponent-Reply): Apply opponent's top human reply for each candidate
        val ply2Tokens = ArrayList<FloatArray>(toEval.size)
        val hasPly2 = BooleanArray(toEval.size)
        for (i in toEval.indices) {
            val oppReply = pass1[i].second
            if (oppReply != null) {
                val afterReply = try {
                    childBoards[i].applyMove(oppReply)
                } catch (_: Exception) {
                    null
                }
                if (afterReply != null) {
                    val hist2 = ArrayList<ChessBoard>(history.size + 2).apply {
                        addAll(history)
                        add(childBoards[i])
                        add(afterReply)
                    }
                    val mirrorForUs = afterReply.sideToMove == Color.BLACK
                    ply2Tokens.add(encodeTokens(afterReply, hist2, tokenChannels, mirrorForUs))
                    hasPly2[i] = true
                }
            }
        }

        val ply2Values = if (ply2Tokens.isNotEmpty()) {
            runBatchWinProbs(env, activeSession, ply2Tokens, cSelf, cOppo)
        } else {
            null
        }

        var ply2Cursor = 0
        val ourFinalValue = FloatArray(toEval.size) { i ->
            val v1 = our1PlyWin[i]
            if (hasPly2[i] && ply2Values != null && ply2Cursor < ply2Values.size) {
                val v2 = ply2Values[ply2Cursor++].coerceIn(0f, 1f)
                0.40f * v1 + 0.60f * v2
            } else {
                v1
            }
        }

        // Normalize both signals relative to the best candidate so Policy Intuition % has a
        // predictable, monotonic effect across positions (raw policy probabilities are often <0.25).
        val maxPolicy = toEval.maxOf { (it.probability ?: 0.01f).coerceAtLeast(0.01f) }.coerceAtLeast(0.01f)
        val maxValue = ourFinalValue.maxOrNull() ?: 0.5f
        val minValue = ourFinalValue.minOrNull() ?: 0.5f

        val scored = toEval.mapIndexed { idx, rec ->
            val combined = MaiaScoringPolicy.blendCandidate(
                policyProbability = rec.probability ?: 0.01f,
                valueScore = ourFinalValue[idx],
                maxPolicy = maxPolicy,
                minValue = minValue,
                maxValue = maxValue,
                policyWeightPct = policyWeightPct,
                isEndgame = isEndgame
            )
            Triple(rec, combined, ourFinalValue[idx])
        }.sortedWith(compareByDescending<Triple<EngineMoveRecommendation, Float, Float>> { it.second }
            .thenByDescending { it.third })

        scored.map { it.first }
    }

    /**
     * Runs one batched ONNX forward pass returning (sideToMoveWinProb, topHumanLegalMove) per board.
     */
    private fun runBatchPolicyAndValue(
        env: OrtEnvironment,
        session: OrtSession,
        tokenList: List<FloatArray>,
        boards: List<ChessBoard>,
        selfElo: Int,
        oppoElo: Int
    ): List<Pair<Float, Move?>>? {
        val vName = valueOutputName ?: return null
        val batch = tokenList.size
        if (batch == 0) return null
        val singleSize = tokenList[0].size
        val useBatch = supportsDynamicBatch || batch == 1

        if (useBatch) {
            val flat = FloatArray(singleSize * batch)
            for (i in 0 until batch) {
                System.arraycopy(tokenList[i], 0, flat, i * singleSize, singleSize)
            }
            val inputs = LinkedHashMap<String, OnnxTensor>(3)
            val created = ArrayList<OnnxTensor>(3)
            try {
                val tok = OnnxTensor.createTensor(env, FloatBuffer.wrap(flat), longArrayOf(batch.toLong(), 64L, tokenChannels.toLong()))
                created.add(tok)
                inputs[tokenInputName] = tok
                selfEloInputName?.let { name ->
                    val t = createRepeatedEloTensor(env, selfElo, batch, eloIsInt64)
                    created.add(t)
                    inputs[name] = t
                }
                oppoEloInputName?.let { name ->
                    val t = createRepeatedEloTensor(env, oppoElo, batch, eloIsInt64)
                    created.add(t)
                    inputs[name] = t
                }
                session.run(inputs).use { result ->
                    val valRaw = result.get(vName).orElse(null)?.value
                    val polRaw = result.get(policyOutputName).orElse(result[0]).value
                    val valBatch = valRaw as? Array<*>
                    val polBatch = polRaw as? Array<*>
                    if (valBatch != null && polBatch != null && valBatch.size >= batch && polBatch.size >= batch) {
                        return List(batch) { i ->
                            val vLogits = valBatch[i] as? FloatArray
                            val pLogits = polBatch[i] as? FloatArray
                            val wp = if (vLogits != null) valueLogitsToWinProb(vLogits) else 0.5f
                            val topMove = if (pLogits != null) {
                                val b = boards[i]
                                val legal = MoveGenerator.generateLegalMoves(b)
                                selectTopKLegalMoves(pLogits, legal, b.sideToMove == Color.BLACK, selfElo, EngineSource.MAIA_ELO_1, 1).firstOrNull()?.move
                            } else null
                            wp to topMove
                        }
                    }
                }
            } catch (_: Exception) {
                supportsDynamicBatch = false
            } finally {
                created.forEach { runCatching { it.close() } }
            }
        }
        // Fallback for batch=1 models
        val singleVals = runBatchWinProbs(env, session, tokenList, selfElo, opponentElo = oppoElo) ?: return null
        return List(batch) { i ->
            val b = boards[i]
            val legal = MoveGenerator.generateLegalMoves(b)
            val reply = OnnxTensor.createTensor(
                env,
                FloatBuffer.wrap(tokenList[i]),
                longArrayOf(1L, 64L, tokenChannels.toLong())
            ).use { tensor ->
                runSingleEloTopK(
                    env, session, tensor, legal, b.sideToMove == Color.BLACK,
                    elo = selfElo, oppoElo = oppoElo,
                    source = EngineSource.MAIA_ELO_1, k = 1
                ).firstOrNull()?.move
            }
            singleVals[i] to reply
        }
    }

    private fun valueLogitsToWinProb(v: FloatArray): Float {
        if (v.size < 3) return 0.5f
        val maxV = maxOf(v[0], v[1], v[2]).toDouble()
        val eLoss = exp(v[0] - maxV)
        val eDraw = exp(v[1] - maxV)
        val eWin = exp(v[2] - maxV)
        val sum = (eLoss + eDraw + eWin).coerceAtLeast(1e-9)
        return ((eWin + 0.5 * eDraw) / sum).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Evaluates a list of encoded board tokens through Maia-3's Value Head,
     * returning side-to-move win probabilities [0..1] (handles both dynamic batch & batch=1 models).
     */
    private fun runBatchWinProbs(
        env: OrtEnvironment,
        session: OrtSession,
        tokenList: List<FloatArray>,
        sideToMoveElo: Int,
        opponentElo: Int
    ): FloatArray? {
        val vName = valueOutputName ?: return null
        val batch = tokenList.size
        if (batch == 0) return null
        val singleSize = tokenList[0].size
        if (supportsDynamicBatch || batch == 1) {
            val flat = FloatArray(singleSize * batch)
            for (i in 0 until batch) {
                System.arraycopy(tokenList[i], 0, flat, i * singleSize, singleSize)
            }
            val raw = runBatchValueHead(env, session, vName, flat, batch, sideToMoveElo, opponentElo)
            if (raw != null && raw.size >= batch) {
                return FloatArray(batch) { i -> valueLogitsToWinProb(raw[i]) }
            }
        }
        // Sequential batch=1 fallback
        val out = FloatArray(batch) { 0.5f }
        for (i in 0 until batch) {
            val raw = runBatchValueHead(env, session, vName, tokenList[i], 1, sideToMoveElo, opponentElo)
            if (raw != null && raw.isNotEmpty()) {
                out[i] = valueLogitsToWinProb(raw[0])
            }
        }
        return out
    }

    private fun runBatchValueHead(
        env: OrtEnvironment,
        session: OrtSession,
        valOutName: String,
        batchTokens: FloatArray,
        batchSize: Int,
        sideToMoveElo: Int,
        opponentElo: Int
    ): List<FloatArray>? {
        val inputs = LinkedHashMap<String, OnnxTensor>(3)
        val created = ArrayList<OnnxTensor>(3)
        return try {
            val tokTensor = OnnxTensor.createTensor(
                env,
                FloatBuffer.wrap(batchTokens),
                longArrayOf(batchSize.toLong(), 64L, tokenChannels.toLong())
            )
            created.add(tokTensor)
            inputs[tokenInputName] = tokTensor

            selfEloInputName?.let { name ->
                val t = createRepeatedEloTensor(env, sideToMoveElo, batchSize, eloIsInt64)
                created.add(t)
                inputs[name] = t
            }
            oppoEloInputName?.let { name ->
                val t = createRepeatedEloTensor(env, opponentElo, batchSize, eloIsInt64)
                created.add(t)
                inputs[name] = t
            }

            session.run(inputs).use { result ->
                val rawOut = result.get(valOutName).orElse(null) ?: return null
                when (val v = rawOut.value) {
                    is Array<*> -> v.mapNotNull { it as? FloatArray }
                    is FloatArray -> if (batchSize == 1) listOf(v) else null
                    else -> null
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Value head batch lookahead skipped: ${e.message}")
            null
        } finally {
            created.forEach { it.close() }
        }
    }

    private fun createRepeatedEloTensor(env: OrtEnvironment, elo: Int, batchSize: Int, asInt64: Boolean): OnnxTensor {
        return when {
            asInt64 -> OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(batchSize) { elo.toLong() }), longArrayOf(batchSize.toLong()))
            eloIsInt32 -> OnnxTensor.createTensor(env, IntBuffer.wrap(IntArray(batchSize) { elo }), longArrayOf(batchSize.toLong()))
            else -> OnnxTensor.createTensor(env, FloatBuffer.wrap(FloatArray(batchSize) { elo.toFloat() }), longArrayOf(batchSize.toLong()))
        }
    }

    private fun decodeWhiteWdlAndCp(v: FloatArray, sideToMoveIsWhite: Boolean): Pair<WdlProbs, Int>? {
        if (v.size < 3) return null
        val maxV = maxOf(v[0], v[1], v[2]).toDouble()
        val eLoss = exp(v[0] - maxV)
        val eDraw = exp(v[1] - maxV)
        val eWin = exp(v[2] - maxV)
        val sum = (eLoss + eDraw + eWin).coerceAtLeast(1e-9)
        val stmWin = eWin / sum
        val stmDraw = eDraw / sum
        val stmLoss = eLoss / sum
        val wProb = if (sideToMoveIsWhite) stmWin else stmLoss
        val bProb = if (sideToMoveIsWhite) stmLoss else stmWin
        val wPct = (wProb * 100.0).roundToInt().coerceIn(0, 100)
        val dPct = (stmDraw * 100.0).roundToInt().coerceIn(0, 100 - wPct)
        val bPct = (100 - wPct - dPct).coerceAtLeast(0)
        val whiteExpected = (wProb + 0.5 * stmDraw).coerceIn(0.015, 0.985)
        // Inverse of Lichess logistic curve (k = 0.00368208) for smooth White-perspective eval cp
        val whiteCp = (-ln((1.0 - whiteExpected) / whiteExpected) / 0.00368208).roundToInt().coerceIn(-1000, 1000)
        return WdlProbs(whitePct = wPct, drawPct = dPct, blackPct = bPct) to whiteCp
    }

    /**
     * Evaluates candidate moves with Maia's Value head and predicts the opponent's most likely reply
     * in one batched pass. Runs entirely on Maia's neural network.
     */
    suspend fun evaluateMaiaCandidates(
        board: ChessBoard,
        history: List<ChessBoard>,
        candidates: List<EngineMoveRecommendation>,
        selfElo: Int,
        oppoElo: Int? = null,
        maxCandidates: Int = 5
    ): List<MaiaCandidateEvaluation> = mutex.withLock {
        val activeSession = session ?: return@withLock emptyList()
        val env = ortEnv ?: return@withLock emptyList()
        if (valueOutputName == null || candidates.isEmpty()) return@withLock emptyList()

        val toEval = candidates.take(maxCandidates.coerceIn(1, 8))
        val cSelf = selfElo.coerceIn(600, 2600)
        val cOpp = (oppoElo ?: cSelf).coerceIn(600, 2600)
        val tokens = ArrayList<FloatArray>(toEval.size)
        val validMoves = ArrayList<Move>(toEval.size)
        val childBoards = ArrayList<ChessBoard>(toEval.size)

        for (cand in toEval) {
            val nextBoard = try {
                board.applyMove(cand.move)
            } catch (_: Exception) {
                continue
            }
            val nextHist = ArrayList<ChessBoard>(history.size + 1).apply {
                addAll(history)
                add(nextBoard)
            }
            val mirrorForOpp = nextBoard.sideToMove == Color.BLACK
            tokens.add(encodeTokens(nextBoard, nextHist, tokenChannels, mirrorForOpp))
            validMoves.add(cand.move)
            childBoards.add(nextBoard)
        }
        if (tokens.isEmpty()) return@withLock emptyList()

        // On child boards it is the opponent's turn; 1 - opponentExpectedScore is our expected score.
        val pass = runBatchPolicyAndValue(env, activeSession, tokens, childBoards, cOpp, cSelf)
            ?: return@withLock emptyList()
        validMoves.indices.mapNotNull { i ->
            pass.getOrNull(i)?.let { item ->
                MaiaCandidateEvaluation(
                    move = validMoves[i],
                    expectedScore = (1.0f - item.first).coerceIn(0f, 1f),
                    opponentReply = item.second
                )
            }
        }
    }

    /**
     * Maia Vision v20.2 — Maia-Only Human 3-Ply Continuation Line:
     * Predicts Opponent's most likely human reply (at opponent's ELO) + our natural human follow-up,
     * formatted in clean SAN (e.g. "e4 → c5 (48%) → Nf3") using Maia Policy and Value only.
     */
    suspend fun predictMaiaContinuationLine(
        board: ChessBoard,
        history: List<ChessBoard>,
        topMove: Move,
        selfElo: Int,
        oppoElo: Int? = null
    ): String? = mutex.withLock {
        val activeSession = session ?: return@withLock null
        val env = ortEnv ?: return@withLock null
        val cSelf = selfElo.coerceIn(600, 2600)
        val cOpp = (oppoElo ?: cSelf).coerceIn(600, 2600)

        val san1 = BoardInsightsAnalyzer.moveToSan(board, topMove)
        val board1 = try { board.applyMove(topMove) } catch (_: Exception) { return@withLock null }
        val legal1 = MoveGenerator.generateLegalMoves(board1)
        if (legal1.isEmpty()) return@withLock san1

        val hist1 = (history + board1).takeLast(16)
        val mirror1 = board1.sideToMove == Color.BLACK
        val tok1 = encodeTokens(board1, hist1, tokenChannels, mirror1)
        val reply = OnnxTensor.createTensor(env, FloatBuffer.wrap(tok1), longArrayOf(1L, 64L, tokenChannels.toLong())).use { t ->
            runSingleEloTopK(env, activeSession, t, legal1, mirror1, elo = cOpp, oppoElo = cSelf, source = EngineSource.MAIA_ELO_1, k = 1).firstOrNull()
        } ?: return@withLock san1

        val san2 = BoardInsightsAnalyzer.moveToSan(board1, reply.move)
        val replyPct = ((reply.probability ?: 0f) * 100f).roundToInt().coerceIn(1, 99)
        val board2 = try { board1.applyMove(reply.move) } catch (_: Exception) { return@withLock "$san1 → $san2 ($replyPct%)" }
        val legal2 = MoveGenerator.generateLegalMoves(board2)
        if (legal2.isEmpty()) return@withLock "$san1 → $san2 ($replyPct%)"

        val hist2 = (hist1 + board2).takeLast(16)
        val mirror2 = board2.sideToMove == Color.BLACK
        val tok2 = encodeTokens(board2, hist2, tokenChannels, mirror2)
        val follow = OnnxTensor.createTensor(env, FloatBuffer.wrap(tok2), longArrayOf(1L, 64L, tokenChannels.toLong())).use { t ->
            runSingleEloTopK(env, activeSession, t, legal2, mirror2, elo = cSelf, oppoElo = cOpp, source = EngineSource.MAIA_ELO_1, k = 1).firstOrNull()
        } ?: return@withLock "$san1 → $san2 ($replyPct%)"

        val san3 = BoardInsightsAnalyzer.moveToSan(board2, follow.move)
        "$san1 → $san2 ($replyPct%) → $san3"
    }

    private fun runBatchedDualEloTopK(
        env: OrtEnvironment,
        session: OrtSession,
        tokenData: FloatArray,
        legalMoves: List<Move>,
        mirrorForBlack: Boolean,
        elo1: Int,
        elo2: Int,
        oppoElo: Int = elo1
    ): Triple<List<EngineMoveRecommendation>, List<EngineMoveRecommendation>, FloatArray?>? {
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
                val t = createBatchEloTensor(env, oppoElo, oppoElo, eloIsInt64)
                created.add(t)
                inputs[name] = t
            }

            session.run(inputs).use { result ->
                val rawOut = result.get(policyOutputName).orElse(result[0])
                val batchArr = rawOut.value as? Array<*> ?: return null
                if (batchArr.size < 2) return null
                val logits0 = batchArr[0] as? FloatArray ?: return null
                val logits1 = batchArr[1] as? FloatArray ?: return null
                val top1List = selectTopKLegalMoves(logits0, legalMoves, mirrorForBlack, elo1, EngineSource.MAIA_ELO_1, 4)
                val top2List = selectTopKLegalMoves(logits1, legalMoves, mirrorForBlack, elo2, EngineSource.MAIA_ELO_2, 4)
                val valLogits0 = valueOutputName?.let { vn ->
                    val rawV = result.get(vn).orElse(null)?.value
                    when (rawV) {
                        is Array<*> -> rawV.firstOrNull() as? FloatArray
                        is FloatArray -> rawV
                        else -> null
                    }
                }
                Triple(top1List, top2List, valLogits0)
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
        return when {
            asInt64 -> OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(elo1.toLong(), elo2.toLong())), longArrayOf(2L))
            eloIsInt32 -> OnnxTensor.createTensor(env, IntBuffer.wrap(intArrayOf(elo1, elo2)), longArrayOf(2L))
            else -> OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(elo1.toFloat(), elo2.toFloat())), longArrayOf(2L))
        }
    }

    private fun createEloTensor(env: OrtEnvironment, elo: Int, asInt64: Boolean): OnnxTensor {
        return when {
            asInt64 -> OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(elo.toLong())), longArrayOf(1L))
            eloIsInt32 -> OnnxTensor.createTensor(env, IntBuffer.wrap(intArrayOf(elo)), longArrayOf(1L))
            else -> OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(elo.toFloat())), longArrayOf(1L))
        }
    }

    private fun inspectModelMetadata(session: OrtSession) {
        tokenInputName = "tokens"
        tokenChannels = 12
        selfEloInputName = null
        oppoEloInputName = null
        eloIsInt64 = false
        eloIsInt32 = false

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
                    eloIsInt32 = tensorInfo.type == OnnxJavaType.INT32
                }
                lower.contains("oppo") || lower.contains("opp") || lower == "elo_2" -> {
                    oppoEloInputName = name
                    eloIsInt64 = tensorInfo.type == OnnxJavaType.INT64
                    eloIsInt32 = tensorInfo.type == OnnxJavaType.INT32
                }
            }
        }

        // Choose policy output (prefer logits_move / policy / largest 1D vector)
        policyOutputName = session.outputNames.firstOrNull {
            val l = it.lowercase()
            l.contains("move") || l.contains("policy")
        } ?: session.outputNames.firstOrNull {
            it.lowercase().contains("logit") && !it.lowercase().contains("value")
        } ?: session.outputNames.first()

        // Detect Maia-3 Value Head (logits_value [batch, 3] = [loss, draw, win])
        valueOutputName = session.outputNames.firstOrNull {
            val l = it.lowercase()
            l.contains("value") || l.contains("wdl")
        }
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
