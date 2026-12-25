package com.maiavision.engine

import android.content.Context
import android.util.LruCache
import com.maiavision.assets.MaiaModelSlot
import com.maiavision.assets.ModelManager
import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.TacticalScanner
import com.maiavision.data.EngineMode
import com.maiavision.data.OverlayPreferences
import com.maiavision.data.SpeedPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs

/**
 * Maia Vision v19.2 — High-Class Hybrid Analysis Coordinator (Bullet / Blitz / Rapid):
 * 1) Local-First Native Stockfish MultiPV-3 across ALL time controls (zero 3-5s cloud stalls).
 * 2) Non-blocking parallel Lichess Cloud Eval race (500ms budget) in Blitz/Rapid for depth 35+ hits.
 * 3) Smart Hybrid Blunder-Shield: preserves Maia-3's natural human moves in quiet positions,
 *    while automatically shielding against forced mates, hanging pieces, and >135 cp tactical blunders.
 * 4) Safe Predictive Ponder Cache: partial Maia-only cache hits never suppress Stockfish analysis.
 */
class EngineCoordinator(
    context: Context,
    private val modelManager: ModelManager,
    private val scope: CoroutineScope
) : AutoCloseable {

    private val maiaEngine = Maia3Engine()
    private val localStockfish = StockfishEngine()
    private val cloudStockfish = CloudStockfishEngine(context.applicationContext)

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

    val isMaiaLoaded: Boolean get() = maiaEngine.isLoaded
    val isLocalStockfishRunning: Boolean get() = localStockfish.isRunning

    fun getMaiaDiagnostics(): MaiaDiagnosticsSnapshot = maiaEngine.getDiagnostics()

    suspend fun runMaiaSelfTest(elo: Int = 1500): MaiaDiagnosticsSnapshot = maiaEngine.runSelfTest(elo)

    suspend fun unloadMaiaModel() = swapMutex.withLock {
        activeJob?.cancel()
        ponderJob?.cancel()
        ponderCache.evictAll()
        maiaEngine.unloadModel()
        activeModelSlot = null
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

    private var activeJob: Job? = null
    private var ponderJob: Job? = null

    suspend fun initializeEngines(preferredSlot: MaiaModelSlot = MaiaModelSlot.BALANCED): Pair<Boolean, Boolean> {
        modelManager.refreshStatus()
        val (_, maiaOk) = switchMaiaSlot(preferredSlot, forceReload = false)
        val sfOk = modelManager.getStockfishBinaryFile()?.let { localStockfish.start(it) } ?: false
        return maiaOk to sfOk
    }

    private fun buildCacheKey(fen: String, prefs: OverlayPreferences): String {
        val boardPart = fen.split(' ').take(4).joinToString(" ")
        return "$boardPart|${activeModelSlot?.slotKey}|${prefs.maiaElo1}|${prefs.maiaElo2}|" +
            "${prefs.stockfishDepth}|${prefs.stockfishMoveTimeMs}|${prefs.bulletBotFastPath}|${prefs.speedPreset.name}|${prefs.engineMode.name}|" +
            "${prefs.showStockfish}|${prefs.blunderShieldEnabled}|${prefs.maiaHumanLookahead}|${prefs.maiaProOpponentLock}|${prefs.maiaLookaheadCandidates}|${prefs.maiaLookaheadPolicyPct}|${prefs.stockfishFullStrength}|${prefs.stockfishCustomElo}"
    }

    private fun isBulletFastPath(prefs: OverlayPreferences): Boolean {
        return prefs.bulletTurboMode || prefs.bulletBotFastPath || prefs.speedPreset == SpeedPreset.BULLET ||
            (prefs.stockfishMoveTimeMs <= 160 && prefs.stockfishDepth <= 14)
    }

    private data class SfBundle(
        val primary: EngineMoveRecommendation? = null,
        val threat: Move? = null,
        val usedCloud: Boolean = false,
        val alts: List<EngineMoveRecommendation> = emptyList(),
        val pvLine: List<String> = emptyList()
    )

    fun analyzePosition(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences,
        opponentRating: Int? = null,
        isTimeScramble: Boolean = false
    ) {
        val fen = board.toFen()
        val key = buildCacheKey(fen, prefs)
        val needStockfish = prefs.showStockfish || prefs.showEvalBar || prefs.showThreatArrow

        activeJob?.cancel()
        ponderJob?.cancel()
        localStockfish.cancelActiveSearch()

        // 0) Safe Predictive Ponder Cache Hit:
        // Only short-circuit completely if Stockfish is already populated (or not needed).
        val cached = ponderCache.get(key)
        if (cached != null && (!needStockfish || cached.stockfish != null)) {
            _analysisResult.value = cached.copy(
                fen = fen,
                isAnalyzing = false,
                timestampMs = System.currentTimeMillis()
            )
            schedulePonderPreAnalysis(board, history, prefs, cached, opponentRating)
            return
        }

        val bulletFast = isBulletFastPath(prefs)
        val bulletBotFast = prefs.bulletBotFastPath || (prefs.botActiveForEngine && isTimeScramble)
        val legalSet = MoveGenerator.generateLegalMoves(board).toSet()

        // If we have a partial Maia-only ponder hit, show it immediately (~1ms) while Stockfish runs!
        if (cached != null && cached.maiaTopMoves.isNotEmpty()) {
            _analysisResult.value = cached.copy(
                fen = fen,
                isAnalyzing = needStockfish,
                maiaContinuationLine = if (bulletBotFast) null else cached.maiaContinuationLine,
                stageOneReady = true,
                timestampMs = System.currentTimeMillis()
            )
        } else {
            _analysisResult.value = AnalysisResult(
                fen = fen,
                isAnalyzing = true,
                usedCloud = !bulletFast && prefs.engineMode != EngineMode.OFFLINE_ONLY && !localStockfish.isRunning,
                timestampMs = System.currentTimeMillis()
            )
        }

        activeJob = scope.launch(Dispatchers.Default) {
            val maiaActive = (prefs.showMaia1 || prefs.showMaia2) && maiaEngine.isLoaded
            // v20.4 Pro Opponent Lock: always feed self ELO as opponent ELO so Maia never plays sloppy vs weaker opponents!
            val effectiveOppoElo = if (prefs.maiaProOpponentLock) prefs.maiaElo1 else opponentRating

            // Stage 1 (Maia-First CPU Priority v20.2):
            // Give Maia-3 100% CPU cores FIRST (zero Stockfish contention!) so arrows + Value Head WDL/Eval emit in ~15-40ms!
            val hasCachedMaia = cached != null && cached.maiaTopMoves.isNotEmpty()
            val maiaRes = if (hasCachedMaia) {
                MaiaDualResult(
                    maia1 = cached!!.maia1,
                    maia2 = cached.maia2,
                    maia1Top3 = cached.maiaTopMoves,
                    maiaWdl = cached.maiaWdl,
                    maiaEvalWhiteCp = cached.maiaEvalWhiteCp
                )
            } else if (maiaActive) {
                maiaEngine.analyzeDualEloWithTopMoves(
                    board = board,
                    history = history,
                    elo1 = prefs.maiaElo1,
                    elo2 = prefs.maiaElo2,
                    oppoElo = effectiveOppoElo
                )
            } else {
                MaiaDualResult()
            }
            if (!isActive) return@launch

            val (mergedTop, dualAgreed) = if (hasCachedMaia) {
                cached!!.maiaTopMoves to cached.dualEloAgreedOnTop
            } else {
                mergeDualEloTop3(
                    elo1Moves = maiaRes.maia1Top3,
                    elo2Moves = maiaRes.maia2Top3,
                    elo1 = prefs.maiaElo1,
                    elo2 = prefs.maiaElo2
                )
            }
            var refinedTop = mergedTop
            var refinedMaia1 = refinedTop.firstOrNull() ?: maiaRes.maia1
            val maiaWdl = maiaRes.maiaWdl
            val maiaEvalCp = maiaRes.maiaEvalWhiteCp

            // v22.4 Human Enhance: Maia's own Value head scores top candidates (never Stockfish's robotic pick).
            val maiaValueWinMap = if (maiaActive && prefs.botHumanEnhance && !isTimeScramble && !hasCachedMaia) {
                maiaEngine.scoreCandidateWinProbs(
                    board = board,
                    history = history,
                    candidates = refinedTop,
                    selfElo = prefs.maiaElo1,
                    oppoElo = effectiveOppoElo,
                    maxCandidates = 4
                )
            } else {
                emptyMap()
            }

            if (!hasCachedMaia) {
                _analysisResult.value = _analysisResult.value.copy(
                    fen = fen,
                    maia1 = refinedMaia1,
                    maia2 = maiaRes.maia2,
                    maiaTopMoves = refinedTop,
                    dualEloAgreedOnTop = dualAgreed,
                    maiaWdl = maiaWdl,
                    maiaEvalWhiteCp = maiaEvalCp,
                    maiaMoveWinProbs = maiaValueWinMap,
                    maiaContinuationLine = null,
                    stageOneReady = maiaActive,
                    isAnalyzing = needStockfish || (prefs.maiaHumanLookahead && !bulletBotFast && !isTimeScramble),
                    timestampMs = System.currentTimeMillis()
                )
            }

            // Now that Maia Stage 1 is already on-screen, launch lightweight optional 4th-line Stockfish in background!
            val sfDeferred = async(Dispatchers.IO) {
                runStockfishForPosition(
                    board = board,
                    fen = fen,
                    prefs = prefs,
                    bulletFast = bulletFast,
                    allowCloudRace = !bulletFast,
                    legalSet = legalSet,
                    multiPvOverride = if (maiaActive) 2 else 3,
                    bulletCap = bulletBotFast || bulletFast || isTimeScramble
                )
            }

            // Stage 1.5 (Maia-3 v20.4): User-Tuned 2-Ply Human Lookahead (2-5 candidates + manual Policy/Value balance)
            val lookaheadPool = if (maiaActive && prefs.maiaHumanLookahead) {
                val rawPool = (maiaRes.maia1Top3 + maiaRes.maia2Top3).distinctBy { it.move }
                if (rawPool.size >= refinedTop.size) rawPool else refinedTop
            } else {
                refinedTop
            }
            // v21.1 Bullet Time-Scramble (<20s): skip 2-ply lookahead for instant 0-ply Maia speed
            if (!isTimeScramble && !bulletBotFast && prefs.maiaHumanLookahead && maiaEngine.isLoaded && lookaheadPool.size >= 2) {
                val lookaheadRes = maiaEngine.refineWithHumanLookahead(
                    board = board,
                    history = history,
                    candidates = lookaheadPool,
                    selfElo = prefs.maiaElo1,
                    oppoElo = effectiveOppoElo,
                    maxCandidates = prefs.maiaLookaheadCandidates.coerceIn(2, 5),
                    policyWeightPct = prefs.maiaLookaheadPolicyPct.coerceIn(55, 85)
                )
                if (isActive && lookaheadRes.isNotEmpty()) {
                    val metaByMove = (refinedTop + lookaheadPool).associateBy { it.move }
                    refinedTop = lookaheadRes.take(3).map { rec ->
                        val orig = metaByMove[rec.move]
                        if (orig != null) rec.copy(tagText = orig.tagText, elo = orig.elo, source = orig.source) else rec
                    }
                    refinedMaia1 = refinedTop.first()
                }
            }

            // v22.4: Continuation line moved AFTER Stockfish emission so bot moves are never delayed by 2 extra ONNX passes.
            if (isActive && maiaActive) {
                val stage1Base = _analysisResult.value.copy(
                    fen = fen,
                    maia1 = refinedMaia1,
                    maiaTopMoves = refinedTop,
                    dualEloAgreedOnTop = dualAgreed,
                    maiaWdl = maiaWdl,
                    maiaEvalWhiteCp = maiaEvalCp,
                    maiaMoveWinProbs = maiaValueWinMap,
                    maiaContinuationLine = null,
                    stageOneReady = true,
                    isAnalyzing = needStockfish,
                    timestampMs = System.currentTimeMillis()
                )
                // v20.5: Instant Pure-Kotlin Blunder Check before Stockfish (skipped in Bullet bot fast-path to save CPU;
                // BotMoveSelector applies its own SEE/Mate-in-1 safety guard immediately at move selection time).
                _analysisResult.value = if (prefs.blunderShieldEnabled && !bulletBotFast) {
                    applyHybridBlunderShield(board, stage1Base)
                } else {
                    stage1Base
                }
            }

            // Stage 2: Emit optional 4th-line Stockfish + Soft Maia-First Blunder-Shield
            val sfBundle = sfDeferred.await()
            if (!isActive) return@launch

            val rawRes = AnalysisResult(
                fen = fen,
                maia1 = refinedMaia1,
                maia2 = maiaRes.maia2,
                maiaTopMoves = refinedTop,
                dualEloAgreedOnTop = dualAgreed,
                maiaWdl = maiaWdl,
                maiaEvalWhiteCp = maiaEvalCp,
                maiaContinuationLine = null,
                maiaMoveWinProbs = maiaValueWinMap,
                stockfish = sfBundle.primary,
                altStockfishMoves = sfBundle.alts,
                threatMove = sfBundle.threat,
                pvLine = sfBundle.pvLine,
                usedCloud = sfBundle.usedCloud,
                isAnalyzing = false,
                timestampMs = System.currentTimeMillis()
            )
            val finalRes = if (prefs.blunderShieldEnabled) {
                applyHybridBlunderShield(board, rawRes)
            } else {
                rawRes
            }
            // Emit final Stockfish + shield result immediately (unblocks bot for Stockfish style & UI arrows).
            _analysisResult.value = finalRes.copy(stageOneReady = true)

            // Deferred Maia Continuation Line (non-blocking for bot moves; computed once from safest Maia root).
            if (isActive && maiaActive && !bulletBotFast && !isTimeScramble) {
                val safeRoot = finalRes.maiaTopMoves.firstOrNull { it.move !in finalRes.blunderMoves }?.move
                    ?: finalRes.maia1?.move
                    ?: refinedMaia1?.move
                if (safeRoot != null) {
                    val safeLine = maiaEngine.predictMaiaContinuationLine(
                        board = board,
                        history = history,
                        topMove = safeRoot,
                        selfElo = prefs.maiaElo1,
                        oppoElo = effectiveOppoElo
                    )
                    if (isActive && !safeLine.isNullOrBlank() && _analysisResult.value.fen == fen) {
                        _analysisResult.value = _analysisResult.value.copy(maiaContinuationLine = safeLine)
                    }
                }
            }
            ponderCache.put(key, _analysisResult.value)

            // Stage 3: Maia-Only Merged Dual-ELO Ponder Cache (zero background Stockfish CPU/battery burn!)
            schedulePonderPreAnalysis(board, history, prefs, finalRes, opponentRating)
        }
    }

    /**
     * Smart Hybrid Blunder-Shield (Bullet / Blitz / Rapid):
     * Keeps Maia-3's natural human moves whenever they are tactically sound,
     * and automatically promotes Stockfish's safe/winning move to #1 when Maia-3
     * misses a forced mate, hangs material, or blunders in a sharp forcing position.
     */
    private fun applyHybridBlunderShield(board: ChessBoard, res: AnalysisResult): AnalysisResult {
        if (res.maiaTopMoves.isEmpty()) return res
        val sfBest = res.stockfish

        val moverSign = if (board.sideToMove == Color.WHITE) 1 else -1
        val sfBestMate = sfBest?.mateIn?.times(moverSign)
        val sfBestCp = sfBest?.centipawns?.times(moverSign)
        val sf2Cp = res.altStockfishMoves.getOrNull(0)?.centipawns?.times(moverSign)
        val sf3Cp = res.altStockfishMoves.getOrNull(1)?.centipawns?.times(moverSign)

        val totalPieces = (0..63).count { board.pieceAtIndex(it) != null }
        val isEndgame = totalPieces <= 10

        val blunderMap = LinkedHashMap<Move, String>(3)
        var primaryUnsafe: Move? = null
        var primaryReason: String? = null

        res.maiaTopMoves.forEachIndexed { idx, rec ->
            if (sfBest != null && rec.move == sfBest.move) return@forEachIndexed
            val reason = evaluateMoveBlunderReason(
                board = board,
                move = rec.move,
                moverSign = moverSign,
                sfBestMate = sfBestMate,
                sfBestCp = sfBestCp,
                sf2Cp = sf2Cp,
                sf3Cp = sf3Cp,
                altStockfishMoves = res.altStockfishMoves,
                isEndgame = isEndgame
            )
            if (reason != null) {
                blunderMap[rec.move] = reason
                if (idx == 0) {
                    primaryUnsafe = rec.move
                    primaryReason = reason
                }
            }
        }

        if (blunderMap.isEmpty()) return res

        // v21.1: Promote safe Maia moves ahead of flagged blunders so #1 Safe is always slot 1
        var reorderedMaia = res.maiaTopMoves.sortedBy { if (blunderMap.containsKey(it.move)) 1 else 0 }

        // v21.1 "Always 1 Safe Move" Guarantee: never leave the player with 3 red "Don't Play" moves and zero safe option!
        val hasSafeMaia = reorderedMaia.any { !blunderMap.containsKey(it.move) }
        if (!hasSafeMaia) {
            if (sfBest != null) {
                val safeFallback = sfBest.copy(
                    tagText = if (isEndgame) "Endgame Safe" else "Safe ${sfBest.tagText}"
                )
                reorderedMaia = (listOf(safeFallback) + reorderedMaia.filter { it.move != sfBest.move }).take(3)
            } else {
                // Stage 1 before Stockfish arrives: unflag the top Maia move if it doesn't allow Mate-in-1
                val fallbackMove = reorderedMaia.firstOrNull { blunderMap[it.move] != "Mate in 1!" } ?: reorderedMaia.first()
                blunderMap.remove(fallbackMove.move)
                if (primaryUnsafe == fallbackMove.move) {
                    primaryUnsafe = null
                    primaryReason = null
                }
            }
        }

        return res.copy(
            maiaTopMoves = reorderedMaia,
            maia1 = reorderedMaia.firstOrNull() ?: res.maia1,
            blunderShieldTriggered = primaryUnsafe != null,
            shieldedMaiaMove = primaryUnsafe,
            shieldReason = primaryReason,
            blunderMoves = blunderMap
        )
    }

    /**
     * v21.1 Net-SEE Helper: subtracts the value of the piece we just captured (including en passant)
     * and never flags checking moves via raw 1-ply SEE alone (since checks/mates are forcing tactics).
     */
    private fun computeNetHangingLoss(board: ChessBoard, afterMove: ChessBoard, move: Move): Int {
        // Checking moves (e.g. Nxd1+, Nxe2+, Ne4+) are forcing tactics — let Stockfish verify them, not raw SEE
        if (afterMove.isInCheck(afterMove.sideToMove)) return 0
        val rawSeeLoss = TacticalScanner.computeStaticExchangeGain(afterMove, move.to, afterMove.sideToMove)
        if (rawSeeLoss <= 0) return 0
        val capturedPiece = board.pieceAt(move.to)
        val capturedVal = when {
            capturedPiece != null -> pieceValQuick(capturedPiece.type)
            board.pieceAt(move.from)?.type == com.maiavision.chess.PieceType.PAWN && move.to == board.enPassantSquare -> 1
            else -> 0
        }
        return (rawSeeLoss - capturedVal).coerceAtLeast(0)
    }

    private fun pieceValQuick(type: com.maiavision.chess.PieceType): Int = when (type) {
        com.maiavision.chess.PieceType.PAWN -> 1
        com.maiavision.chess.PieceType.KNIGHT, com.maiavision.chess.PieceType.BISHOP -> 3
        com.maiavision.chess.PieceType.ROOK -> 5
        com.maiavision.chess.PieceType.QUEEN -> 9
        com.maiavision.chess.PieceType.KING -> 100
    }

    private fun evaluateMoveBlunderReason(
        board: ChessBoard,
        move: Move,
        moverSign: Int,
        sfBestMate: Int?,
        sfBestCp: Int?,
        sf2Cp: Int?,
        sf3Cp: Int?,
        altStockfishMoves: List<EngineMoveRecommendation>,
        isEndgame: Boolean = false
    ): String? {
        // v21.1 Endgame Precision Guard: tighter cp drop thresholds when <= 10 pieces remain
        val altDropThreshold = if (isEndgame) 85 else 135
        val cliff2Threshold = if (isEndgame) 120 else 180
        val cliff3Threshold = if (isEndgame) 170 else 240

        // 1) Check if this move is in Stockfish MultiPV #2 / #3
        val matchingAlt = altStockfishMoves.firstOrNull { it.move == move }
        if (matchingAlt != null) {
            val altMate = matchingAlt.mateIn?.times(moverSign)
            if (sfBestMate != null && sfBestMate > 0 && (altMate == null || altMate <= 0)) {
                return "Misses M$sfBestMate"
            }
            val altCp = matchingAlt.centipawns?.times(moverSign)
            if (sfBestCp != null && altCp != null) {
                val drop = sfBestCp - altCp
                if (drop >= altDropThreshold) return "-${String.format("%.1f", drop / 100.0)}"
            }
            return null
        }

        // 2) Move is NOT in Stockfish Top-3 at all
        if (sfBestMate != null && sfBestMate > 0) {
            return "Misses M$sfBestMate"
        }

        // Fast 1-ply sanity check: Net-SEE hanging piece (>= 3 net loss) or immediate Mate-in-1
        val afterMove = try {
            board.applyMove(move)
        } catch (_: Exception) {
            return null
        }
        val netSeeLoss = computeNetHangingLoss(board, afterMove, move)
        if (netSeeLoss >= 3) {
            return "Hangs -$netSeeLoss"
        }
        val oppMoves = MoveGenerator.generateLegalMoves(afterMove)
        val allowsMateIn1 = oppMoves.any { oppMove ->
            val afterOpp = afterMove.applyMove(oppMove)
            afterOpp.isInCheck(board.sideToMove) && MoveGenerator.generateLegalMoves(afterOpp).isEmpty()
        }
        if (allowsMateIn1) {
            return "Mate in 1!"
        }

        // Only-move / sharp tactical cliff where SF #1 crushes everything outside Top-3
        if (sfBestCp != null && sf2Cp != null && (sfBestCp - sf2Cp) >= cliff2Threshold) {
            return "-${String.format("%.1f", (sfBestCp - sf2Cp) / 100.0)}+"
        }
        if (sfBestCp != null && sf3Cp != null && (sfBestCp - sf3Cp) >= cliff3Threshold) {
            return "Blunder (-${String.format("%.1f", (sfBestCp - sf3Cp) / 100.0)}+)"
        }
        return null
    }

    /**
     * v20.0 Clean Rating-Separated Top-3 Merger:
     * - ZERO "2300+2550" mashed labels!
     * - Slot 1: Primary ELO (#1) with clean probability tag ("51%") and elo = elo1
     * - Slot 2: Secondary ELO best unique move (distinct from Slot 1) with elo = elo2
     * - Slot 3: Next highest-probability unique move across both ELOs
     * Also returns dualEloAgreedOnTop = true if both ELOs independently chose Slot 1 as #1.
     */
    private fun mergeDualEloTop3(
        elo1Moves: List<EngineMoveRecommendation>,
        elo2Moves: List<EngineMoveRecommendation>,
        elo1: Int,
        elo2: Int
    ): Pair<List<EngineMoveRecommendation>, Boolean> {
        if (elo1Moves.isEmpty() && elo2Moves.isEmpty()) return emptyList<EngineMoveRecommendation>() to false
        val sameElo = (elo1 == elo2) || elo2Moves.isEmpty()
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
        if (!sameElo) {
            elo2Moves.forEach { if (it.move !in used) pool.add(it to elo2) }
        }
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

    private suspend fun runStockfishForPosition(
        board: ChessBoard,
        fen: String,
        prefs: OverlayPreferences,
        bulletFast: Boolean,
        allowCloudRace: Boolean,
        legalSet: Set<Move>,
        multiPvOverride: Int = 3,
        bulletCap: Boolean = false
    ): SfBundle {
        if (!prefs.showStockfish && !prefs.showEvalBar && !prefs.showThreatArrow) {
            return SfBundle()
        }

        val canCloud = !bulletCap && allowCloudRace && prefs.engineMode != EngineMode.OFFLINE_ONLY && cloudStockfish.isNetworkAvailable()

        // Auto-restart a crashed/exited local Stockfish process before using it on the next position.
        if (!localStockfish.isRunning) {
            val binary = modelManager.getStockfishBinaryFile()
            if (binary != null) {
                val restarted = localStockfish.start(binary)
                if (!restarted) android.util.Log.w("EngineCoordinator", "Local Stockfish auto-restart failed; using fallback")
            }
        }

        // Local-First Stockfish (MultiPV=3 across Bullet, Blitz & Rapid!)
        // In Blitz/Rapid, race Lichess Cloud Eval (500ms budget) in parallel so we NEVER stall 3-5s on novel positions.
        if (localStockfish.isRunning) {
            val cloudDeferred = if (canCloud) {
                scope.async(Dispatchers.IO) { cloudStockfish.queryLichessFast(fen, timeoutMs = 500) }
            } else {
                null
            }

            val sfMoveTime = if (bulletCap) {
                prefs.stockfishMoveTimeMs.coerceIn(80, 140)
            } else if (!prefs.useStockfishMoveTime) {
                (prefs.stockfishDepth * 120).coerceIn(300, 3500)
            } else if (bulletFast) {
                prefs.stockfishMoveTimeMs.coerceIn(100, 160)
            } else {
                prefs.stockfishMoveTimeMs.coerceIn(180, 1400)
            }
            val localRes = localStockfish.analyze(
                fen = fen,
                sideToMove = board.sideToMove,
                depth = if (bulletCap) prefs.stockfishDepth.coerceAtMost(14) else prefs.stockfishDepth,
                moveTimeMs = sfMoveTime,
                useMoveTime = bulletCap || prefs.useStockfishMoveTime,
                multiPv = multiPvOverride.coerceIn(1, if (bulletCap) 2 else 3),
                fullStrength = prefs.stockfishFullStrength,
                customElo = prefs.stockfishCustomElo,
                legalMoves = legalSet
            )

            // If Lichess Cloud Eval already finished with a valid MultiPV-3 depth 30+ hit, prefer it!
            val cloudHit = if (cloudDeferred != null && cloudDeferred.isCompleted) {
                runCatching { cloudDeferred.getCompleted() }.getOrNull()
            } else {
                cloudDeferred?.cancel()
                null
            }
            if (cloudHit != null && cloudHit.altRecommendations.isNotEmpty() && cloudHit.recommendation.move in legalSet) {
                return SfBundle(
                    primary = cloudHit.recommendation,
                    threat = cloudHit.threatMove,
                    usedCloud = true,
                    alts = cloudHit.altRecommendations.filter { it.move in legalSet },
                    pvLine = cloudHit.pvLine
                )
            }

            if (localRes != null) {
                return SfBundle(
                    primary = localRes.recommendation,
                    threat = localRes.threatMove,
                    usedCloud = false,
                    alts = localRes.altRecommendations,
                    pvLine = localRes.pvLine
                )
            }
        }

        // Cloud fallback only when local Stockfish binary is not running
        if (canCloud) {
            val cloudRes = cloudStockfish.analyze(fen, prefs.stockfishDepth)
            if (cloudRes != null && cloudRes.recommendation.move in legalSet) {
                return SfBundle(
                    primary = cloudRes.recommendation,
                    threat = cloudRes.threatMove,
                    usedCloud = true,
                    alts = cloudRes.altRecommendations.filter { it.move in legalSet },
                    pvLine = cloudRes.pvLine
                )
            }
        }

        return SfBundle()
    }

    /**
     * Predictive Ponder Cache:
     * Pre-computes Maia Dual-ELO + Local Stockfish MultiPV-3 + Blunder-Shield for the top 3
     * most likely next moves while the opponent is thinking (~1-4ms instant replies).
     */
    private fun schedulePonderPreAnalysis(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences,
        currentResult: AnalysisResult,
        opponentRating: Int? = null
    ) {
        if (prefs.bulletBotFastPath || prefs.bulletTurboMode) return
        if (!maiaEngine.isLoaded || (!prefs.showMaia1 && !prefs.showMaia2)) return

        val candidateMoves = LinkedHashSet<Move>(4)
        currentResult.maiaTopMoves.take(3).forEach { candidateMoves.add(it.move) }
        currentResult.stockfish?.move?.let { candidateMoves.add(it) }
        val toPrecompute = candidateMoves.take(3)
        if (toPrecompute.isEmpty()) return

        ponderJob?.cancel()
        ponderJob = scope.launch(Dispatchers.Default) {
            for (mv in toPrecompute) {
                if (!isActive) return@launch
                val nextBoard = try {
                    board.applyMove(mv)
                } catch (_: Exception) {
                    continue
                }
                val nextFen = nextBoard.toFen()
                val nextKey = buildCacheKey(nextFen, prefs)
                val existing = ponderCache.get(nextKey)
                if (existing != null && existing.maiaTopMoves.isNotEmpty()) continue

                val nextLegal = MoveGenerator.generateLegalMoves(nextBoard)
                if (nextLegal.isEmpty()) continue
                val nextHistory = (history + nextBoard).takeLast(16)
                val maiaRes = maiaEngine.analyzeDualEloWithTopMoves(
                    board = nextBoard,
                    history = nextHistory,
                    elo1 = prefs.maiaElo1,
                    elo2 = prefs.maiaElo2,
                    oppoElo = if (prefs.maiaProOpponentLock) prefs.maiaElo1 else opponentRating
                )
                if (!isActive) return@launch
                val (mergedTop, dualAgreed) = mergeDualEloTop3(
                    elo1Moves = maiaRes.maia1Top3,
                    elo2Moves = maiaRes.maia2Top3,
                    elo1 = prefs.maiaElo1,
                    elo2 = prefs.maiaElo2
                )
                val maiaOnlyRes = AnalysisResult(
                    fen = nextFen,
                    maia1 = mergedTop.firstOrNull() ?: maiaRes.maia1,
                    maia2 = maiaRes.maia2,
                    maiaTopMoves = mergedTop,
                    dualEloAgreedOnTop = dualAgreed,
                    maiaWdl = maiaRes.maiaWdl,
                    maiaEvalWhiteCp = maiaRes.maiaEvalWhiteCp,
                    isAnalyzing = true,
                    timestampMs = System.currentTimeMillis()
                )
                ponderCache.put(nextKey, maiaOnlyRes)
            }
        }
    }

    fun clearAnalysis() {
        activeJob?.cancel()
        ponderJob?.cancel()
        localStockfish.cancelActiveSearch()
        _analysisResult.value = AnalysisResult()
    }

    override fun close() {
        clearAnalysis()
        maiaEngine.close()
        localStockfish.close()
    }
}
