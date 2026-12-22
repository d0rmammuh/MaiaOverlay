package com.maiaoverlay.engine

import com.maiaoverlay.assets.ModelManager
import com.maiaoverlay.chess.ChessBoard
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
 * Coordinates Maia-3 (ELO 1 & ELO 2) and Stockfish concurrently.
 * Emits Maia predictions immediately upon completion and updates with Stockfish
 * once its UCI search finishes, cancelling stale jobs whenever the position changes.
 */
class EngineCoordinator(
    private val modelManager: ModelManager,
    private val scope: CoroutineScope
) : AutoCloseable {

    private val maiaEngine = Maia3Engine()
    private val stockfishEngine = StockfishEngine()

    private val _analysisResult = MutableStateFlow(AnalysisResult())
    val analysisResult: StateFlow<AnalysisResult> = _analysisResult.asStateFlow()

    private var activeJob: Job? = null

    suspend fun initializeEngines(): Pair<Boolean, Boolean> {
        modelManager.refreshStatus()
        val maiaOk = modelManager.getMaiaModelFile()?.let { maiaEngine.loadModel(it) } ?: false
        val sfOk = modelManager.getStockfishBinaryFile()?.let { stockfishEngine.start(it) } ?: false
        return maiaOk to sfOk
    }

    fun analyzePosition(
        board: ChessBoard,
        history: List<ChessBoard>,
        prefs: OverlayPreferences
    ) {
        val fen = board.toFen()
        activeJob?.cancel()
        stockfishEngine.cancelActiveSearch()

        _analysisResult.value = AnalysisResult(
            fen = fen,
            isAnalyzing = true,
            timestampMs = System.currentTimeMillis()
        )

        activeJob = scope.launch(Dispatchers.Default) {
            val maiaDeferred = async(Dispatchers.Default) {
                if ((prefs.showMaia1 || prefs.showMaia2) && maiaEngine.isLoaded) {
                    maiaEngine.analyzeDualElo(
                        board = board,
                        history = history,
                        elo1 = prefs.maiaElo1,
                        elo2 = prefs.maiaElo2
                    )
                } else {
                    null to null
                }
            }

            val sfDeferred = async(Dispatchers.IO) {
                if (prefs.showStockfish && stockfishEngine.isRunning) {
                    stockfishEngine.analyze(
                        fen = fen,
                        sideToMove = board.sideToMove,
                        depth = prefs.stockfishDepth,
                        moveTimeMs = prefs.stockfishMoveTimeMs,
                        useMoveTime = prefs.useStockfishMoveTime
                    )
                } else {
                    null
                }
            }

            // Emit Maia results immediately (typically 15-40ms) without blocking on Stockfish
            val (maia1, maia2) = maiaDeferred.await()
            if (!isActive) return@launch
            _analysisResult.value = _analysisResult.value.copy(
                fen = fen,
                maia1 = maia1,
                maia2 = maia2,
                isAnalyzing = prefs.showStockfish && stockfishEngine.isRunning,
                timestampMs = System.currentTimeMillis()
            )

            // Emit Stockfish result once ready
            val sfRec = sfDeferred.await()
            if (!isActive) return@launch
            _analysisResult.value = AnalysisResult(
                fen = fen,
                maia1 = maia1,
                maia2 = maia2,
                stockfish = sfRec,
                isAnalyzing = false,
                timestampMs = System.currentTimeMillis()
            )
        }
    }

    fun clearAnalysis() {
        activeJob?.cancel()
        stockfishEngine.cancelActiveSearch()
        _analysisResult.value = AnalysisResult()
    }

    override fun close() {
        activeJob?.cancel()
        maiaEngine.close()
        stockfishEngine.close()
    }
}
