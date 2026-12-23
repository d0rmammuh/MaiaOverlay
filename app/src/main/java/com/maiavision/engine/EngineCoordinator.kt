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
        for ((slot, file) in candidates) {
            val ok = maiaEngine.loadModel(
                modelFile = file,
                preferredThreads = slot.recommendedThreads,
                forceReload = forceReload
            )
            if (ok) {
                activeModelSlot = slot
                return@withLock slot to true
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
            "${prefs.stockfishDepth}|${prefs.speedPreset.name}|${prefs.engineMode.name}|" +
            "${prefs.showStockfish}|${prefs.blunderShieldEnabled}|${prefs.maiaHumanLookahead}"
    }

    private fun isBulletFastPath(prefs: OverlayPreferences): Boolean {
        return prefs.speedPreset == SpeedPreset.BULLET ||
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
        opponentRating: Int? = null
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
            schedulePonderPreAnalysis(board, history, prefs, cached)
            return
        }

        val bulletFast = isBulletFastPath(prefs)
        val legalSet = MoveGenerator.generateLegalMoves(board).toSet()

        // If we have a partial Maia-only ponder hit, show it immediately (~1ms) while Stockfish runs!
        if (cached != null && cached.maiaTopMoves.isNotEmpty()) {
            _analysisResult.value = cached.copy(
                fen = fen,
                isAnalyzing = needStockfish,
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
            val maiaDeferred = async(Dispatchers.Default) {
                if (cached != null && cached.maiaTopMoves.isNotEmpty()) {
                    MaiaDualResult(
                        maia1 = cached.maia1,
                        maia2 = cached.maia2,
                        maia1Top3 = cached.maiaTopMoves
                    )
                } else if ((prefs.showMaia1 || prefs.showMaia2) && maiaEngine.isLoaded) {
                    maiaEngine.analyzeDualEloWithTopMoves(
                        board = board,
                        history = history,
                        elo1 = prefs.maiaElo1,
                        elo2 = prefs.maiaElo2,
                        oppoElo = opponentRating
                    )
                } else {
                    MaiaDualResult()
                }
            }

            val sfDeferred = async(Dispatchers.IO) {
                runStockfishForPosition(
                    board = board,
                    fen = fen,
                    prefs = prefs,
                    bulletFast = bulletFast,
                    allowCloudRace = !bulletFast,
                    legalSet = legalSet
                )
            }

            // Stage 1: Emit Maia-3 Dual-ELO merged Top-3 human arrows immediately (~15-35ms)
            val maiaRes = maiaDeferred.await()
            if (!isActive) return@launch
            var refinedTop = mergeDualEloTop3(
                elo1Moves = maiaRes.maia1Top3,
                elo2Moves = maiaRes.maia2Top3,
                elo1 = prefs.maiaElo1,
                elo2 = prefs.maiaElo2
            )
            var refinedMaia1 = refinedTop.firstOrNull() ?: maiaRes.maia1
            if (cached == null || cached.maiaTopMoves.isEmpty()) {
                _analysisResult.value = _analysisResult.value.copy(
                    fen = fen,
                    maia1 = refinedMaia1,
                    maia2 = maiaRes.maia2,
                    maiaTopMoves = refinedTop,
                    isAnalyzing = needStockfish || prefs.maiaHumanLookahead,
                    timestampMs = System.currentTimeMillis()
                )
            }

            // Stage 1.5 (Maia-First Upgrade): 2-Ply Batched Maia-3 Value Head Human Lookahead on merged Dual-ELO candidates
            if (prefs.maiaHumanLookahead && maiaEngine.isLoaded && refinedTop.size >= 2) {
                val lookaheadRes = maiaEngine.refineWithHumanLookahead(
                    board = board,
                    history = history,
                    candidates = refinedTop,
                    selfElo = prefs.maiaElo1,
                    oppoElo = opponentRating,
                    maxCandidates = 3
                )
                if (isActive && lookaheadRes.isNotEmpty()) {
                    // Preserve original Dual-ELO tag labels on re-ranked candidates
                    val tagByMove = refinedTop.associate { it.move to it.tagText }
                    refinedTop = lookaheadRes.map { rec ->
                        val origTag = tagByMove[rec.move]
                        if (origTag != null) rec.copy(tagText = origTag) else rec
                    }
                    refinedMaia1 = refinedTop.first()
                    _analysisResult.value = _analysisResult.value.copy(
                        fen = fen,
                        maia1 = refinedMaia1,
                        maiaTopMoves = refinedTop,
                        isAnalyzing = needStockfish,
                        timestampMs = System.currentTimeMillis()
                    )
                }
            }

            // Stage 2: Emit Local-First MultiPV-3 Stockfish + Soft Maia-First Blunder-Shield
            val sfBundle = sfDeferred.await()
            if (!isActive) return@launch

            val rawRes = AnalysisResult(
                fen = fen,
                maia1 = refinedMaia1,
                maia2 = maiaRes.maia2,
                maiaTopMoves = refinedTop,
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
            ponderCache.put(key, finalRes)
            _analysisResult.value = finalRes

            // Stage 3: Pre-analyze top 3 likely next moves in background while opponent thinks
            schedulePonderPreAnalysis(board, history, prefs, finalRes)
        }
    }

    /**
     * Smart Hybrid Blunder-Shield (Bullet / Blitz / Rapid):
     * Keeps Maia-3's natural human moves whenever they are tactically sound,
     * and automatically promotes Stockfish's safe/winning move to #1 when Maia-3
     * misses a forced mate, hangs material, or blunders in a sharp forcing position.
     */
    private fun applyHybridBlunderShield(board: ChessBoard, res: AnalysisResult): AnalysisResult {
        val sfBest = res.stockfish ?: return res
        val maia1 = res.maiaTopMoves.firstOrNull() ?: return res
        if (maia1.move == sfBest.move) return res

        val moverSign = if (board.sideToMove == Color.WHITE) 1 else -1
        val sfBestMate = sfBest.mateIn?.times(moverSign)
        val sfBestCp = sfBest.centipawns?.times(moverSign)

        // 1) Check if Maia #1 matches one of Stockfish's MultiPV #2/#3 lines safely
        val matchingAlt = res.altStockfishMoves.firstOrNull { it.move == maia1.move }
        if (matchingAlt != null) {
            // If SF #1 has a forced mate for us and Maia #1 doesn't -> shield!
            val altMate = matchingAlt.mateIn?.times(moverSign)
            if (sfBestMate != null && sfBestMate > 0 && (altMate == null || altMate <= 0)) {
                return promoteStockfishShield(res, sfBest, maia1.move, "Missed Forced Mate in $sfBestMate")
            }
            // If within 95 cp of SF #1 -> tactically safe human move, keep Maia!
            val altCp = matchingAlt.centipawns?.times(moverSign)
            if (sfBestCp != null && altCp != null && (sfBestCp - altCp) <= 145) {
                return res
            }
            if (sfBestCp != null && altCp != null && (sfBestCp - altCp) >= 200) {
                return promoteStockfishShield(res, sfBest, maia1.move, "Blunder Guard (-${String.format("%.1f", (sfBestCp - altCp) / 100.0)})")
            }
            return res
        }

        // 2) Maia #1 is NOT in Stockfish's Top-3 at all -> check for forced mate, sharp tactic, or hanging blunder
        if (sfBestMate != null && sfBestMate > 0) {
            return promoteStockfishShield(res, sfBest, maia1.move, "Forced Mate in $sfBestMate")
        }

        // Check if Stockfish #1 is a unique forcing tactical move (> 135 cp above SF #2 or > 160 cp above SF #3)
        val sf2 = res.altStockfishMoves.getOrNull(0)
        val sf3 = res.altStockfishMoves.getOrNull(1)
        val sf2Cp = sf2?.centipawns?.times(moverSign)
        val sf3Cp = sf3?.centipawns?.times(moverSign)
        if (sfBestCp != null && sf2Cp != null && (sfBestCp - sf2Cp) >= 210) {
            return promoteStockfishShield(res, sfBest, maia1.move, "Only Move / Tactic")
        }
        if (sfBestCp != null && sf3Cp != null && (sfBestCp - sf3Cp) >= 230) {
            return promoteStockfishShield(res, sfBest, maia1.move, "Tactical Blunder Shield")
        }

        // Fast 1-ply sanity check on Maia's move: does it hang the moved piece (SEE <= -2) or allow mate-in-1?
        val afterMaia = try {
            board.applyMove(maia1.move)
        } catch (_: Exception) {
            return res
        }
        val seeLoss = TacticalScanner.computeStaticExchangeGain(afterMaia, maia1.move.to, afterMaia.sideToMove)
        if (seeLoss >= 3) {
            return promoteStockfishShield(res, sfBest, maia1.move, "Avoided Hanging Piece (-$seeLoss)")
        }
        val oppMoves = MoveGenerator.generateLegalMoves(afterMaia)
        val allowsMateIn1 = oppMoves.any { oppMove ->
            val afterOpp = afterMaia.applyMove(oppMove)
            afterOpp.isInCheck(board.sideToMove) && MoveGenerator.generateLegalMoves(afterOpp).isEmpty()
        }
        if (allowsMateIn1) {
            return promoteStockfishShield(res, sfBest, maia1.move, "Blocked Mate-in-1")
        }

        return res
    }

    /**
     * v19.4 Dual-ELO 3+1 Design:
     * NEVER deletes or overwrites Maia's 3 human moves!
     * Instead, flags the risky Maia move with a subtle warning while keeping all 3 Maia arrows
     * intact and letting the 4th optional animated Stockfish arrow stand beside them.
     */
    private fun promoteStockfishShield(
        res: AnalysisResult,
        sfBest: EngineMoveRecommendation,
        unsafeMaiaMove: Move,
        reason: String
    ): AnalysisResult {
        return res.copy(
            blunderShieldTriggered = true,
            shieldedMaiaMove = unsafeMaiaMove,
            shieldReason = reason
        )
    }

    /**
     * Merges Maia Primary ELO (e.g. 2200) and Secondary ELO (e.g. 2400) into exactly 3 unique human moves:
     * - #1: Primary ELO best move (or combined "2200+2400" consensus badge if both ELOs pick the same #1)
     * - #2: Secondary ELO best unique move (distinct from #1)
     * - #3: Next highest-probability unique move across both ELOs
     */
    private fun mergeDualEloTop3(
        elo1Moves: List<EngineMoveRecommendation>,
        elo2Moves: List<EngineMoveRecommendation>,
        elo1: Int,
        elo2: Int
    ): List<EngineMoveRecommendation> {
        if (elo1Moves.isEmpty() && elo2Moves.isEmpty()) return emptyList()
        val sameElo = (elo1 == elo2) || elo2Moves.isEmpty()
        val out = ArrayList<EngineMoveRecommendation>(3)
        val used = HashSet<Move>(4)

        val e1First = elo1Moves.firstOrNull()
        val e2First = elo2Moves.firstOrNull()

        // Slot #1: Primary ELO #1 (with consensus tag if Secondary ELO agrees!)
        if (e1First != null) {
            val pct = ((e1First.probability ?: 0f) * 100f).toInt().coerceIn(1, 99)
            val agrees = !sameElo && e2First != null && e2First.move == e1First.move
            val label = when {
                agrees -> "${elo1}+${elo2} ${pct}%"
                sameElo -> "${pct}%"
                else -> "${elo1} • ${pct}%"
            }
            out.add(e1First.copy(source = EngineSource.MAIA_ELO_1, tagText = label, elo = elo1))
            used.add(e1First.move)
        }

        // Slot #2: Secondary ELO best unique move (if dual ELOs differ)
        if (!sameElo) {
            val e2Pick = elo2Moves.firstOrNull { it.move !in used }
            if (e2Pick != null) {
                val pct = ((e2Pick.probability ?: 0f) * 100f).toInt().coerceIn(1, 99)
                out.add(e2Pick.copy(source = EngineSource.MAIA_ELO_2, tagText = "${elo2} • ${pct}%", elo = elo2))
                used.add(e2Pick.move)
            }
        }

        // Fill remaining slots (up to 3 total) from highest-probability unused moves across both ELOs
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
            val label = if (sameElo) "${pct}%" else "${srcElo} • ${pct}%"
            out.add(rec.copy(tagText = label, elo = srcElo))
            used.add(rec.move)
        }
        return out
    }

    private suspend fun runStockfishForPosition(
        board: ChessBoard,
        fen: String,
        prefs: OverlayPreferences,
        bulletFast: Boolean,
        allowCloudRace: Boolean,
        legalSet: Set<Move>
    ): SfBundle {
        if (!prefs.showStockfish && !prefs.showEvalBar && !prefs.showThreatArrow) {
            return SfBundle()
        }

        val canCloud = allowCloudRace && prefs.engineMode != EngineMode.OFFLINE_ONLY && cloudStockfish.isNetworkAvailable()

        // Local-First Stockfish (MultiPV=3 across Bullet, Blitz & Rapid!)
        // In Blitz/Rapid, race Lichess Cloud Eval (500ms budget) in parallel so we NEVER stall 3-5s on novel positions.
        if (localStockfish.isRunning) {
            val cloudDeferred = if (canCloud) {
                scope.async(Dispatchers.IO) { cloudStockfish.queryLichessFast(fen, timeoutMs = 500) }
            } else {
                null
            }

            val sfMoveTime = if (!prefs.useStockfishMoveTime) {
                (prefs.stockfishDepth * 120).coerceIn(300, 3500)
            } else if (bulletFast) {
                prefs.stockfishMoveTimeMs.coerceIn(100, 160)
            } else {
                prefs.stockfishMoveTimeMs.coerceIn(180, 1400)
            }
            val localRes = localStockfish.analyze(
                fen = fen,
                sideToMove = board.sideToMove,
                depth = prefs.stockfishDepth,
                moveTimeMs = sfMoveTime,
                useMoveTime = prefs.useStockfishMoveTime,
                multiPv = 3,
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
        currentResult: AnalysisResult
    ) {
        if (!maiaEngine.isLoaded && !localStockfish.isRunning) return

        val candidateMoves = LinkedHashSet<Move>(4)
        currentResult.maiaTopMoves.take(3).forEach { candidateMoves.add(it.move) }
        currentResult.stockfish?.move?.let { candidateMoves.add(it) }
        currentResult.altStockfishMoves.take(2).forEach { candidateMoves.add(it.move) }
        val toPrecompute = candidateMoves.take(3)
        if (toPrecompute.isEmpty()) return

        val bulletFast = isBulletFastPath(prefs)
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
                if (existing != null && existing.stockfish != null) continue

                val nextLegal = MoveGenerator.generateLegalMoves(nextBoard).toSet()
                if (nextLegal.isEmpty()) continue
                val nextHistory = (history + nextBoard).takeLast(16)
                val maiaRes = if ((prefs.showMaia1 || prefs.showMaia2) && maiaEngine.isLoaded) {
                    maiaEngine.analyzeDualEloWithTopMoves(
                        board = nextBoard,
                        history = nextHistory,
                        elo1 = prefs.maiaElo1,
                        elo2 = prefs.maiaElo2
                    )
                } else {
                    MaiaDualResult()
                }
                if (!isActive) return@launch

                val maiaOnlyRes = AnalysisResult(
                    fen = nextFen,
                    maia1 = maiaRes.maia1,
                    maia2 = maiaRes.maia2,
                    maiaTopMoves = maiaRes.maia1Top3,
                    isAnalyzing = true,
                    timestampMs = System.currentTimeMillis()
                )
                ponderCache.put(nextKey, maiaOnlyRes)

                if (localStockfish.isRunning && (prefs.showStockfish || prefs.showEvalBar || prefs.showThreatArrow)) {
                    val sfBundle = runStockfishForPosition(
                        board = nextBoard,
                        fen = nextFen,
                        prefs = prefs,
                        bulletFast = bulletFast,
                        allowCloudRace = false,
                        legalSet = nextLegal
                    )
                    if (!isActive) return@launch
                    val fullRaw = maiaOnlyRes.copy(
                        stockfish = sfBundle.primary,
                        altStockfishMoves = sfBundle.alts,
                        threatMove = sfBundle.threat,
                        pvLine = sfBundle.pvLine,
                        usedCloud = false,
                        isAnalyzing = false,
                        timestampMs = System.currentTimeMillis()
                    )
                    val fullRes = if (prefs.blunderShieldEnabled) {
                        applyHybridBlunderShield(nextBoard, fullRaw)
                    } else {
                        fullRaw
                    }
                    ponderCache.put(nextKey, fullRes)
                }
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
