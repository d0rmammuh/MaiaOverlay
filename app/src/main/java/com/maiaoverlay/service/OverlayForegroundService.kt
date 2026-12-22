package com.maiaoverlay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.maiaoverlay.MainActivity
import com.maiaoverlay.R
import com.maiaoverlay.assets.ModelManager
import com.maiaoverlay.capture.ScreenCaptureManager
import com.maiaoverlay.chess.GameReviewTracker
import com.maiaoverlay.chess.OpeningBook
import com.maiaoverlay.chess.TacticalScanner
import com.maiaoverlay.data.OverlayPreferences
import com.maiaoverlay.data.PreferencesRepository
import com.maiaoverlay.data.SpeedPreset
import com.maiaoverlay.engine.AnalysisResult
import com.maiaoverlay.engine.EngineCoordinator
import com.maiaoverlay.overlay.ArrowOverlayView
import com.maiaoverlay.overlay.BoardCalibrationOverlay
import com.maiaoverlay.overlay.FloatingBubbleCallbacks
import com.maiaoverlay.overlay.FloatingControlBubble
import com.maiaoverlay.vision.BoardAutoDetector
import com.maiaoverlay.vision.BoardStateTracker
import com.maiaoverlay.vision.BoardUpdateResult
import com.maiaoverlay.vision.MoveListOcrSync
import com.maiaoverlay.vision.OnnxPieceClassifier
import com.maiaoverlay.vision.BoardSightDecision
import com.maiaoverlay.vision.BoardSightEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * MaiaOverlay v3.0 Foreground Service orchestrating:
 * - Zero-contamination clean baseline captures (hides arrowOverlay for 1 frame before learning)
 * - Arrow-masked ZeroModelVisionTracker + optional ONNX classifier
 * - Auto-adaptive Bullet / Blitz / Rapid speed pacing
 * - Offline ECO Opening Book, Blunder Guard + Haptic Vibration, Tactical Hanging Piece scanner
 * - Live Game Review, Accuracy % & PGN Export
 */
class OverlayForegroundService : Service(), FloatingBubbleCallbacks {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var modelManager: ModelManager
    private lateinit var pieceClassifier: OnnxPieceClassifier
    private lateinit var boardSight: BoardSightEngine
    @Volatile
    private var lastBoardSightScore: Int = 64
    @Volatile
    private var lastA11ySyncMs: Long = 0L
    @Volatile
    private var lastA11ySan: String = ""
    private val a11yBoardsByPly = ArrayList<com.maiaoverlay.chess.ChessBoard>().apply { add(com.maiaoverlay.chess.ChessBoard.startingPosition()) }
    private val a11yMovesUci = ArrayList<String>()
    private lateinit var moveListOcrSync: MoveListOcrSync
    private var ocrLoopJob: kotlinx.coroutines.Job? = null
    private lateinit var boardTracker: BoardStateTracker
    private lateinit var gameReview: GameReviewTracker
    private lateinit var engineCoordinator: EngineCoordinator
    private lateinit var captureManager: ScreenCaptureManager

    private lateinit var arrowOverlay: ArrowOverlayView
    private lateinit var calibrationOverlay: BoardCalibrationOverlay
    private lateinit var controlBubble: FloatingControlBubble

    @Volatile
    private var currentPrefs: OverlayPreferences = OverlayPreferences()
    private val isPaused = AtomicBoolean(false)
    private val isCalibrating = AtomicBoolean(false)

    @Volatile
    private var lastCroppedFrameCopy: Bitmap? = null
    private var lastMoveTimestampMs: Long = 0L
    private var lastMovedByColor = com.maiaoverlay.chess.Color.WHITE
    private var pendingBlunderCheck = false
    private var blunderAlertClearJob: kotlinx.coroutines.Job? = null
    private var baselineRefreshJob: kotlinx.coroutines.Job? = null
    private val isCleaningUp = AtomicBoolean(false)
    private var blunderAlertActive = false
    private var midGameScrollHintShown = false
    @Volatile private var myTurnOnly = false

