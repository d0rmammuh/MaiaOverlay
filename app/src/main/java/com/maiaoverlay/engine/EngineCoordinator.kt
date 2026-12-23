package com.maiaoverlay.engine

import android.content.Context
import com.maiaoverlay.assets.ModelManager
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.data.EngineMode
import com.maiaoverlay.data.OverlayPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Coordinates Maia-3 (ELO 1 & ELO 2 locally via ONNX Runtime) and Hybrid Stockfish
 * (Lichess Cloud MultiPV-3 when cached -> local offline Stockfish MultiPV-3 -> Stockfish.online fallback).
 */
class EngineCoordinator(
    context: Context,
    private val modelManager: ModelManager,
    private val scope: CoroutineScope
) : AutoCloseable {

    private val maiaEngine = Maia3Engine()
    private val localStockfish = StockfishEngine()
    private val cloudStockfish = CloudStockfishEngine(context.applicationContext)

    private val _analysisResult = MutableStateFlow(AnalysisResult())
    val analysisResult: StateFlow<AnalysisResult> = _analysisResult.asStateFlow()

    val isMaiaLoaded: Boolean get() = maiaEngine.isLoaded
    val isLocalStockfishRunning: Boolean get() = localStockfish.isRunning

    fun getMaiaDiagnostics(): MaiaDiagnosticsSnapshot = maiaEngine.getDiagnostics()

    suspend fun runMaiaSelfTest(elo: Int = 1500): MaiaDiagnosticsSnapshot = maiaEngine.runSelfTest(elo)

    suspend fun unloadMaiaModel() {
        activeJob?.cancel()
        maiaEngine.unloadModel()
    }

    private var activeJob: Job? = null

    suspend fun initializeEngines(): Pair<Boolean, Boolean> {
        modelManager.refreshStatus()
        val maiaOk = modelManager.getMaiaModelFile()?.let { maiaEngine.loadModel(it) } ?: false
        val sfOk = modelManager.getStockfishBinaryFile()?.let { localStockfish.start(it) } ?: false
        return maiaOk to sfOk
    }

    fun analyzePosition(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences
    ) {
        val fen = board.toFen()
        activeJob?.cancel()
        localStockfish.cancelActiveSearch()

        _analysisResult.value = AnalysisResult(
            fen = fen,
            isAnalyzing = true,
            usedCloud = prefs.engineMode != EngineMode.OFFLINE_ONLY && cloudStockfish.isNetworkAvailable(),
            timestampMs = System.currentTimeMillis()
        )

        activeJob = scope.launch(Dispatchers.Default) {
            val maiaDeferred = async(Dispatchers.Default) {
                if ((prefs.showMaia1 || prefs.showMaia2) && maiaEngine.isLoaded) {
                    maiaEngine.analyzeDualEloWithTopMoves(
                        board = board,
                        history = history,
                        elo1 = prefs.maiaElo1,
                        elo2 = prefs.maiaElo2
                    )
                } else {
                    MaiaDualResult()
                }
            }

            data class SfBundle(
                val primary: EngineMoveRecommendation? = null,
                val threat: com.maiaoverlay.chess.Move? = null,
                val usedCloud: Boolean = false,
                val alts: List<EngineMoveRecommendation> = emptyList(),
                val pvLine: List<String> = emptyList()
            )

            val sfDeferred = async(Dispatchers.IO) {
                if (!prefs.showStockfish && !prefs.showEvalBar && !prefs.showThreatArrow) {
                    return@async SfBundle()
                }

                val allowCloud = prefs.engineMode != EngineMode.OFFLINE_ONLY
                var singleMoveCloudFallback: CloudEvalResult? = null

                if (allowCloud && cloudStockfish.isNetworkAvailable()) {
                    val cloudRes = cloudStockfish.analyze(fen, prefs.stockfishDepth)
                    if (cloudRes != null) {
                        // Use Cloud immediately if it already has MultiPV Top-3 (e.g. Lichess Cloud Eval)
                        // OR if local Stockfish isn't available.
                        if (cloudRes.altRecommendations.isNotEmpty() || !localStockfish.isRunning) {
                            return@async SfBundle(
                                primary = cloudRes.recommendation,
                                threat = cloudRes.threatMove,
                                usedCloud = true,
                                alts = cloudRes.altRecommendations,
                                pvLine = cloudRes.pvLine
                            )
                        }
                        singleMoveCloudFallback = cloudRes
                    }
                }

                // Local offline Stockfish with native MultiPV=3 guarantees Top-3 on middlegame/endgame positions
                if (localStockfish.isRunning) {
                    val localRes = localStockfish.analyze(
                        fen = fen,
                        sideToMove = board.sideToMove,
                        depth = prefs.stockfishDepth,
                        moveTimeMs = prefs.stockfishMoveTimeMs,
                        useMoveTime = prefs.useStockfishMoveTime,
                        multiPv = 3
                    )
                    if (localRes != null) {
                        return@async SfBundle(
                            primary = localRes.recommendation,
                            threat = localRes.threatMove,
                            usedCloud = false,
                            alts = localRes.altRecommendations,
                            pvLine = localRes.pvLine
                        )
                    }
                }

                if (singleMoveCloudFallback != null) {
                    return@async SfBundle(
                        primary = singleMoveCloudFallback.recommendation,
                        threat = singleMoveCloudFallback.threatMove,
                        usedCloud = true,
                        alts = singleMoveCloudFallback.altRecommendations,
                        pvLine = singleMoveCloudFallback.pvLine
                    )
                }

                SfBundle()
            }

            // Emit Maia-3 Top-3 human arrows immediately (~15-40ms) without waiting on Stockfish
            val maiaRes = maiaDeferred.await()
            val maia1 = maiaRes.maia1
            val maia2 = maiaRes.maia2
            val maiaTopMoves = maiaRes.maia1Top3
            if (!isActive) return@launch
            _analysisResult.value = _analysisResult.value.copy(
                fen = fen,
                maia1 = maia1,
                maia2 = maia2,
                maiaTopMoves = maiaTopMoves,
                isAnalyzing = prefs.showStockfish || prefs.showEvalBar,
                timestampMs = System.currentTimeMillis()
            )

            // Emit Stockfish + MultiPV-3 + Eval Bar + Threat Move once ready
            val sfBundle = sfDeferred.await()
            if (!isActive) return@launch
            _analysisResult.value = AnalysisResult(
                fen = fen,
                maia1 = maia1,
                maia2 = maia2,
                maiaTopMoves = maiaTopMoves,
                stockfish = sfBundle.primary,
                altStockfishMoves = sfBundle.alts,
                threatMove = sfBundle.threat,
                pvLine = sfBundle.pvLine,
                usedCloud = sfBundle.usedCloud,
                isAnalyzing = false,
                timestampMs = System.currentTimeMillis()
            )
        }
    }

    fun clearAnalysis() {
        activeJob?.cancel()
        localStockfish.cancelActiveSearch()
        _analysisResult.value = AnalysisResult()
    }

    override fun close() {
        activeJob?.cancel()
        maiaEngine.close()
        localStockfish.close()
    }
}
