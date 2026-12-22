package com.maiaoverlay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.maiaoverlay.MainActivity
import com.maiaoverlay.R
import com.maiaoverlay.assets.ModelManager
import com.maiaoverlay.capture.ScreenCaptureManager
import com.maiaoverlay.data.OverlayPreferences
import com.maiaoverlay.data.PreferencesRepository
import com.maiaoverlay.engine.AnalysisResult
import com.maiaoverlay.engine.EngineCoordinator
import com.maiaoverlay.overlay.ArrowOverlayView
import com.maiaoverlay.overlay.BoardCalibrationOverlay
import com.maiaoverlay.overlay.FloatingBubbleCallbacks
import com.maiaoverlay.overlay.FloatingControlBubble
import com.maiaoverlay.vision.BoardAutoDetector
import com.maiaoverlay.vision.BoardStateTracker
import com.maiaoverlay.vision.BoardUpdateResult
import com.maiaoverlay.vision.OnnxPieceClassifier
import com.maiaoverlay.vision.ZeroModelVisionTracker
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
 * Foreground service (`foregroundServiceType="mediaProjection"`) orchestrating:
 * - Stabilized Hybrid Vision (ZeroModel occupancy tracker with overlay-arrow exclusion + optional ONNX)
 * - 2-stage Auto-Detect Board + Portrait/Landscape automatic rotation recovery
 * - Hybrid Cloud + Offline EngineCoordinator (Maia-3 + Cloud/Local Stockfish)
 * - Smooth Animated ArrowOverlayView + Draggable FloatingControlBubble
 */
class OverlayForegroundService : Service(), FloatingBubbleCallbacks {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var modelManager: ModelManager
    private lateinit var pieceClassifier: OnnxPieceClassifier
    private lateinit var zeroModelVision: ZeroModelVisionTracker
    private lateinit var boardTracker: BoardStateTracker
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