    override fun onCreate() {
        super.onCreate()
        prefsRepo = PreferencesRepository(applicationContext)
        modelManager = ModelManager(applicationContext)
        pieceClassifier = OnnxPieceClassifier()
        boardSight = BoardSightEngine()
        moveListOcrSync = MoveListOcrSync()
        boardTracker = BoardStateTracker()
        gameReview = GameReviewTracker()
        engineCoordinator = EngineCoordinator(applicationContext, modelManager, serviceScope)

        arrowOverlay = ArrowOverlayView(this)
        calibrationOverlay = BoardCalibrationOverlay(
            context = this,
            onAutoDetectRequested = { callback -> runAutoDetectForCalibration(callback) },
            onConfirm = { rect, flipped -> handleCalibrationConfirmed(rect, flipped) },
            onCancel = { handleCalibrationCancelled() }
        )
        controlBubble = FloatingControlBubble(this, this)

        captureManager = ScreenCaptureManager(
            context = this,
            scope = serviceScope,
            onStableBoardFrame = { bitmap -> handleStableBoardFrame(bitmap) },
            onProjectionStopped = { stopOverlayService() }
        )

        observePreferencesAndAnalysis()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopOverlayService()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                promoteToForeground(paused = false)
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Int.MIN_VALUE)
                val dataIntent = extractProjectionData(intent)
                if (resultCode == Int.MIN_VALUE || dataIntent == null) {
                    stopOverlayService()
                    return START_NOT_STICKY
                }
                startPipeline(resultCode, dataIntent)
                return START_STICKY
            }

            else -> {
                stopOverlayService()
                return START_NOT_STICKY
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!_isRunning.value) return
        serviceScope.launch {
            delay(250L)
            val rotated = captureManager.handleOrientationChange()
            if (rotated && !isCalibrating.get()) {
                val detected = captureAndAutoDetectClean()
                if (detected != null) {
                    prefsRepo.saveBoardCalibration(detected, currentPrefs.isBoardFlipped)
                    captureManager.updateBoardRect(detected)
                    captureCleanBaselineAndAnalyze()
                    showToast("Board auto-aligned after rotation")
                }
            }
        }
    }

    private fun startPipeline(resultCode: Int, dataIntent: Intent) {
        serviceScope.launch {
            currentPrefs = prefsRepo.preferencesFlow.first()
            applySpeedPresetToPipeline(currentPrefs.speedPreset)

            arrowOverlay.attach()
            controlBubble.attach(
                prefs = currentPrefs,
                paused = isPaused.get(),
                turn = boardTracker.getCurrentBoard().sideToMove,
                analysis = engineCoordinator.analysisResult.value,
                opening = formatPanelBadge()
            )

            val classifierReady = withContext(Dispatchers.IO) {
                modelManager.refreshStatus()
                modelManager.getPieceClassifierFile()?.let { pieceClassifier.loadModel(it) } ?: false
            }
            val (maiaReady, sfReady) = engineCoordinator.initializeEngines()
            Log.i(TAG, "v3.0 ready: onnx=$classifierReady, maia3=$maiaReady, sf=$sfReady")

            val started = captureManager.startCapture(
                resultCode = resultCode,
                data = dataIntent,
                initialRect = currentPrefs.boardRect(),
                intervalMs = currentPrefs.pollingIntervalMs.toLong()
            )
            if (!started) {
                showToast("Failed to start screen capture")
                stopOverlayService()
                return@launch
            }

            _isRunning.value = true
            startMoveListOcrLoop()

            if (!currentPrefs.isCalibrated) {
                openCalibrationOverlay()
            } else {
                captureCleanBaselineAndAnalyze()
            }
        }
    }

    private fun observePreferencesAndAnalysis() {
        serviceScope.launch {
            ChessMoveAccessibilityService.latestRows.collect { rawSnap ->
                if (rawSnap == null || !_isRunning.value || isPaused.get() || isCalibrating.get()) return@collect

                val solved = withContext(Dispatchers.Default) {
                    val full = captureManager.captureFullScreenBitmap()
                    val liveScan = if (full != null) {
                        try {
                            boardSight.scanBoard(full, currentPrefs.boardRect(), currentPrefs.isBoardFlipped)
                        } finally {
                            if (!full.isRecycled) full.recycle()
                        }
                    } else null

                    ChessMoveAccessibilityService.solveRowsWithBoardSight(
                        rows = rawSnap.rows,
                        knownBoardsByPly = a11yBoardsByPly.toList(),
                        knownMovesUci = a11yMovesUci.toList(),
                        liveScan = liveScan,
                        boardSight = boardSight,
                        timestampMs = rawSnap.timestampMs
                    )
                } ?: return@collect

                a11yBoardsByPly.clear()
                a11yBoardsByPly.addAll(solved.allBoardsFromStart)
                a11yMovesUci.clear()
                a11yMovesUci.addAll(solved.allMovesUci)

                lastA11ySyncMs = solved.timestampMs
                lastA11ySan = solved.lastMoveSan

                val curFen = boardTracker.getCurrentBoard().toFen()
                if (solved.board.toFen() != curFen) {
                    val synced = boardTracker.syncToExactBoard(solved.board, solved.allBoardsFromStart)
                    lastMovedByColor = synced.board.sideToMove.opposite()
                    pendingBlunderCheck = true
                    gameReview.reset()
                    solved.allMovesUci.forEach { gameReview.recordMove(it) }
                    lastBoardSightScore = 64

                    controlBubble.updateState(
                        prefs = currentPrefs,
                        paused = isPaused.get(),
                        turn = synced.board.sideToMove,
                        opening = formatPanelBadge()
                    )
                    engineCoordinator.analyzePosition(synced.board, synced.history, currentPrefs)
                }
            }
        }

        serviceScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val reanalyzeNeeded = prefs.maiaElo1 != currentPrefs.maiaElo1 ||
                    prefs.maiaElo2 != currentPrefs.maiaElo2 ||
                    prefs.engineMode != currentPrefs.engineMode
                val intervalChanged = prefs.pollingIntervalMs != currentPrefs.pollingIntervalMs
                val speedChanged = prefs.speedPreset != currentPrefs.speedPreset
                currentPrefs = prefs

                if (speedChanged) applySpeedPresetToPipeline(prefs.speedPreset)
                if (intervalChanged) captureManager.updatePollingInterval(prefs.pollingIntervalMs.toLong())

                renderArrowOverlay()
                controlBubble.updateState(
                    prefs = prefs,
                    paused = isPaused.get(),
                    turn = boardTracker.getCurrentBoard().sideToMove,
                    analysis = engineCoordinator.analysisResult.value,
                    opening = formatPanelBadge(),
                    blunderAlert = blunderAlertActive
                )

                if (reanalyzeNeeded && _isRunning.value && !isPaused.get()) {
                    engineCoordinator.analyzePosition(
                        board = boardTracker.getCurrentBoard(),
                        history = boardTracker.getRecentHistory(),
                        prefs = prefs
                    )
                }
            }
        }

        serviceScope.launch {
            engineCoordinator.analysisResult.collect { result ->
                // Blunder Guard check once Stockfish evaluation arrives
                val cp = result.evalWhiteCp
                if (pendingBlunderCheck && cp != null && !result.isAnalyzing) {
                    pendingBlunderCheck = false
                    val isBlunder = gameReview.recordEvalAfterMove(cp, lastMovedByColor)
                    if (isBlunder && currentPrefs.blunderVibrationEnabled) {
                        triggerBlunderAlert()
                    }
                }

                renderArrowOverlay()
                controlBubble.updateState(
                    prefs = currentPrefs,
                    paused = isPaused.get(),
                    turn = boardTracker.getCurrentBoard().sideToMove,
                    analysis = result,
                    opening = formatPanelBadge(),
                    blunderAlert = blunderAlertActive
                )
            }
        }
    }

    /**
     * CRITICAL FIX for frozen-after-move-1 bug:
     * Temporarily hides arrowOverlay for 1 frame (~70ms) so the reference baseline
     * stored inside ZeroModelVisionTracker NEVER contains our own drawn arrows!
     */
    private fun captureCleanBaselineAndAnalyze() {
        baselineRefreshJob?.cancel()
        baselineRefreshJob = serviceScope.launch {
            val cleanFull = grabArrowFreeFrameWithRetry(maxAttempts = 5, stepDelayMs = 35L)
            if (cleanFull != null) {
                try {
                    val r = currentPrefs.boardRect()
                    val cl = r.left.coerceIn(0, cleanFull.width - 1)
                    val ct = r.top.coerceIn(0, cleanFull.height - 1)
                    val cw = r.width().coerceAtLeast(32).coerceAtMost(cleanFull.width - cl)
                    val ch = r.height().coerceAtLeast(32).coerceAtMost(cleanFull.height - ct)
                    val cleanCrop = Bitmap.createBitmap(cleanFull, cl, ct, cw, ch)
                    try {
                        boardSight.reset()
                        val prev = lastCroppedFrameCopy
                        lastCroppedFrameCopy = cleanCrop.copy(Bitmap.Config.ARGB_8888, false)
                        prev?.let { if (!it.isRecycled) it.recycle() }
                    } finally {
                        cleanCrop.recycle()
                    }
                } finally {
                    cleanFull.recycle()
                }
            }

            // Mid-game instant catch-up: try OCR BEFORE analyzing starting position so it never flashes move 1
            val cleanForOcr = captureManager.captureFullScreenBitmap()
            if (cleanForOcr != null) {
                val ocrRes = try {
                    moveListOcrSync.syncFromFullScreen(cleanForOcr, currentPrefs.boardRect(), currentPrefs.isBoardFlipped, controlBubble.getPanelScreenRect(), boardTracker.getCurrentBoard().toFen())
                } catch (_: Exception) {
                    null
                } finally {
                    if (!cleanForOcr.isRecycled) cleanForOcr.recycle()
                }
                if (ocrRes != null) {
                    val synced = boardTracker.syncToExactBoard(ocrRes.board, ocrRes.allBoardsFromStart)
                    gameReview.reset()
                    ocrRes.allMovesUci.forEach { gameReview.recordMove(it) }
                    controlBubble.updateState(
                        prefs = currentPrefs,
                        paused = isPaused.get(),
                        turn = synced.board.sideToMove,
                        opening = formatPanelBadge()
                    )
                    showToast("Synced mid-game (${ocrRes.moveCountPlies} plies)")
                } else if (moveListOcrSync.needsScrollToMoveOne && !midGameScrollHintShown) {
                    midGameScrollHintShown = true
                    showToast("Scroll move list to 1. once to sync mid-game")
                }
            }

            // Mid-game startup guard (v11.2):
            // Never flash fake Move-1 (e2->e4) arrows when started 10-15+ moves into a game!
            val curBoard = boardTracker.getCurrentBoard()
            val isStillAtStartPos = curBoard.toFen() == com.maiaoverlay.chess.ChessBoard.START_FEN
            var looksMidGame = false
            if (isStillAtStartPos) {
                val checkFull = captureManager.captureFullScreenBitmap()
                if (checkFull != null) {
                    try {
                        val scan = boardSight.scanBoard(checkFull, currentPrefs.boardRect(), currentPrefs.isBoardFlipped)
                        if (scan != null) {
                            val startMm = boardSight.countHardMismatches(curBoard, scan)
                            if (startMm >= 4) {
                                looksMidGame = true
                                lastBoardSightScore = 64 - startMm
                            }
                        }
                    } finally {
                        if (!checkFull.isRecycled) checkFull.recycle()
                    }
                }
            }

            if (looksMidGame) {
                // Clear stale move-1 arrows & trigger hands-free Accessibility scroll to Move 1.
                engineCoordinator.clearAnalysis()
                ChessMoveAccessibilityService.requestMidGameAutoScroll()
                controlBubble.updateState(
                    prefs = currentPrefs,
                    paused = isPaused.get(),
                    turn = curBoard.sideToMove,
                    opening = "Mid-game detected • Syncing..."
                )
            } else if (!isPaused.get()) {
                engineCoordinator.analyzePosition(
                    board = curBoard,
                    history = boardTracker.getRecentHistory(),
                    prefs = currentPrefs
                )
            }
        }
    }

    private suspend fun grabArrowFreeFrameWithRetry(maxAttempts: Int, stepDelayMs: Long): Bitmap? {
        captureManager.setCleanCaptureActive(true)
        arrowOverlay.visibility = View.INVISIBLE
        return try {
            delay(55L)
            var frame: Bitmap? = null
            for (i in 0 until maxAttempts) {
                frame = captureManager.captureFullScreenBitmap()
                if (frame != null) break
                delay(stepDelayMs)
            }
            frame
        } finally {
            arrowOverlay.visibility = View.VISIBLE
            captureManager.setCleanCaptureActive(false)
        }
    }

    private suspend fun handleStableBoardFrame(croppedBoard: Bitmap) {
        try {
            if (isPaused.get() || isCalibrating.get()) return

            val prevCopy = lastCroppedFrameCopy
            lastCroppedFrameCopy = croppedBoard.copy(Bitmap.Config.ARGB_8888, false)
            prevCopy?.let { if (!it.isRecycled) it.recycle() }

            if (pieceClassifier.isReady) {
                val visualMatrix = pieceClassifier.recognizeBoard(croppedBoard) ?: return
                val update = boardTracker.processDetectedMatrix(visualMatrix, currentPrefs.isBoardFlipped)
                handleBoardTrackerUpdate(update)
                return
            }

            // MaiaOverlay v9.0: Direct 64-Square BoardSight Engine (arrow-blind & zero-drift)
            val cropRect = Rect(0, 0, croppedBoard.width, croppedBoard.height)
            val decision = boardSight.evaluateFrame(
                fullScreen = croppedBoard,
                boardRect = cropRect,
                isFlipped = currentPrefs.isBoardFlipped,
                currentBoard = boardTracker.getCurrentBoard(),
                history = boardTracker.getRecentHistory(16)
            ) ?: return

            when (decision) {
                is BoardSightDecision.InSync -> {
                    lastBoardSightScore = decision.matchScore
                }

                is BoardSightDecision.DetectedMoves -> {
                    lastBoardSightScore = decision.matchScore
                    val update = boardTracker.applyVerifiedMoves(decision.moves)
                    handleBoardTrackerUpdate(update)
                }

                is BoardSightDecision.CorrectedTurnAndMove -> {
                    lastBoardSightScore = decision.matchScore
                    val correctedBase = boardTracker.getCurrentBoard().withSideToMove(decision.flippedSide)
                    val afterMove = correctedBase.applyMove(decision.move)
                    val hist = boardTracker.getRecentHistory(15) + afterMove
                    val synced = boardTracker.syncToExactBoard(afterMove, hist)
                    lastMovedByColor = synced.board.sideToMove.opposite()
                    pendingBlunderCheck = true
                    gameReview.recordMove(decision.move.toUci())
                    controlBubble.updateState(
                        prefs = currentPrefs,
                        paused = isPaused.get(),
                        turn = synced.board.sideToMove,
                        opening = formatPanelBadge()
                    )
                    engineCoordinator.analyzePosition(synced.board, synced.history, currentPrefs)
                }

                is BoardSightDecision.ResetToStart -> {
                    lastBoardSightScore = decision.matchScore
                    val reset = boardTracker.reset()
                    gameReview.reset()
                    moveListOcrSync.reset()
        ChessMoveAccessibilityService.clearSnapshot()
        lastA11ySyncMs = 0L
        lastA11ySan = ""
        a11yBoardsByPly.clear()
        a11yBoardsByPly.add(com.maiaoverlay.chess.ChessBoard.startingPosition())
        a11yMovesUci.clear()
                    midGameScrollHintShown = false
                    lastMoveTimestampMs = 0L
                    controlBubble.updateState(
                        prefs = currentPrefs,
                        paused = isPaused.get(),
                        turn = reset.board.sideToMove,
                        opening = formatPanelBadge()
                    )
                    engineCoordinator.analyzePosition(reset.board, reset.history, currentPrefs)
                }

                is BoardSightDecision.RewindToHistory -> {
                    lastBoardSightScore = decision.matchScore
                    val rewound = boardTracker.rewindToBoard(decision.targetBoard)
                    controlBubble.updateState(
                        prefs = currentPrefs,
                        paused = isPaused.get(),
                        turn = rewound.board.sideToMove,
                        opening = formatPanelBadge()
                    )
                    engineCoordinator.analyzePosition(rewound.board, rewound.history, currentPrefs)
                }

                is BoardSightDecision.Desynced -> {
                    lastBoardSightScore = decision.currentMatchScore
                    controlBubble.updateState(
                        prefs = currentPrefs,
                        paused = isPaused.get(),
                        turn = boardTracker.getCurrentBoard().sideToMove,
                        opening = formatPanelBadge()
                    )
                }
            }
        } finally {
            if (!croppedBoard.isRecycled) croppedBoard.recycle()
        }
    }

    private fun handleBoardTrackerUpdate(update: BoardUpdateResult) {
        when (update) {
            is BoardUpdateResult.Transitioned -> {
                val now = SystemClock.elapsedRealtime()
                if (currentPrefs.speedPreset == SpeedPreset.AUTO && lastMoveTimestampMs > 0L) {
                    val delta = now - lastMoveTimestampMs
                    val adaptiveInterval = when {
                        delta < 2500L -> SpeedPreset.BULLET.pollingMs
                        delta < 6500L -> SpeedPreset.BLITZ.pollingMs
                        else -> SpeedPreset.RAPID.pollingMs
                    }
                    captureManager.updatePollingInterval(adaptiveInterval.toLong())
                    boardSight.setConfirmFrames(1)
                }
                lastMoveTimestampMs = now

                lastMovedByColor = update.board.sideToMove.opposite()
                pendingBlunderCheck = true
                update.appliedMoves.forEach { gameReview.recordMove(it.toUci()) }

                controlBubble.updateState(
                    prefs = currentPrefs,
                    paused = isPaused.get(),
                    turn = update.board.sideToMove,
                    opening = formatPanelBadge()
                )
                engineCoordinator.analyzePosition(update.board, update.history, currentPrefs)
            }

            is BoardUpdateResult.ResetToStart -> {
                gameReview.reset()
                moveListOcrSync.reset()
        ChessMoveAccessibilityService.clearSnapshot()
        lastA11ySyncMs = 0L
        lastA11ySan = ""
        a11yBoardsByPly.clear()
        a11yBoardsByPly.add(com.maiaoverlay.chess.ChessBoard.startingPosition())
        a11yMovesUci.clear()
                midGameScrollHintShown = false
                lastMoveTimestampMs = 0L
                engineCoordinator.analyzePosition(update.board, update.history, currentPrefs)
            }

            is BoardUpdateResult.ForceSynced -> {
                controlBubble.updateState(
                    prefs = currentPrefs,
                    paused = isPaused.get(),
                    turn = update.board.sideToMove,
                    opening = formatPanelBadge()
                )
                engineCoordinator.analyzePosition(update.board, update.history, currentPrefs)
            }

            BoardUpdateResult.Unchanged -> Unit
            is BoardUpdateResult.RejectedNoise -> Unit
        }
    }

    private fun captureCleanBaselineAfterMove(boardAfterMove: com.maiaoverlay.chess.ChessBoard) {
        baselineRefreshJob?.cancel()
        baselineRefreshJob = serviceScope.launch {
            val cleanFull = grabArrowFreeFrameWithRetry(maxAttempts = 4, stepDelayMs = 30L)
            if (cleanFull != null) {
                try {
                    val r = currentPrefs.boardRect()
                    val cl = r.left.coerceIn(0, cleanFull.width - 1)
                    val ct = r.top.coerceIn(0, cleanFull.height - 1)
                    val cw = r.width().coerceAtLeast(32).coerceAtMost(cleanFull.width - cl)
                    val ch = r.height().coerceAtLeast(32).coerceAtMost(cleanFull.height - ct)
                    val cleanCrop = Bitmap.createBitmap(cleanFull, cl, ct, cw, ch)
                    try {
                        boardSight.reset()
                    } finally {
                        cleanCrop.recycle()
                    }
                } finally {
                    cleanFull.recycle()
                }
            }
        }
    }

    /**
     * Primary ground-truth sync loop (v6.0):
     * Reads Chess.com / Lichess move list directly via offline ML Kit OCR every ~420ms.
     * Immune to arrows, animations, themes & missed frames.
     */
    private fun startMoveListOcrLoop() {
        ocrLoopJob?.cancel()
        ocrLoopJob = serviceScope.launch(Dispatchers.Default) {
            while (true) {
                val interval = when (currentPrefs.speedPreset) {
                    SpeedPreset.BULLET -> 320L
                    SpeedPreset.BLITZ -> 420L
                    SpeedPreset.RAPID -> 650L
                    SpeedPreset.AUTO -> 420L
                }
                delay(interval)
                if (!_isRunning.value || isPaused.get() || isCalibrating.get()) continue
                if (SystemClock.elapsedRealtime() - lastA11ySyncMs < 2500L && lastA11ySyncMs > 0L) continue

                val full = captureManager.captureFullScreenBitmap() ?: continue
                try {
                    val curBoard = boardTracker.getCurrentBoard()
                    val syncRes = try {
                        moveListOcrSync.syncFromFullScreen(
                            fullScreen = full,
                            boardRect = currentPrefs.boardRect(),
                            isFlipped = currentPrefs.isBoardFlipped,
                            panelExcludeRect = controlBubble.getPanelScreenRect(),
                            currentTrackerFen = curBoard.toFen()
                        )
                    } catch (e: Exception) {
                        Log.d(TAG, "OCR sync skipped: ${e.message}")
                        null
                    }

                    if (syncRes == null && moveListOcrSync.needsScrollToMoveOne) {
                        controlBubble.updateState(
                            prefs = currentPrefs,
                            paused = isPaused.get(),
                            turn = curBoard.sideToMove,
                            opening = formatPanelBadge()
                        )
                    }

                    if (syncRes != null) {
                        // Verify OCR candidate on the EXACT SAME `full` frame (zero extra capture!)
                        val liveScan = boardSight.scanBoard(full, currentPrefs.boardRect(), currentPrefs.isBoardFlipped)
                        val ocrAllowed = if (liveScan != null) {
                            val ocrMm = boardSight.countHardMismatches(syncRes.board, liveScan)
                            val curMm = boardSight.countHardMismatches(curBoard, liveScan)
                            if (ocrMm <= 6 && (ocrMm < curMm || (ocrMm <= 3 && syncRes.board.toFen() != curBoard.toFen()))) {
                                lastBoardSightScore = 64 - ocrMm
                                true
                            } else {
                                false
                            }
                        } else {
                            syncRes.board.toFen() != curBoard.toFen()
                        }

                        if (ocrAllowed) {
                            val synced = boardTracker.syncToExactBoard(syncRes.board, syncRes.allBoardsFromStart)
                            lastMovedByColor = synced.board.sideToMove.opposite()
                            pendingBlunderCheck = true
                            gameReview.reset()
                            syncRes.allMovesUci.forEach { gameReview.recordMove(it) }

                            controlBubble.updateState(
                                prefs = currentPrefs,
                                paused = isPaused.get(),
                                turn = synced.board.sideToMove,
                                opening = formatPanelBadge()
                            )
                            engineCoordinator.analyzePosition(synced.board, synced.history, currentPrefs)
                        }
                    }
                } finally {
                    if (!full.isRecycled) full.recycle()
                }
            }
        }
    }

    private fun applySpeedPresetToPipeline(preset: SpeedPreset) {
        captureManager.updatePollingInterval(preset.pollingMs.toLong())
        boardSight.setConfirmFrames(1)
    }

    private fun triggerBlunderAlert() {
        blunderAlertActive = true
        try {
            val vibrator = getSystemService(Vibrator::class.java)
            vibrator?.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
        blunderAlertClearJob?.cancel()
        blunderAlertClearJob = serviceScope.launch {
            delay(2200L)
            blunderAlertActive = false
            controlBubble.updateState(
                prefs = currentPrefs,
                paused = isPaused.get(),
                turn = boardTracker.getCurrentBoard().sideToMove,
                blunderAlert = false
            )
        }
    }

    private suspend fun captureAndAutoDetectClean(): Rect? {
        arrowOverlay.visibility = View.INVISIBLE
        delay(120L)
        val detected = withContext(Dispatchers.Default) {
            val full = captureManager.captureFullScreenBitmap() ?: return@withContext null
            try {
                BoardAutoDetector.detectBoardRect(full)
            } finally {
                if (!full.isRecycled) full.recycle()
            }
        }
        arrowOverlay.visibility = View.VISIBLE
        return detected
    }

    private fun runAutoDetectForCalibration(onResult: (Rect?) -> Unit) {
        serviceScope.launch {
            calibrationOverlay.setVisibleForCapture(false)
            delay(160L)
            val detected = withContext(Dispatchers.Default) {
                val full = captureManager.captureFullScreenBitmap() ?: return@withContext null
                try {
                    BoardAutoDetector.detectBoardRect(full)
                } finally {
                    if (!full.isRecycled) full.recycle()
                }
            }
            calibrationOverlay.setVisibleForCapture(true)
            showToast(if (detected != null) "Board snapped! Tap Lock" else "Board not found — drag corners")
            onResult(detected)
        }
    }

    private fun formatPanelBadge(): String {
        val op = OpeningBook.lookup(gameReview.getUciMoves())
        val a11yActive = lastA11ySyncMs > 0L && (SystemClock.elapsedRealtime() - lastA11ySyncMs) < 8000L
        val score = lastBoardSightScore
        val appLabel = ChessMoveAccessibilityService.activeAppLabel.value
        val hintTurn = ChessMoveAccessibilityService.latestTurnHint.value?.let { if (it == com.maiaoverlay.chess.Color.WHITE) "W" else "B" } ?: ""
        val status = when {
            a11yActive && lastA11ySan.isNotEmpty() -> "$appLabel ✓ $lastA11ySan${if (hintTurn.isNotEmpty()) " ($hintTurn)" else ""}"
            score >= 62 -> "BoardSight $score/64 ✓"
            moveListOcrSync.needsScrollToMoveOne -> "Sync $score/64 • Scroll 1."
            else -> "Sync $score/64 • Recovering..."
        }
        return if (op != null) "$status • $op" else status
    }

    private fun renderArrowOverlay() {
        val prefs = currentPrefs
        val playerColor = if (prefs.isBoardFlipped) com.maiaoverlay.chess.Color.BLACK else com.maiaoverlay.chess.Color.WHITE
        val allowArrowsByTurn = !myTurnOnly || boardTracker.getCurrentBoard().sideToMove == playerColor
        val visible = !isPaused.get() && allowArrowsByTurn
        val hanging = if (prefs.showHangingPieces && visible) {
            TacticalScanner.findHangingOpponentSquares(boardTracker.getCurrentBoard())
        } else {
            emptySet()
        }
        arrowOverlay.updateState(
            boardRect = prefs.boardRect(),
            isFlipped = prefs.isBoardFlipped,
            arrowOpacity = prefs.arrowOpacity,
            showMaia1 = prefs.showMaia1 && visible,
            showMaia2 = prefs.showMaia2 && visible,
            showStockfish = prefs.showStockfish && visible,
            showEvalTags = prefs.showEvalTags && visible,
            showEvalBar = prefs.showEvalBar && !isPaused.get(),
            showThreatArrow = prefs.showThreatArrow && visible,
            showHangingPieces = prefs.showHangingPieces && visible,
            stealthDotMode = prefs.stealthDotMode,
            hangingSquares = hanging,
            analysisResult = engineCoordinator.analysisResult.value
        )
    }

    private fun openCalibrationOverlay() {
        isCalibrating.set(true)
        captureManager.setPaused(true)
        engineCoordinator.clearAnalysis()
        calibrationOverlay.show(currentPrefs.boardRect(), currentPrefs.isBoardFlipped)
    }

    private fun handleCalibrationConfirmed(rect: Rect, flipped: Boolean) {
        isCalibrating.set(false)
        boardSight.reset()
        serviceScope.launch {
            prefsRepo.saveBoardCalibration(rect, flipped)
            captureManager.updateBoardRect(rect)
            captureManager.setPaused(isPaused.get())
            captureCleanBaselineAndAnalyze()
        }
    }

    private fun handleCalibrationCancelled() {
        isCalibrating.set(false)
        captureManager.setPaused(isPaused.get())
    }

    // --- FloatingBubbleCallbacks ---

    override fun onToggleMyTurnOnly() {
        myTurnOnly = !myTurnOnly
        renderArrowOverlay()
        showToast(if (myTurnOnly) "My Turn Only: ON" else "My Turn Only: OFF")
    }

    override fun onTogglePause() {
        val nextPaused = !isPaused.get()
        isPaused.set(nextPaused)
        captureManager.setPaused(nextPaused)
        if (nextPaused) engineCoordinator.clearAnalysis()
        else captureCleanBaselineAndAnalyze()
        promoteToForeground(paused = nextPaused)
        controlBubble.updateState(currentPrefs, nextPaused, boardTracker.getCurrentBoard().sideToMove)
        renderArrowOverlay()
    }

    override fun onAutoDetectBoard() {
        serviceScope.launch {
            val detected = captureAndAutoDetectClean()
            if (detected != null) {
                boardSight.reset()
                prefsRepo.saveBoardCalibration(detected, currentPrefs.isBoardFlipped)
                captureManager.updateBoardRect(detected)
                showToast("Board auto-detected & locked!")
                captureCleanBaselineAndAnalyze()
            } else {
                showToast("Auto-detect missed — opening manual grid")
                openCalibrationOverlay()
            }
        }
    }

    override fun onSpeedPresetSelected(preset: SpeedPreset) {
        serviceScope.launch {
            prefsRepo.setSpeedPreset(preset)
            applySpeedPresetToPipeline(preset)
            showToast("Speed Mode: ${preset.shortLabel}")
        }
    }

    override fun onFlipBoard() {
        serviceScope.launch {
            prefsRepo.setBoardFlipped(!currentPrefs.isBoardFlipped)
            boardSight.reset()
            captureCleanBaselineAndAnalyze()
        }
    }

    override fun onSwitchTurn() {
        val synced = boardTracker.switchActiveTurn()
        controlBubble.updateState(currentPrefs, isPaused.get(), synced.board.sideToMove)
        if (!isPaused.get()) {
            engineCoordinator.analyzePosition(synced.board, synced.history, currentPrefs)
        }
    }

    override fun onForceSyncFen() {
        captureCleanBaselineAndAnalyze()
        showToast("Board re-synced cleanly")
    }

    override fun onEloChanged(elo1: Int, elo2: Int) {
        serviceScope.launch { prefsRepo.setMaiaElos(elo1, elo2) }
    }

    override fun onArrowVisibilityChanged(
        showMaia1: Boolean,
        showMaia2: Boolean,
        showStockfish: Boolean,
        showEvalBar: Boolean,
        showThreatArrow: Boolean,
        showHangingPieces: Boolean,
        stealthDotMode: Boolean
    ) {
        serviceScope.launch {
            prefsRepo.setArrowVisibility(
                showMaia1 = showMaia1,
                showMaia2 = showMaia2,
                showStockfish = showStockfish,
                showEvalBar = showEvalBar,
                showThreatArrow = showThreatArrow,
                showHangingPieces = showHangingPieces,
                stealthDotMode = stealthDotMode
            )
        }
    }

    override fun onCopyPgn() {
        val pgn = gameReview.exportPgn()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("MaiaOverlay PGN", pgn))
        showToast("PGN copied (${gameReview.getUciMoves().size} plies)")
    }

    override fun onShowReviewSummary() {
        val s = gameReview.summary()
        showToast(
            "Accuracy: ${s.estimatedAccuracyPct}% | Best:${s.best} Good:${s.good} " +
                "Inacc:${s.inaccuracy} Mist:${s.mistake} Blun:${s.blunder}"
        )
    }

    override fun onRecalibrate() = openCalibrationOverlay()

    override fun onResetGame() {
        val reset = boardTracker.reset()
        gameReview.reset()
        boardSight.reset()
        moveListOcrSync.reset()
        ChessMoveAccessibilityService.clearSnapshot()
        lastA11ySyncMs = 0L
        lastA11ySan = ""
        a11yBoardsByPly.clear()
        a11yBoardsByPly.add(com.maiaoverlay.chess.ChessBoard.startingPosition())
        a11yMovesUci.clear()
        midGameScrollHintShown = false
        lastMoveTimestampMs = 0L
        captureCleanBaselineAndAnalyze()
        controlBubble.updateState(currentPrefs, isPaused.get(), reset.board.sideToMove, opening = null)
        showToast("Game reset to starting position")
    }

    override fun onStopOverlay() = stopOverlayService()

    private fun promoteToForeground(paused: Boolean) {
        ensureNotificationChannel()
        val notification = buildNotification(paused)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
        )
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, OverlayForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chess)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(if (paused) getString(R.string.notification_paused) else getString(R.string.notification_text))
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop Overlay", stopIntent)
            .build()
    }

    private fun extractProjectionData(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

    private fun stopOverlayService() {
        if (!isCleaningUp.compareAndSet(false, true)) return
        _isRunning.value = false
        ocrLoopJob?.cancel()
        baselineRefreshJob?.cancel()
        blunderAlertClearJob?.cancel()
        captureManager.close()
        calibrationOverlay.dismiss()
        controlBubble.detach()
        arrowOverlay.detach()
        engineCoordinator.close()
        moveListOcrSync.close()
        pieceClassifier.close()
        lastCroppedFrameCopy?.let { if (!it.isRecycled) it.recycle() }
        lastCroppedFrameCopy = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun showToast(msg: String) {
        Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        if (isCleaningUp.compareAndSet(false, true)) {
            _isRunning.value = false
            baselineRefreshJob?.cancel()
            blunderAlertClearJob?.cancel()
            captureManager.close()
            calibrationOverlay.dismiss()
            controlBubble.detach()
            arrowOverlay.detach()
            engineCoordinator.close()
            moveListOcrSync.close()
        pieceClassifier.close()
            lastCroppedFrameCopy?.let { if (!it.isRecycled) it.recycle() }
            lastCroppedFrameCopy = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "OverlayFgService"
        private const val CHANNEL_ID = "maia_overlay_channel"
        private const val NOTIFICATION_ID = 3041
        const val ACTION_START = "com.maiaoverlay.action.START"
        const val ACTION_STOP = "com.maiaoverlay.action.STOP"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context, resultCode: Int, data: Intent) {
            context.startForegroundService(Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            })
        }

        fun stop(context: Context) {
            context.startService(Intent(context, OverlayForegroundService::class.java).apply { action = ACTION_STOP })
        }
    }
}
