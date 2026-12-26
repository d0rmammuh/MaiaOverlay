package com.maiavision.engine

import android.content.Context
import android.util.LruCache
import com.maiavision.BotMoveSelector
import com.maiavision.SmartPremoveOption
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.ModelManager
import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.PieceType
import com.maiavision.chess.TacticalScanner
import com.maiavision.data.OverlayPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Maia-only analysis coordinator.
 * Policy produces human candidates, Value evaluates every candidate, 2-ply Maia lookahead refines
 * the ranking, and local chess rules provide exact checkmate / hanging-piece safety checks.
 */
class EngineCoordinator(
    @Suppress("UNUSED_PARAMETER") context: Context,
    private val modelManager: ModelManager,
    private val scope: CoroutineScope
) : AutoCloseable {

    private val maiaEngine = Maia3Engine()
    private val ponderCache = LruCache<String, AnalysisResult>(96)

    private val _analysisResult = MutableStateFlow(AnalysisResult())
    val analysisResult: StateFlow<AnalysisResult> = _analysisResult.asStateFlow()

    private val swapMutex = Mutex()

    @Volatile
    var activeModelSlot: MaiaModelSlot? = null
        private set

    @Volatile
    var lastSlotSwitchError: String? = null
        private set

    private var activeJob: Job? = null
    private var ponderJob: Job? = null

    val isMaiaLoaded: Boolean get() = maiaEngine.isLoaded

    fun getMaiaDiagnostics(): MaiaDiagnosticsSnapshot = maiaEngine.getDiagnostics()

    suspend fun runMaiaSelfTest(elo: Int = 1500): MaiaDiagnosticsSnapshot = maiaEngine.runSelfTest(elo)

    suspend fun unloadMaiaModel() = swapMutex.withLock {
        activeJob?.cancel()
        ponderJob?.cancel()
        ponderCache.evictAll()
        maiaEngine.unloadModel()
        activeModelSlot = null
        _analysisResult.value = AnalysisResult()
    }

    /**
     * Zero-crash Single-Active-Session Swap: closes the previous OrtSession before loading the
     * target slot, with resilient fallback across all installed slots.
     */
    suspend fun switchMaiaSlot(
        target: MaiaModelSlot,
        forceReload: Boolean = false
    ): Pair<MaiaModelSlot?, Boolean> = swapMutex.withLock {
        modelManager.refreshStatus()
        val candidates = listOf(target, MaiaModelSlot.BALANCED, MaiaModelSlot.FAST, MaiaModelSlot.PRO)
            .distinct()
            .mapNotNull { slot -> modelManager.getSlotFile(slot)?.let { slot to it } }
        if (candidates.isEmpty()) {
            activeJob?.cancel()
            ponderJob?.cancel()
            ponderCache.evictAll()
            maiaEngine.unloadModel()
            activeModelSlot = null
            return@withLock null to false
        }
        val (firstSlot, _) = candidates.first()
        if (!forceReload && activeModelSlot == firstSlot && maiaEngine.isLoaded) {
            return@withLock firstSlot to true
        }
        activeJob?.cancel()
        ponderJob?.cancel()
        ponderCache.evictAll()
        lastSlotSwitchError = null
        for ((slot, file) in candidates) {
            val ok = maiaEngine.loadModel(
                modelFile = file,
                preferredThreads = slot.recommendedThreads,
                forceReload = forceReload
            )
            if (ok) {
                activeModelSlot = slot
                return@withLock slot to (slot == target)
            } else if (slot == target) {
                lastSlotSwitchError = maiaEngine.getDiagnostics().lastError ?: "Failed to load ${file.name}"
            }
        }
        activeModelSlot = null
        null to false
    }

    suspend fun initializeEngines(preferredSlot: MaiaModelSlot = MaiaModelSlot.BALANCED): Boolean {
        modelManager.refreshStatus()
        val (_, maiaOk) = switchMaiaSlot(preferredSlot, forceReload = false)
        return maiaOk
    }

    private fun buildCacheKey(fen: String, prefs: OverlayPreferences): String {
        val boardPart = fen.split(' ').take(4).joinToString(" ")
        return "$boardPart|${activeModelSlot?.slotKey}|${prefs.maiaElo1}|${prefs.maiaElo2}|" +
            "${prefs.bulletBotFastPath}|${prefs.bulletTurboMode}|${prefs.speedPreset.name}|" +
            "${prefs.blunderShieldEnabled}|${prefs.botBlunderGuard}|${prefs.botActiveForEngine}|" +
            "${prefs.maiaHumanLookahead}|${prefs.maiaProOpponentLock}|${prefs.maiaLookaheadCandidates}|" +
            "${prefs.maiaLookaheadPolicyPct}|${prefs.maiaValueScoring}|${prefs.botHumanEnhance}"
    }

    fun analyzePosition(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences,
        opponentRating: Int? = null,
        isTimeScramble: Boolean = false
    ) {
        val fen = board.toFen()
        val key = buildCacheKey(fen, prefs)
        activeJob?.cancel()
        ponderJob?.cancel()

        val cached = ponderCache.get(key)
        if (cached != null) {
            _analysisResult.value = cached.copy(
                fen = fen,
                isAnalyzing = false,
                timestampMs = System.currentTimeMillis()
            )
            schedulePonderPreAnalysis(board, history, prefs, cached, opponentRating, isTimeScramble)
            return
        }

        _analysisResult.value = AnalysisResult(
            fen = fen,
            isAnalyzing = true,
            timestampMs = System.currentTimeMillis()
        )

        activeJob = scope.launch(Dispatchers.Default) {
            val result = computeMaiaAnalysis(board, history, prefs, opponentRating, isTimeScramble)
            currentCoroutineContext().ensureActive()
            _analysisResult.value = result
            ponderCache.put(key, result)
            schedulePonderPreAnalysis(board, history, prefs, result, opponentRating, isTimeScramble)
        }
    }

    private suspend fun computeMaiaAnalysis(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences,
        opponentRating: Int?,
        isTimeScramble: Boolean,
        includeContinuation: Boolean = true
    ): AnalysisResult {
        val fen = board.toFen()
        val legalMoves = MoveGenerator.generateLegalMoves(board)
        if (!maiaEngine.isLoaded || legalMoves.isEmpty()) {
            return AnalysisResult(fen = fen, isAnalyzing = false, stageOneReady = true)
        }

        val effectiveOppoElo = if (prefs.maiaProOpponentLock) {
            prefs.maiaElo1
        } else {
            (opponentRating ?: prefs.maiaElo1).coerceIn(600, 2600)
        }

        // Always run Maia for analysis/bot even when the player hides arrows on the board.
        val maiaRes = maiaEngine.analyzeDualEloWithTopMoves(
            board = board,
            history = history,
            elo1 = prefs.maiaElo1,
            elo2 = prefs.maiaElo2,
            oppoElo = effectiveOppoElo
        )
        currentCoroutineContext().ensureActive()

        val (mergedTop, dualAgreed) = mergeDualEloTop3(
            elo1Moves = maiaRes.maia1Top3,
            elo2Moves = maiaRes.maia2Top3,
            elo1 = prefs.maiaElo1,
            elo2 = prefs.maiaElo2
        )

        val lookaheadPool = (maiaRes.maia1Top3 + maiaRes.maia2Top3 + mergedTop)
            .distinctBy { it.move }
        var refinedTop = mergedTop

        // Honor Human Lookahead in Bullet too; only true low-clock scramble skips the extra pass.
        if (prefs.maiaHumanLookahead && !isTimeScramble && lookaheadPool.size >= 2) {
            val maxLookahead = if (prefs.bulletTurboMode || prefs.bulletBotFastPath) {
                prefs.maiaLookaheadCandidates.coerceIn(2, 5).coerceAtMost(3)
            } else {
                prefs.maiaLookaheadCandidates.coerceIn(2, 5)
            }
            val lookaheadRes = maiaEngine.refineWithHumanLookahead(
                board = board,
                history = history,
                candidates = lookaheadPool,
                selfElo = prefs.maiaElo1,
                oppoElo = effectiveOppoElo,
                maxCandidates = maxLookahead,
                policyWeightPct = prefs.maiaLookaheadPolicyPct.coerceIn(55, 85)
            )
            currentCoroutineContext().ensureActive()
            if (lookaheadRes.isNotEmpty()) {
                val metaByMove = (lookaheadPool + mergedTop).associateBy { it.move }
                val orderedMoves = (lookaheadRes.map { it.move } + mergedTop.map { it.move }).distinct()
                refinedTop = orderedMoves.take(3).mapNotNull { mv -> metaByMove[mv] }
            }
        }

        val needCandidateValues = prefs.maiaValueScoring || prefs.botHumanEnhance ||
            prefs.blunderShieldEnabled || (prefs.botActiveForEngine && prefs.botBlunderGuard)
        val scorePool = (refinedTop + mergedTop + listOfNotNull(maiaRes.maia1, maiaRes.maia2))
            .distinctBy { it.move }
        val candidateEvals = if (needCandidateValues && scorePool.isNotEmpty()) {
            maiaEngine.evaluateMaiaCandidates(
                board = board,
                history = history,
                candidates = scorePool,
                selfElo = prefs.maiaElo1,
                oppoElo = effectiveOppoElo,
                maxCandidates = if (prefs.bulletBotFastPath || isTimeScramble) 3 else 5
            )
        } else {
            emptyList()
        }
        currentCoroutineContext().ensureActive()

        val winMap = candidateEvals.associate { it.move to it.expectedScore }
        val whiteCpMap = candidateEvals.associate {
            it.move to expectedScoreToMoverCp(it.expectedScore).let { cp ->
                if (board.sideToMove == Color.WHITE) cp else -cp
            }
        }
        val repliesMap = candidateEvals.mapNotNull { ev ->
            ev.opponentReply?.let { ev.move to it }
        }.toMap()

        refinedTop = refinedTop.map { rec ->
            val moverCp = winMap[rec.move]?.let(::expectedScoreToMoverCp)
            val mate = if (isImmediateCheckmate(board, rec.move)) 1 else null
            rec.copy(centipawns = moverCp ?: rec.centipawns, mateIn = mate)
        }

        val base = AnalysisResult(
            fen = fen,
            maia1 = refinedTop.firstOrNull() ?: maiaRes.maia1,
            maia2 = maiaRes.maia2,
            maiaTopMoves = refinedTop,
            dualEloAgreedOnTop = dualAgreed,
            maiaWdl = maiaRes.maiaWdl,
            maiaEvalWhiteCp = maiaRes.maiaEvalWhiteCp,
            maiaEvalWhiteMate = refinedTop.firstOrNull()?.mateIn?.let { m ->
                if (board.sideToMove == Color.WHITE) m else -m
            },
            maiaMoveWinProbs = winMap,
            maiaMoveEvalWhiteCp = whiteCpMap,
            maiaOpponentReplies = repliesMap,
            isAnalyzing = false,
            stageOneReady = true,
            timestampMs = System.currentTimeMillis()
        )

        val shieldNeeded = prefs.blunderShieldEnabled || (prefs.botActiveForEngine && prefs.botBlunderGuard)
        var result = if (shieldNeeded) applyMaiaBlunderShield(board, base) else base

        // Maia predicted opponent reply used as fallback threat indicator when it wins material or gives check.
        val bestSafe = result.maiaTopMoves.firstOrNull { it.move !in result.blunderMoves } ?: result.maiaTopMoves.firstOrNull()
        val predictedThreat = bestSafe?.let { topRec ->
            val reply = repliesMap[topRec.move]
            if (reply != null && isMeaningfulOpponentReply(board, topRec.move, reply)) reply else null
        }
        result = result.copy(threatMove = predictedThreat)

        if (includeContinuation && !prefs.bulletBotFastPath && !isTimeScramble) {
            val safeRoot = result.maiaTopMoves.firstOrNull { it.move !in result.blunderMoves }?.move
                ?: result.maia1?.move
            if (safeRoot != null) {
                val line = maiaEngine.predictMaiaContinuationLine(
                    board = board,
                    history = history,
                    topMove = safeRoot,
                    selfElo = prefs.maiaElo1,
                    oppoElo = effectiveOppoElo
                )
                if (!line.isNullOrBlank()) {
                    result = result.copy(
                        maiaContinuationLine = line,
                        pvLine = line.split("→").map { it.trim().substringBefore(" (") }.filter { it.isNotEmpty() }
                    )
                }
            }
        }
        return result.copy(timestampMs = System.currentTimeMillis())
    }

    /**
     * Maia Value + exact board-rule Blunder Shield. Soft flags come from Maia Value score drop;
     * hard flags are immediate checkmate loss or net hanging material. Never leaves zero options.
     */
    private fun applyMaiaBlunderShield(board: ChessBoard, res: AnalysisResult): AnalysisResult {
        if (res.maiaTopMoves.isEmpty()) return res
        val bestWin = res.maiaMoveWinProbs.values.maxOrNull()
        val totalPieces = (0..63).count { board.pieceAtIndex(it) != null }
        val dropThreshold = if (totalPieces <= 10) 0.09f else 0.14f

        val originalTop = res.maiaTopMoves.first().move
        val blunderMap = LinkedHashMap<Move, String>(3)

        res.maiaTopMoves.forEach { rec ->
            val reason = evaluateMaiaMoveRisk(board, rec.move, res.maiaMoveWinProbs[rec.move], bestWin, dropThreshold)
            if (reason != null) blunderMap[rec.move] = reason
        }
        if (blunderMap.isEmpty()) return res

        var reordered = res.maiaTopMoves.sortedBy { if (blunderMap.containsKey(it.move)) 1 else 0 }
        if (reordered.none { !blunderMap.containsKey(it.move) }) {
            val fallback = reordered.firstOrNull { blunderMap[it.move]?.startsWith("Mate in 1") == false }
                ?: reordered.first()
            blunderMap.remove(fallback.move)
            reordered = reordered.sortedBy { if (blunderMap.containsKey(it.move)) 1 else 0 }
        }

        val originalReason = blunderMap[originalTop]
        val originalUnsafe = if (originalReason != null) originalTop else null

        return res.copy(
            maiaTopMoves = reordered,
            maia1 = reordered.firstOrNull() ?: res.maia1,
            blunderShieldTriggered = originalUnsafe != null,
            shieldedMaiaMove = originalUnsafe,
            shieldReason = originalReason,
            blunderMoves = blunderMap
        )
    }

    private fun evaluateMaiaMoveRisk(
        board: ChessBoard,
        move: Move,
        moveWin: Float?,
        bestWin: Float?,
        dropThreshold: Float
    ): String? {
        val afterMove = try {
            board.applyMove(move)
        } catch (_: Exception) {
            return null
        }
        val oppMoves = MoveGenerator.generateLegalMoves(afterMove)
        val allowsMateIn1 = oppMoves.any { oppMove ->
            val afterOpp = afterMove.applyMove(oppMove)
            afterOpp.isInCheck(board.sideToMove) && MoveGenerator.generateLegalMoves(afterOpp).isEmpty()
        }
        if (allowsMateIn1) return "Mate in 1!"

        val netSeeLoss = computeNetHangingLoss(board, afterMove, move)
        if (netSeeLoss >= 3) return "Hangs -$netSeeLoss"

        if (moveWin != null && bestWin != null) {
            val drop = bestWin - moveWin
            if (drop >= dropThreshold) {
                val pct = (drop * 100f).roundToInt().coerceAtLeast(1)
                return "Value -$pct%"
            }
        }
        return null
    }

    private fun computeNetHangingLoss(board: ChessBoard, afterMove: ChessBoard, move: Move): Int {
        if (afterMove.isInCheck(afterMove.sideToMove)) return 0
        val rawSeeLoss = TacticalScanner.computeStaticExchangeGain(afterMove, move.to, afterMove.sideToMove)
        if (rawSeeLoss <= 0) return 0
        val capturedPiece = board.pieceAt(move.to)
        val capturedVal = when {
            capturedPiece != null -> pieceValPawns(capturedPiece.type)
            board.pieceAt(move.from)?.type == PieceType.PAWN && move.to == board.enPassantSquare -> 1
            else -> 0
        }
        return (rawSeeLoss - capturedVal).coerceAtLeast(0)
    }

    private fun pieceValPawns(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT, PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 100
    }

    private fun expectedScoreToMoverCp(expected: Float): Int {
        val p = expected.coerceIn(0.015f, 0.985f).toDouble()
        return (-ln((1.0 - p) / p) / 0.00368208).roundToInt().coerceIn(-1000, 1000)
    }

    private fun isImmediateCheckmate(board: ChessBoard, move: Move): Boolean = runCatching {
        val after = board.applyMove(move)
        after.isInCheck(after.sideToMove) && MoveGenerator.generateLegalMoves(after).isEmpty()
    }.getOrDefault(false)

    private fun isMeaningfulOpponentReply(root: ChessBoard, ourMove: Move, reply: Move): Boolean = runCatching {
        val afterOur = root.applyMove(ourMove)
        val legal = MoveGenerator.generateLegalMoves(afterOur).any {
            it.from == reply.from && it.to == reply.to && it.promotion == reply.promotion
        }
        if (!legal) return@runCatching false
        val afterReply = afterOur.applyMove(reply)
        val captured = afterOur.pieceAt(reply.to) != null ||
            (afterOur.pieceAt(reply.from)?.type == PieceType.PAWN && reply.to == afterOur.enPassantSquare)
        captured || afterReply.isInCheck(afterReply.sideToMove)
    }.getOrDefault(false)

    private fun mergeDualEloTop3(
        elo1Moves: List<EngineMoveRecommendation>,
        elo2Moves: List<EngineMoveRecommendation>,
        elo1: Int,
        elo2: Int
    ): Pair<List<EngineMoveRecommendation>, Boolean> {
        if (elo1Moves.isEmpty() && elo2Moves.isEmpty()) return emptyList<EngineMoveRecommendation>() to false
        val sameElo = elo1 == elo2 || elo2Moves.isEmpty()
        val out = ArrayList<EngineMoveRecommendation>(3)
        val used = HashSet<Move>(4)

        val e1First = elo1Moves.firstOrNull()
        val e2First = elo2Moves.firstOrNull()
        val dualAgreed = !sameElo && e1First != null && e2First != null && e1First.move == e2First.move

        if (e1First != null) {
            val pct = ((e1First.probability ?: 0f) * 100f).toInt().coerceIn(1, 99)
            out.add(e1First.copy(source = EngineSource.MAIA_ELO_1, tagText = "$pct%", elo = elo1))
            used.add(e1First.move)
        }

        if (!sameElo) {
            val e2Pick = elo2Moves.firstOrNull { it.move !in used }
            if (e2Pick != null) {
                val pct = ((e2Pick.probability ?: 0f) * 100f).toInt().coerceIn(1, 99)
                out.add(e2Pick.copy(source = EngineSource.MAIA_ELO_2, tagText = "$pct%", elo = elo2))
                used.add(e2Pick.move)
            }
        }

        val pool = ArrayList<Pair<EngineMoveRecommendation, Int>>(8)
        elo1Moves.forEach { if (it.move !in used) pool.add(it to elo1) }
        if (!sameElo) elo2Moves.forEach { if (it.move !in used) pool.add(it to elo2) }
        pool.sortByDescending { it.first.probability ?: 0f }

        for ((rec, srcElo) in pool) {
            if (out.size >= 3) break
            if (rec.move in used) continue
            val pct = ((rec.probability ?: 0f) * 100f).toInt().coerceIn(1, 99)
            val src = if (srcElo == elo2 && !sameElo) EngineSource.MAIA_ELO_2 else EngineSource.MAIA_ELO_1
            out.add(rec.copy(source = src, tagText = "$pct%", elo = srcElo))
            used.add(rec.move)
        }
        return out to dualAgreed
    }

    /** Builds Maia-only Smart premove options without overwriting the visible analysis stream. */
    internal suspend fun prepareSmartPremoveOptions(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences,
        opponentRating: Int?,
        ourSideIsWhite: Boolean,
        maxPredictions: Int,
        minConfidencePct: Int
    ): List<SmartPremoveOption> = withContext(Dispatchers.Default) {
        val ourColor = if (ourSideIsWhite) Color.WHITE else Color.BLACK
        if (!maiaEngine.isLoaded || board.sideToMove == ourColor) return@withContext emptyList()

        val ourElo = prefs.maiaElo1.coerceIn(600, 2600)
        val opponentElo = (opponentRating ?: prefs.maiaElo2).coerceIn(600, 2600)
        val limit = maxPredictions.coerceIn(1, 3)
        val predicted = maiaEngine.predictTopMovesForBoard(
            board = board,
            history = history,
            sideElo = opponentElo,
            opponentElo = ourElo,
            limit = limit
        )
        if (predicted.isEmpty()) return@withContext emptyList()

        val threshold = minConfidencePct.coerceIn(5, 50) / 100f
        val aboveThreshold = predicted.filter { (it.probability ?: 0f) >= threshold }
        val selectedTriggers = (if (aboveThreshold.isNotEmpty()) aboveThreshold else predicted.take(1)).take(limit)

        val premovePrefs = prefs.copy(
            botActiveForEngine = true,
            bulletBotFastPath = false,
            maiaValueScoring = true
        )
        selectedTriggers.mapNotNull { oppRec ->
            val afterOpp = runCatching { board.applyMove(oppRec.move) }.getOrNull() ?: return@mapNotNull null
            val childHistory = (history + afterOpp).takeLast(16)
            val childAnalysis = computeMaiaAnalysis(
                board = afterOpp,
                history = childHistory,
                prefs = premovePrefs,
                opponentRating = opponentRating,
                isTimeScramble = false,
                includeContinuation = false
            )
            val response = BotMoveSelector.selectMove(
                board = afterOpp,
                analysis = childAnalysis,
                style = prefs.botEngineStyle,
                blunderGuard = prefs.botBlunderGuard,
                humanVariation = prefs.botHumanVariation,
                random = Random(oppRec.move.toUci().hashCode() * 31 + prefs.maiaElo1),
                humanEnhance = prefs.botHumanEnhance
            ) ?: return@mapNotNull null
            val afterResponse = runCatching { afterOpp.applyMove(response) }.getOrNull() ?: return@mapNotNull null
            SmartPremoveOption(
                opponentUci = oppRec.move.toUci(),
                responseUci = response.toUci(),
                resultingFen = afterOpp.toFen(),
                expectedAfterResponseFen = afterResponse.toFen(),
                opponentProbability = (oppRec.probability ?: 0f).coerceIn(0f, 1f)
            )
        }
    }

    /** Top Maia candidates for OUR next turn, used as Manual premove suggestions during opponent's turn. */
    internal suspend fun suggestOurPremoveMoves(
        board: ChessBoard,
        history: List<ChessBoard>,
        ourSideIsWhite: Boolean,
        prefs: OverlayPreferences,
        opponentRating: Int?,
        limit: Int = 3
    ): List<EngineMoveRecommendation> = withContext(Dispatchers.Default) {
        if (!maiaEngine.isLoaded) return@withContext emptyList()
        val ourColor = if (ourSideIsWhite) Color.WHITE else Color.BLACK
        val ourTurnBoard = if (board.sideToMove == ourColor) board else board.withSideToMove(ourColor)
        val opponentElo = (opponentRating ?: prefs.maiaElo2).coerceIn(600, 2600)
        val dual = maiaEngine.analyzeDualEloWithTopMoves(
            board = ourTurnBoard,
            history = history,
            elo1 = prefs.maiaElo1,
            elo2 = prefs.maiaElo2,
            oppoElo = opponentElo
        )
        val (merged, _) = mergeDualEloTop3(
            elo1Moves = dual.maia1Top3,
            elo2Moves = dual.maia2Top3,
            elo1 = prefs.maiaElo1,
            elo2 = prefs.maiaElo2
        )
        merged.take(limit.coerceIn(1, 5))
    }

    /**
     * Predictive Maia-only ponder: after our top candidate and Maia's predicted opponent reply,
     * precompute our next-turn position in the background.
     */
    private fun schedulePonderPreAnalysis(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences,
        currentResult: AnalysisResult,
        opponentRating: Int?,
        isTimeScramble: Boolean
    ) {
        if (prefs.bulletBotFastPath || prefs.bulletTurboMode || isTimeScramble) return
        if (!maiaEngine.isLoaded) return

        val upcoming = currentResult.maiaTopMoves.take(2).mapNotNull { rec ->
            val reply = currentResult.maiaOpponentReplies[rec.move] ?: return@mapNotNull null
            runCatching {
                val afterUs = board.applyMove(rec.move)
                val afterOpp = afterUs.applyMove(reply)
                Triple(afterOpp, listOf(afterUs, afterOpp), rec)
            }.getOrNull()
        }
        if (upcoming.isEmpty()) return

        ponderJob?.cancel()
        ponderJob = scope.launch(Dispatchers.Default) {
            for ((nextBoard, pathHistory, _) in upcoming) {
                if (!isActive) return@launch
                val key = buildCacheKey(nextBoard.toFen(), prefs)
                if (ponderCache.get(key) != null) continue
                val mergedHistory = (history + pathHistory).takeLast(16)
                val precomputed = runCatching {
                    computeMaiaAnalysis(nextBoard, mergedHistory, prefs, opponentRating, isTimeScramble = false)
                }.getOrNull() ?: continue
                if (!isActive) return@launch
                ponderCache.put(key, precomputed)
            }
        }
    }

    fun clearAnalysis() {
        activeJob?.cancel()
        ponderJob?.cancel()
        _analysisResult.value = AnalysisResult()
    }

    override fun close() {
        clearAnalysis()
        maiaEngine.close()
    }
}