    override fun onCreate() {
        super.onCreate()
        prefsRepo = PreferencesRepository(applicationContext)
        modelManager = ModelManager(applicationContext)
        pieceClassifier = OnnxPieceClassifier()
        zeroModelVision = ZeroModelVisionTracker()
        boardTracker = BoardStateTracker()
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
                    Log.e(TAG, "Missing MediaProjection resultCode or data Intent")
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
                arrowOverlay.visibility = android.view.View.INVISIBLE
                delay(120L)
                val detected = detectBoardOnScreen()
                arrowOverlay.visibility = android.view.View.VISIBLE
                if (detected != null) {
                    prefsRepo.saveBoardCalibration(detected, currentPrefs.isBoardFlipped)
                    captureManager.updateBoardRect(detected)
                    zeroModelVision.reset()
                    showToast("Board auto-aligned after rotation")
                }
            }
        }
    }

    private fun startPipeline(resultCode: Int, dataIntent: Intent) {
        serviceScope.launch {
            currentPrefs = prefsRepo.preferencesFlow.first()

            arrowOverlay.attach()
            controlBubble.attach(
                prefs = currentPrefs,
                paused = isPaused.get(),
                turn = boardTracker.getCurrentBoard().sideToMove,
                analysis = engineCoordinator.analysisResult.value
            )

            val classifierReady = withContext(Dispatchers.IO) {
                modelManager.refreshStatus()
                modelManager.getPieceClassifierFile()?.let { pieceClassifier.loadModel(it) } ?: false
            }
            val (maiaReady, sfReady) = engineCoordinator.initializeEngines()
            Log.i(
                TAG,
                "Pipeline v2.1 ready: onnxClassifier=$classifierReady, maia3=$maiaReady, localSf=$sfReady"
            )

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

            if (!currentPrefs.isCalibrated) {
                openCalibrationOverlay()
            } else {
                engineCoordinator.analyzePosition(
                    board = boardTracker.getCurrentBoard(),
                    history = boardTracker.getRecentHistory(),
                    prefs = currentPrefs
                )
            }
        }
    }

    private fun observePreferencesAndAnalysis() {
        serviceScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val reanalyzeNeeded = prefs.maiaElo1 != currentPrefs.maiaElo1 ||
                    prefs.maiaElo2 != currentPrefs.maiaElo2 ||
                    prefs.engineMode != currentPrefs.engineMode
                val intervalChanged = prefs.pollingIntervalMs != currentPrefs.pollingIntervalMs
                currentPrefs = prefs

                if (intervalChanged) {
                    captureManager.updatePollingInterval(prefs.pollingIntervalMs.toLong())
                }

                renderArrowOverlay()
                controlBubble.updateState(
                    prefs = prefs,
                    paused = isPaused.get(),
                    turn = boardTracker.getCurrentBoard().sideToMove,
                    analysis = engineCoordinator.analysisResult.value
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
                updateIgnoredArrowSquares(result)
                renderArrowOverlay()
                controlBubble.updateState(
                    prefs = currentPrefs,
                    paused = isPaused.get(),
                    turn = boardTracker.getCurrentBoard().sideToMove,
                    analysis = result
                )
            }
        }
    }

    /**
     * Excludes squares currently covered by our own drawn arrows from false occupancy flips.
     */
    private fun updateIgnoredArrowSquares(result: AnalysisResult) {
        val ignored = HashSet<Int>(8)
        result.maia1?.move?.let { ignored.add(it.from.index); ignored.add(it.to.index) }
        result.maia2?.move?.let { ignored.add(it.from.index); ignored.add(it.to.index) }
        result.stockfish?.move?.let { ignored.add(it.from.index); ignored.add(it.to.index) }
        result.threatMove?.let { ignored.add(it.from.index); ignored.add(it.to.index) }
        zeroModelVision.setIgnoredOverlaySquares(ignored)
    }

    private suspend fun handleStableBoardFrame(croppedBoard: Bitmap) {
        try {
            if (isPaused.get() || isCalibrating.get()) return

            val prevCopy = lastCroppedFrameCopy
            lastCroppedFrameCopy = croppedBoard.copy(Bitmap.Config.ARGB_8888, false)
            prevCopy?.let { if (!it.isRecycled) it.recycle() }

            val update: BoardUpdateResult = if (pieceClassifier.isReady) {
                val visualMatrix = pieceClassifier.recognizeBoard(croppedBoard) ?: return
                boardTracker.processDetectedMatrix(visualMatrix, currentPrefs.isBoardFlipped)
            } else {
                val detectedMoves = zeroModelVision.detectLegalMoveFromDiff(
                    boardBitmap = croppedBoard,
                    currentBoard = boardTracker.getCurrentBoard(),
                    isFlipped = currentPrefs.isBoardFlipped
                )
                if (detectedMoves != null) {
                    boardTracker.applyVerifiedMoves(detectedMoves)
                } else {
                    BoardUpdateResult.Unchanged
                }
            }

            when (update) {
                is BoardUpdateResult.Transitioned -> {
                    Log.d(TAG, "Confirmed legal move: ${update.appliedMoves.joinToString { it.toUci() }}")
                    controlBubble.updateState(currentPrefs, isPaused.get(), update.board.sideToMove)
                    engineCoordinator.analyzePosition(update.board, update.history, currentPrefs)
                }

                is BoardUpdateResult.ResetToStart -> {
                    zeroModelVision.learnTemplates(croppedBoard, update.board, currentPrefs.isBoardFlipped)
                    controlBubble.updateState(currentPrefs, isPaused.get(), update.board.sideToMove)
                    engineCoordinator.analyzePosition(update.board, update.history, currentPrefs)
                }

                is BoardUpdateResult.ForceSynced -> {
                    zeroModelVision.learnTemplates(croppedBoard, update.board, currentPrefs.isBoardFlipped)
                    controlBubble.updateState(currentPrefs, isPaused.get(), update.board.sideToMove)
                    engineCoordinator.analyzePosition(update.board, update.history, currentPrefs)
                }

                BoardUpdateResult.Unchanged -> Unit
                is BoardUpdateResult.RejectedNoise -> {
                    Log.v(TAG, "Rejected noisy frame: ${update.reason}")
                }
            }
        } finally {
            if (!croppedBoard.isRecycled) {
                croppedBoard.recycle()
            }
        }
    }

    private suspend fun detectBoardOnScreen(): Rect? = withContext(Dispatchers.Default) {
        val full = captureManager.captureFullScreenBitmap() ?: return@withContext null
        try {
            BoardAutoDetector.detectBoardRect(full)
        } finally {
            if (!full.isRecycled) full.recycle()
        }
    }

    private fun runAutoDetectForCalibration(onResult: (Rect?) -> Unit) {
        serviceScope.launch {
            calibrationOverlay.setVisibleForCapture(false)
            delay(180L)
            val detected = detectBoardOnScreen()
            calibrationOverlay.setVisibleForCapture(true)
            if (detected != null) {
                showToast("Board snapped! Adjust if needed & tap Lock")
            } else {
                showToast("Board not found — drag corners manually")
            }
            onResult(detected)
        }
    }

    private fun renderArrowOverlay() {
        val prefs = currentPrefs
        arrowOverlay.updateState(
            boardRect = prefs.boardRect(),
            isFlipped = prefs.isBoardFlipped,
            arrowOpacity = prefs.arrowOpacity,
            showMaia1 = prefs.showMaia1 && !isPaused.get(),
            showMaia2 = prefs.showMaia2 && !isPaused.get(),
            showStockfish = prefs.showStockfish && !isPaused.get(),
            showEvalTags = prefs.showEvalTags,
            showEvalBar = prefs.showEvalBar && !isPaused.get(),
            showThreatArrow = prefs.showThreatArrow && !isPaused.get(),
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
        zeroModelVision.reset()
        serviceScope.launch {
            prefsRepo.saveBoardCalibration(rect, flipped)
            captureManager.updateBoardRect(rect)
            captureManager.setPaused(isPaused.get())
            if (!isPaused.get()) {
                captureManager.requestImmediateFrame()
                engineCoordinator.analyzePosition(
                    board = boardTracker.getCurrentBoard(),
                    history = boardTracker.getRecentHistory(),
                    prefs = currentPrefs
                )
            }
        }
    }

    private fun handleCalibrationCancelled() {
        isCalibrating.set(false)
        captureManager.setPaused(isPaused.get())
    }

    // --- FloatingBubbleCallbacks ---

    override fun onTogglePause() {
        val nextPaused = !isPaused.get()
        isPaused.set(nextPaused)
        captureManager.setPaused(nextPaused)
        if (nextPaused) {
            engineCoordinator.clearAnalysis()
        } else {
            captureManager.requestImmediateFrame()
        }
        promoteToForeground(paused = nextPaused)
        controlBubble.updateState(currentPrefs, nextPaused, boardTracker.getCurrentBoard().sideToMove)
        renderArrowOverlay()
    }

    override fun onAutoDetectBoard() {
        serviceScope.launch {
            arrowOverlay.visibility = android.view.View.INVISIBLE
            delay(160L)
            val detected = detectBoardOnScreen()
            arrowOverlay.visibility = android.view.View.VISIBLE

            if (detected != null) {
                zeroModelVision.reset()
                prefsRepo.saveBoardCalibration(detected, currentPrefs.isBoardFlipped)
                captureManager.updateBoardRect(detected)
                showToast("Board auto-detected & locked!")
                engineCoordinator.analyzePosition(
                    board = boardTracker.getCurrentBoard(),
                    history = boardTracker.getRecentHistory(),
                    prefs = currentPrefs
                )
            } else {
                showToast("Auto-detect couldn't find board — opening manual grid")
                openCalibrationOverlay()
            }
        }
    }

    override fun onFlipBoard() {
        serviceScope.launch {
            val nextFlipped = !currentPrefs.isBoardFlipped
            zeroModelVision.reset()
            prefsRepo.setBoardFlipped(nextFlipped)
            captureManager.resetDebounceState()
            captureManager.requestImmediateFrame()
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
        serviceScope.launch {
            val frame = lastCroppedFrameCopy
            if (frame == null || frame.isRecycled) {
                captureManager.requestImmediateFrame()
                showToast("Capturing board frame — tap Sync FEN again")
                return@launch
            }

            val result = withContext(Dispatchers.Default) {
                if (pieceClassifier.isReady) {
                    val mat = pieceClassifier.recognizeBoard(frame)
                    if (mat != null) {
                        boardTracker.forceSyncFromMatrix(mat, currentPrefs.isBoardFlipped, boardTracker.getCurrentBoard().sideToMove)
                    } else {
                        BoardUpdateResult.RejectedNoise("Classifier returned empty grid")
                    }
                } else {
                    val mat = zeroModelVision.recognizeWithTemplates(frame, currentPrefs.isBoardFlipped)
                    if (mat != null) {
                        boardTracker.forceSyncFromMatrix(mat, currentPrefs.isBoardFlipped, boardTracker.getCurrentBoard().sideToMove)
                    } else {
                        zeroModelVision.learnTemplates(frame, boardTracker.getCurrentBoard(), currentPrefs.isBoardFlipped)
                        BoardUpdateResult.ForceSynced(boardTracker.getCurrentBoard(), boardTracker.getRecentHistory())
                    }
                }
            }

            when (result) {
                is BoardUpdateResult.ForceSynced -> {
                    showToast("Board synced (${result.board.sideToMove.name.lowercase()} to move)")
                    controlBubble.updateState(currentPrefs, isPaused.get(), result.board.sideToMove)
                    if (!isPaused.get()) {
                        engineCoordinator.analyzePosition(result.board, result.history, currentPrefs)
                    }
                }

                is BoardUpdateResult.RejectedNoise -> {
                    showToast("Sync note: ${result.reason}")
                }

                else -> Unit
            }
        }
    }

    override fun onEloChanged(elo1: Int, elo2: Int) {
        serviceScope.launch {
            prefsRepo.setMaiaElos(elo1, elo2)
        }
    }

    override fun onArrowVisibilityChanged(
        showMaia1: Boolean,
        showMaia2: Boolean,
        showStockfish: Boolean,
        showEvalBar: Boolean,
        showThreatArrow: Boolean
    ) {
        serviceScope.launch {
            prefsRepo.setArrowVisibility(
                showMaia1 = showMaia1,
                showMaia2 = showMaia2,
                showStockfish = showStockfish,
                showEvalBar = showEvalBar,
                showThreatArrow = showThreatArrow
            )
        }
    }

    override fun onRecalibrate() {
        openCalibrationOverlay()
    }

    override fun onResetGame() {
        val reset = boardTracker.reset()
        zeroModelVision.reset()
        captureManager.resetDebounceState()
        captureManager.requestImmediateFrame()
        controlBubble.updateState(currentPrefs, isPaused.get(), reset.board.sideToMove)
        if (!isPaused.get()) {
            engineCoordinator.analyzePosition(reset.board, reset.history, currentPrefs)
        }
        showToast("Game state reset to starting position")
    }

    override fun onStopOverlay() {
        stopOverlayService()
    }

    // --- Foreground Notification & Lifecycle ---

    private fun promoteToForeground(paused: Boolean) {
        ensureNotificationChannel()
        val notification = buildNotification(paused)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chess)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(
                if (paused) getString(R.string.notification_paused)
                else getString(R.string.notification_text)
            )
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop Overlay", stopIntent)
            .build()
    }

    private fun extractProjectionData(intent: Intent): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }
    }

    private fun stopOverlayService() {
        _isRunning.value = false
        captureManager.close()
        calibrationOverlay.dismiss()
        controlBubble.detach()
        arrowOverlay.detach()
        engineCoordinator.close()
        pieceClassifier.close()
        lastCroppedFrameCopy?.let { if (!it.isRecycled) it.recycle() }
        lastCroppedFrameCopy = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun showToast(msg: String) {
        Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        _isRunning.value = false
        captureManager.close()
        calibrationOverlay.dismiss()
        controlBubble.detach()
        arrowOverlay.detach()
        engineCoordinator.close()
        pieceClassifier.close()
        lastCroppedFrameCopy?.let { if (!it.isRecycled) it.recycle() }
        lastCroppedFrameCopy = null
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
            val intent = Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
