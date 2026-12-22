package com.maiaoverlay

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.maiaoverlay.assets.AssetEntryStatus
import com.maiaoverlay.assets.ModelManager
import com.maiaoverlay.assets.ModelType
import com.maiaoverlay.data.EngineMode
import com.maiaoverlay.data.OverlayPreferences
import com.maiaoverlay.data.PreferencesRepository
import com.maiaoverlay.data.SpeedPreset
import com.maiaoverlay.service.ChessMoveAccessibilityService
import com.maiaoverlay.service.OverlayForegroundService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var modelManager: ModelManager

    private val hasOverlayPermission = mutableStateOf(false)
    private val hasNotificationPermission = mutableStateOf(true)
    private val downloadProgress = mutableFloatStateOf(-1f)

    private var pendingImportType: ModelType = ModelType.MAIA3

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshPermissions()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissions()
    }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            OverlayForegroundService.start(this, result.resultCode, result.data!!)
            moveTaskToBack(true)
        } else {
            Toast.makeText(this, "Screen capture permission is required for overlay", Toast.LENGTH_SHORT).show()
        }
    }

    private val modelImportLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val res = modelManager.importModelFromUri(uri, pendingImportType)
            val msg = if (res.isSuccess) {
                "Imported ${pendingImportType.displayName}"
            } else {
                "Import failed: ${res.exceptionOrNull()?.message}"
            }
            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefsRepo = PreferencesRepository(applicationContext)
        modelManager = ModelManager(applicationContext)
        modelManager.refreshStatus()
        refreshPermissions()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF34D399),
                    secondary = Color(0xFFFB923C),
                    tertiary = Color(0xFF60A5FA),
                    background = Color(0xFF080E1A),
                    surface = Color(0xFF10192B),
                    onBackground = Color(0xFFF8FAFC),
                    onSurface = Color(0xFFF1F5F9)
                )
            ) {
                val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(
                    initialValue = OverlayPreferences()
                )
                val modelStatus by modelManager.status.collectAsStateWithLifecycle()
                val isServiceRunning by OverlayForegroundService.isRunning.collectAsStateWithLifecycle()
                val isA11yConnected by ChessMoveAccessibilityService.isConnected.collectAsStateWithLifecycle()

                MainDashboardScreen(
                    prefs = prefs,
                    hasOverlayPermission = hasOverlayPermission.value,
                    hasNotificationPermission = hasNotificationPermission.value,
                    hasAccessibilityPermission = isA11yConnected,
                    isServiceRunning = isServiceRunning,
                    maiaStatus = modelStatus.maia3,
                    classifierStatus = modelStatus.pieceClassifier,
                    stockfishStatus = modelStatus.stockfish,
                    downloadProgress = downloadProgress.floatValue,
                    onRequestOverlayPermission = ::requestOverlayPermission,
                    onRequestNotificationPermission = ::requestNotificationPermission,
                    onRequestAccessibilityPermission = ::openAccessibilitySettings,
                    onImportModel = ::launchModelPicker,
                    onDownloadModel = ::downloadModelFromUrl,
                    onSavePrefs = { block -> lifecycleScope.launch { block(prefsRepo) } },
                    onStartOverlay = ::requestMediaProjectionAndStart,
                    onStopOverlay = { OverlayForegroundService.stop(this) },
                    onOpenWebChess = { url -> WebChessActivity.launch(this, url) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        modelManager.refreshStatus()
    }

    private fun refreshPermissions() {
        hasOverlayPermission.value = Settings.canDrawOverlays(this)
        hasNotificationPermission.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlayPermissionLauncher.launch(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Open Android Settings > Accessibility > MaiaOverlay Move Reader", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchModelPicker(type: ModelType) {
        pendingImportType = type
        modelImportLauncher.launch(arrayOf("application/octet-stream", "*/*"))
    }

    private fun downloadModelFromUrl(url: String, type: ModelType) {
        if (url.isBlank()) {
            Toast.makeText(this, "Enter a valid model URL first", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            downloadProgress.floatValue = 0f
            val result = modelManager.downloadModelFromUrl(url, type) { p ->
                downloadProgress.floatValue = p
            }
            downloadProgress.floatValue = -1f
            val msg = if (result.isSuccess) {
                "Downloaded ${type.displayName}"
            } else {
                "Download failed: ${result.exceptionOrNull()?.message}"
            }
            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
        }
    }

    private fun requestMediaProjectionAndStart() {
        refreshPermissions()
        if (!hasOverlayPermission.value) {
            Toast.makeText(this, "Grant 'Display over other apps' permission first", Toast.LENGTH_SHORT).show()
            requestOverlayPermission()
            return
        }
        if (!hasNotificationPermission.value && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission()
            return
        }
        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainDashboardScreen(
    prefs: OverlayPreferences,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasAccessibilityPermission: Boolean,
    isServiceRunning: Boolean,
    maiaStatus: AssetEntryStatus,
    classifierStatus: AssetEntryStatus,
    stockfishStatus: AssetEntryStatus,
    downloadProgress: Float,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestAccessibilityPermission: () -> Unit,
    onImportModel: (ModelType) -> Unit,
    onDownloadModel: (String, ModelType) -> Unit,
    onSavePrefs: (suspend (PreferencesRepository) -> Unit) -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenWebChess: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showUrlDownloader by remember { mutableStateOf(false) }
    var maiaUrlInput by remember(prefs.maiaModelDownloadUrl) { mutableStateOf(prefs.maiaModelDownloadUrl) }
    var classifierUrlInput by remember(prefs.classifierModelDownloadUrl) { mutableStateOf(prefs.classifierModelDownloadUrl) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MaiaOverlay v12.1", fontWeight = FontWeight.Bold, fontSize = 21.sp, letterSpacing = (-0.2).sp)
                        Text(
                            "Direct-FEN WebView Mode • Accessibility • BoardSight Analyzer",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Primary Launch / Stop Action
            Button(
                onClick = if (isServiceRunning) onStopOverlay else onStartOverlay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isServiceRunning) Color(0xFFDC2626) else Color(0xFF16A34A)
                )
            ) {
                Text(
                    text = if (isServiceRunning) "Stop Floating Overlay" else "Start Floating Overlay",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }


            // 1B. Built-in Direct-FEN WebView Mode (100% Zero-Error, Zero-OCR!)
            SectionCard("Direct-FEN Web Mode (Recommended • Zero-Error)") {
                Text(
                    "Play Chess.com or Lichess right inside MaiaOverlay — reads exact 64-square DOM FEN in <5ms with zero OCR errors and instant mid-game sync.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenWebChess(WebChessActivity.URL_CHESS_COM) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                    ) {
                        Text("Chess.com Web", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onOpenWebChess(WebChessActivity.URL_LICHESS) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
                    ) {
                        Text("Lichess Web", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            // 2. Permissions Card
            SectionCard("Permissions") {
                PermissionRow(
                    title = "Display Over Other Apps",
                    granted = hasOverlayPermission,
                    actionText = "Grant",
                    onClick = onRequestOverlayPermission
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "Foreground Notification (Android 13+)",
                    granted = hasNotificationPermission,
                    actionText = "Allow",
                    onClick = onRequestNotificationPermission
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "Direct Move Reader (Accessibility — Chess.com / Lichess)",
                    granted = hasAccessibilityPermission,
                    actionText = "Enable",
                    onClick = onRequestAccessibilityPermission
                )
            }

            // 3. Hybrid Engine Mode Card
            SectionCard("Analysis Mode (Cloud + Offline)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EngineMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.engineMode == mode,
                            onClick = { onSavePrefs { it.setEngineMode(mode) } },
                            label = {
                                Text(
                                    text = when (mode) {
                                        EngineMode.AUTO -> "Auto Hybrid"
                                        EngineMode.CLOUD_FIRST -> "Cloud First"
                                        EngineMode.OFFLINE_ONLY -> "Offline Only"
                                    },
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "When online, Stockfish uses Lichess Cloud Eval / Stockfish.online for instant depth and falls back to local libstockfish.so offline. Maia-3 always runs fast locally.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            // 4. Game Speed Preset (Auto Bullet / Blitz / Rapid)
            SectionCard("Game Speed Mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeedPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = prefs.speedPreset == preset,
                            onClick = { onSavePrefs { it.setSpeedPreset(preset) } },
                            label = {
                                Text(
                                    text = preset.shortLabel,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when (prefs.speedPreset) {
                        SpeedPreset.AUTO -> "Auto detects game pace from move speed and switches between Bullet, Blitz, and Rapid timing."
                        SpeedPreset.BULLET -> "Bullet (1–2m): 150ms polling, ultra-fast engine response for instant lines."
                        SpeedPreset.BLITZ -> "Blitz (3–5m): 220ms polling, balanced speed and tactical depth."
                        SpeedPreset.RAPID -> "Rapid (10m+): 380ms polling, deeper Stockfish search for accuracy."
                    },
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            // 5. Model & Vision Assets Card
            SectionCard("Models, Vision & Engines") {
                AssetStatusRow(
                    entry = maiaStatus,
                    accent = Color(0xFF22C55E),
                    actionLabel = "Import .onnx",
                    onAction = { onImportModel(ModelType.MAIA3) }
                )
                Spacer(Modifier.height(10.dp))
                AssetStatusRow(
                    entry = classifierStatus.copy(
                        note = if (classifierStatus.isPresent) {
                            classifierStatus.note
                        } else {
                            "Built-in Clean-Baseline Zero-Model Vision ACTIVE (no .onnx needed)"
                        }
                    ),
                    accent = Color(0xFFF97316),
                    forceReadyDot = true,
                    actionLabel = "Import .onnx",
                    onAction = { onImportModel(ModelType.PIECE_CLASSIFIER) }
                )
                Spacer(Modifier.height(10.dp))
                AssetStatusRow(
                    entry = stockfishStatus,
                    accent = Color(0xFF3B82F6),
                    actionLabel = null,
                    onAction = null
                )

                if (downloadProgress >= 0f) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showUrlDownloader = !showUrlDownloader },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showUrlDownloader) "Hide URL Downloader" else "Download ONNX from Custom URL")
                }

                if (showUrlDownloader) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = maiaUrlInput,
                        onValueChange = { maiaUrlInput = it },
                        label = { Text("Maia-3 ONNX URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            onSavePrefs { it.setDownloadUrls(maiaUrlInput, classifierUrlInput) }
                            onDownloadModel(maiaUrlInput, ModelType.MAIA3)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Download Maia-3 Model") }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = classifierUrlInput,
                        onValueChange = { classifierUrlInput = it },
                        label = { Text("Piece Classifier ONNX URL (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            onSavePrefs { it.setDownloadUrls(maiaUrlInput, classifierUrlInput) }
                            onDownloadModel(classifierUrlInput, ModelType.PIECE_CLASSIFIER)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Download Piece Classifier") }
                }
            }

            // 6. Engine Configuration Card
            SectionCard("Engine Configuration") {
                EloSliderRow(
                    label = "Maia-3 ELO 1 (Green Arrow)",
                    elo = prefs.maiaElo1,
                    color = Color(0xFF22C55E),
                    onValueChange = { newElo ->
                        onSavePrefs { it.setMaiaElos(newElo, prefs.maiaElo2) }
                    }
                )
                Spacer(Modifier.height(8.dp))
                EloSliderRow(
                    label = "Maia-3 ELO 2 (Orange Arrow)",
                    elo = prefs.maiaElo2,
                    color = Color(0xFFF97316),
                    onValueChange = { newElo ->
                        onSavePrefs { it.setMaiaElos(prefs.maiaElo1, newElo) }
                    }
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (prefs.useStockfishMoveTime) {
                            "Offline Stockfish Movetime: ${prefs.stockfishMoveTimeMs} ms"
                        } else {
                            "Offline Stockfish Depth: ${prefs.stockfishDepth}"
                        },
                        color = Color(0xFF3B82F6),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    OutlinedButton(
                        onClick = {
                            onSavePrefs {
                                it.setStockfishConfig(
                                    depth = prefs.stockfishDepth,
                                    moveTimeMs = prefs.stockfishMoveTimeMs,
                                    useMoveTime = !prefs.useStockfishMoveTime
                                )
                            }
                        }
                    ) {
                        Text(if (prefs.useStockfishMoveTime) "Switch to Depth" else "Switch to Time", fontSize = 12.sp)
                    }
                }

                if (prefs.useStockfishMoveTime) {
                    Slider(
                        value = prefs.stockfishMoveTimeMs.toFloat(),
                        onValueChange = { v ->
                            val snapped = ((v / 50f).toInt() * 50).coerceIn(100, 3000)
                            onSavePrefs { it.setStockfishConfig(prefs.stockfishDepth, snapped, true) }
                        },
                        valueRange = 100f..3000f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF3B82F6),
                            activeTrackColor = Color(0xFF3B82F6)
                        )
                    )
                } else {
                    Slider(
                        value = prefs.stockfishDepth.toFloat(),
                        onValueChange = { v ->
                            onSavePrefs { it.setStockfishConfig(v.toInt(), prefs.stockfishMoveTimeMs, false) }
                        },
                        valueRange = 6f..22f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF3B82F6),
                            activeTrackColor = Color(0xFF3B82F6)
                        )
                    )
                }
            }

            // 7. Overlay & Visuals Card
            SectionCard("Overlay & Tactical Visuals") {
                Text(
                    "Capture Polling Interval: ${prefs.pollingIntervalMs} ms",
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1)
                )
                Slider(
                    value = prefs.pollingIntervalMs.toFloat(),
                    onValueChange = { v ->
                        val snapped = ((v / 30f).toInt() * 30).coerceIn(120, 1200)
                        scope.launch { onSavePrefs { it.setPollingIntervalMs(snapped) } }
                    },
                    valueRange = 120f..1200f
                )

                Text(
                    "Arrow Opacity: ${(prefs.arrowOpacity * 100).toInt()}%",
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1)
                )
                Slider(
                    value = prefs.arrowOpacity,
                    onValueChange = { v -> onSavePrefs { it.setArrowOpacity(v) } },
                    valueRange = 0.25f..1.0f
                )

                ToggleRow("Show Maia ELO 1 Arrow (Green)", prefs.showMaia1) { checked ->
                    onSavePrefs { it.setArrowVisibility(showMaia1 = checked) }
                }
                ToggleRow("Show Maia ELO 2 Arrow (Orange)", prefs.showMaia2) { checked ->
                    onSavePrefs { it.setArrowVisibility(showMaia2 = checked) }
                }
                ToggleRow("Show Stockfish Arrow (Blue)", prefs.showStockfish) { checked ->
                    onSavePrefs { it.setArrowVisibility(showStockfish = checked) }
                }
                ToggleRow("Show Live Evaluation Bar", prefs.showEvalBar) { checked ->
                    onSavePrefs { it.setArrowVisibility(showEvalBar = checked) }
                }
                ToggleRow("Show Opponent Threat Arrow (Red Dashed)", prefs.showThreatArrow) { checked ->
                    onSavePrefs { it.setArrowVisibility(showThreatArrow = checked) }
                }
                ToggleRow("Highlight Hanging / Unprotected Pieces", prefs.showHangingPieces) { checked ->
                    onSavePrefs { it.setArrowVisibility(showHangingPieces = checked) }
                }
                ToggleRow("Stealth Mini-Dot Mode (Hide Arrows)", prefs.stealthDotMode) { checked ->
                    onSavePrefs { it.setArrowVisibility(stealthDotMode = checked) }
                }
                ToggleRow("Blunder Guard Haptic Vibration", prefs.blunderVibrationEnabled) { checked ->
                    onSavePrefs { it.setArrowVisibility(blunderVibrationEnabled = checked) }
                }
                ToggleRow("Show Probability / Eval Tags", prefs.showEvalTags) { checked ->
                    onSavePrefs { it.setArrowVisibility(showEvalTags = checked) }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF22314E)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF10192B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    actionText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (granted) Color(0xFF22C55E) else Color(0xFFEF4444))
            )
            Spacer(Modifier.width(10.dp))
            Text(title, fontSize = 14.sp, color = Color.White)
        }
        if (granted) {
            Text("Granted", fontSize = 12.sp, color = Color(0xFF22C55E), fontWeight = FontWeight.SemiBold)
        } else {
            OutlinedButton(onClick = onClick) {
                Text(actionText, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AssetStatusRow(
    entry: AssetEntryStatus,
    accent: Color,
    forceReadyDot: Boolean = false,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (entry.isPresent || forceReadyDot) accent else Color(0xFFEF4444))
                )
                Spacer(Modifier.width(8.dp))
                Text(entry.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Text(
                text = entry.note,
                fontSize = 12.sp,
                color = if (entry.isPresent || forceReadyDot) Color(0xFF94A3B8) else Color(0xFFFCA5A5),
                modifier = Modifier.padding(start = 17.dp, top = 2.dp)
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onAction) {
                Text(actionLabel, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun EloSliderRow(
    label: String,
    elo: Int,
    color: Color,
    onValueChange: (Int) -> Unit
) {
    Column {
        Text(
            text = "$label: $elo",
            color = color,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
        Slider(
            value = elo.toFloat(),
            onValueChange = { v ->
                val snapped = ((v / 50f).toInt() * 50).coerceIn(600, 2600)
                onValueChange(snapped)
            },
            valueRange = 600f..2600f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color
            )
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.5.sp, color = Color(0xFFE2E8F0))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
