# MaiaOverlay — Offline Real-Time Floating Chess Analyzer (Android)

**MaiaOverlay** is a modular, offline Native Android (Kotlin) application that runs as a transparent floating overlay on top of any chess app or browser game. It captures the calibrated chessboard via `MediaProjection`, classifies the 8×8 board position with ONNX Runtime, validates legal chess state transitions, and renders **3 simultaneous non-touch-blocking move arrows**:

1. **Maia-3 ELO 1** (default `1500`, customizable `600–2600`) → **Green Arrow** (`#22C55E`)
2. **Maia-3 ELO 2** (default `2100`, customizable `600–2600`) → **Orange Arrow** (`#F97316`)
3. **Stockfish Best Move** (configurable movetime or depth) → **Blue Arrow** (`#3B82F6`)

When 2 or 3 engines recommend the exact same move, `ArrowOverlayView` automatically offsets the parallel arrow shafts and renders a combined multi-color pill badge at the destination square so every engine's probability/evaluation remains visible.

---

## Architecture Overview

```text
app/src/main/java/com/maiaoverlay/
├── MainActivity.kt                  # Compose M3 onboarding, permissions, SAF model import, settings
├── assets/ModelManager.kt           # Model & binary status checks, SAF OpenDocument import, URL download
├── capture/ScreenCaptureManager.kt  # Android 14+ MediaProjection, ImageReader RGBA_8888, MSE + 250ms debounce
├── chess/
│   ├── ChessModels.kt               # Color, Piece, Square, CastlingRights, Move (with vertical mirror)
│   ├── ChessBoard.kt                # Immutable board state, FEN parser/exporter, attack queries
│   └── MoveGenerator.kt             # Full legal move generator (castling, en passant, promotions)
├── data/PreferencesRepository.kt    # Jetpack DataStore persistence for Rect, ELOs, Stockfish, visibility
├── engine/
│   ├── AnalysisResult.kt            # Unified recommendation & StateFlow payload models
│   ├── Maia3Engine.kt               # ONNX Runtime Maia-3 engine (single-session dual-ELO inference)
│   ├── StockfishEngine.kt           # Native UCI ProcessBuilder runner from nativeLibraryDir/libstockfish.so
│   └── EngineCoordinator.kt         # Concurrent Maia + Stockfish execution with instant cancellation
├── overlay/
│   ├── ArrowOverlayView.kt          # Transparent non-touchable Canvas with smart overlap rendering
│   ├── BoardCalibrationOverlay.kt   # Draggable/resizable 1:1 8×8 grid box with Lock / Flip / Cancel
│   └── FloatingControlBubble.kt     # Edge-snapping floating pill + translucent in-game control panel
├── service/OverlayForegroundService.kt  # mediaProjection FGS orchestrating the full real-time pipeline
└── vision/
    ├── BoardRecognizer.kt           # Vision interface
    ├── OnnxPieceClassifier.kt       # 13-class NCHW/NHWC batch-64 ONNX piece classifier
    └── BoardStateTracker.kt         # Legal 1-ply/2-ply transition tracker + noise rejection + Force Sync FEN
```

---

## Step 1: Obtain & Place Models and Stockfish Binary

MaiaOverlay runs **100% offline** and never crashes if models are missing; `MainActivity` shows live status indicators for each file.

### 1. Maia-3 ONNX Model (`maia3_5m.onnx`)
- **Source:** Official Maia-3 checkpoints from [CSSLab/maia3](https://github.com/CSSLab/maia3) (`UofTCSSLab/Maia3-5M` on Hugging Face) or pre-exported ONNX weights (e.g., `maia3-5m.onnx` / `maia3_5m.onnx` with `tokens` input `[1, 64, 12]` or `[1, 64, 97]`, `elo_self` / `elo_oppo`, and `logits_move` `[1, 4352]`).
- **How to install:**
  - **Option A (Recommended — In-App Import):** Copy `maia3_5m.onnx` to your phone's Downloads folder, open **MaiaOverlay**, and tap **Import .onnx** next to Maia-3.
  - **Option B (Bundle in APK):** Place `maia3_5m.onnx` in `app/src/main/assets/models/maia3_5m.onnx` before building.

### 2. 13-Class Chess Piece Classifier (`piece_classifier.onnx`)
- **Expected Contract:**
  - **Input:** Float32 RGB normalized to `[0.0, 1.0]`, shape `[batch, 3, H, W]` (NCHW) or `[batch, H, W, 3]` (NHWC) — `OnnxPieceClassifier` inspects ONNX metadata dynamically and runs a single `[64, ...]` batch pass (or falls back to batch-1 automatically).
  - **Output:** 13-class logits ordered as:
    `[0: empty, 1: wP, 2: wN, 3: wB, 4: wR, 5: wQ, 6: wK, 7: bP, 8: bN, 9: bB, 10: bR, 11: bQ, 12: bK]`
- **How to install:** Tap **Import .onnx** next to Piece Classifier in **MaiaOverlay**, or bundle at `app/src/main/assets/models/piece_classifier.onnx`.

### 3. Stockfish Native Android Binary (`libstockfish.so`)
- **Source:** Compile [official-stockfish/Stockfish](https://github.com/official-stockfish/Stockfish) for `aarch64-linux-android` using Android NDK (or download a trusted prebuilt ARM64 Android Stockfish binary).
- **Critical Android 10+ Rule:** Rename the ARM64 executable to `libstockfish.so` and place it at:
  ```text
  app/src/main/jniLibs/arm64-v8a/libstockfish.so
  ```
  (Optionally place a 32-bit build at `app/src/main/jniLibs/armeabi-v7a/libstockfish.so`.)
  Because `AndroidManifest.xml` sets `android:extractNativeLibs="true"` and `app/build.gradle.kts` enables `jniLibs.useLegacyPackaging = true`, Android extracts it into `applicationInfo.nativeLibraryDir`, allowing `ProcessBuilder` execution without `EACCES` errors.

---

## Step 2: Build the APK

### Option A: GitHub Actions (Zero Local SDK Setup)
1. Push this repository to GitHub.
2. Open the **Actions** tab and run **Build Debug APK** (`.github/workflows/build-apk.yml`).
3. The workflow installs **JDK 17**, **Android SDK 35**, and **Gradle 8.9**, runs unit tests (`gradle testDebugUnitTest`), builds `gradle assembleDebug`, and uploads **`MaiaOverlay-debug-apk`** (`app-debug.apk`) as a downloadable artifact.

### Option B: Local CLI / Android Studio
```bash
# Requires JDK 17 and Android SDK 35 (ANDROID_HOME set)
gradle testDebugUnitTest
gradle assembleDebug
# Output APK: app/build/outputs/apk/debug/app-debug.apk
```

---

## Step 3: Calibrate & Test on an Android Device

1. Install `app-debug.apk` on an Android 8.0+ (API 26–35) device.
2. Open **MaiaOverlay**:
   - Grant **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`).
   - Allow **Notifications** (Android 13+).
   - Import `maia3_5m.onnx` and `piece_classifier.onnx` (and verify `libstockfish.so` is green).
   - Set your preferred **Maia ELO 1**, **Maia ELO 2**, and **Stockfish** depth/movetime.
3. Tap **Start Floating Overlay** and accept the system screen-capture prompt.
4. Open your chess app or browser game.
5. On first launch (or via **Bubble → Calibrate**), align the **8×8 grid box** directly over the chessboard:
   - Drag inside the box to reposition; drag any of the 4 green corners to resize.
   - Tap **Flip: White / Black** to match which side is at the bottom.
   - Tap **Lock Board**.
6. Play or step through moves! Whenever the board changes and settles for **250ms**, all three engines analyze concurrently and render anti-aliased move arrows without intercepting your touches.
7. Tap the edge-snapping **♞ W/B** bubble at any time to **Pause/Resume**, **Flip Board**, **Switch Turn**, **Force Sync FEN**, adjust ELO sliders live, toggle individual arrows, **Recalibrate**, **Reset Game**, or **Stop Overlay**.
