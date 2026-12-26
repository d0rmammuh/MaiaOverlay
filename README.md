# Maia Vision — Android Chess AI Studio

**Maia Vision** (`com.maiavision`) is a native Android (Kotlin + Jetpack Compose) Chess AI Studio for **Chess.com** and **Lichess.org** powered exclusively by **Maia-3 ONNX** inside a Liquid Glass interface.

> **Latest Release:** `v23.5` • **Author:** `@Dormammuh`

## Key Features

- **Keep Screen On & Premove (`v23.5`)**
  - **Keep Screen On:** three persistent modes — Off, **While Bot Active** (default) and On Chess Page. Uses Android `FLAG_KEEP_SCREEN_ON` so screen timeout no longer turns the display off mid-game (and no `WAKE_LOCK` permission is needed). Leaving the app still pauses the bot safely.
  - **Smart Premove:** during the opponent's turn Maia predicts the top opponent replies (configurable 1–3 predictions and confidence threshold), precomputes our response with Maia Policy + Value, and arms only verified legal plans. The move fires after the response delay only if the opponent's move and exact resulting position key match; a surprise move cancels immediately.
  - **Manual Premove:** choose one of Maia's next-turn suggestions or enter UCI/SAN (including exact underpromotion). Armed on the opponent's turn, it sends a native touch-drag premove to the site's own premove queue. A separate `PremoveSession` suppresses normal auto-play until our premove is confirmed or a grace timeout resumes normal play, preventing double moves.
  - **Black Premove Arrow:** armed premoves draw a solid `#000000` arrow with a crisp white outer outline and `PREMOVE` tag. The arrow overlay stays visible on opponent turns even when `My Turn Only` is on. Cancel from the Bot tab; native site cancellation falls back to a turn-sync guard when needed.
  - Settings: `Premove` card in Bot tab (Off / Smart / Manual, Prepare Now, Arm/Cancel, sliders) and `Keep Screen On` selector directly in Quick Controls.
- **Maia-Only Neural Engine (`v23.1.0`)**
  - A single local ONNX engine handles every engine task: candidate policy, Value-head candidate scoring, 2-ply opponent-reply lookahead, evaluation bar/WDL, predicted continuation line, threat fallback and move review evaluations.
  - No external chess binary, background engine process or cloud evaluation service is bundled or started.
  - Exact chess rule checks (legal move generation, immediate checkmate and static exchange loss) support the optional Blunder Guard without a second engine.
- **Human Settings That Apply Immediately**
  - Human Lookahead ON/OFF, Candidate count (2–5) and Policy Intuition % (55–85%) immediately re-analyze the current position. Policy and Value scores are normalized before blending so the Policy slider has a clear, predictable effect.
  - Human Lookahead works in normal Bullet time controls and skips only during low-clock scramble (`<20s`); Turbo mode caps lookahead to 3 candidates.
  - Maia Human Enhance, Blunder Guard, Human Variation, Smart Human Timing, Opening Book and Base Delay changes cancel stale pending bot timers and apply to the current turn.
  - Smart Human Timing OFF respects the configured Base Delay directly. Human Variation OFF is deterministic; ON samples among top safe Maia candidates.
  - Bot move selection only picks Maia candidates and never stalls indefinitely when every candidate is flagged.
- **Three Maia Bot Styles & Four Presets**
  - Styles: **Maia Balanced**, **Maia Human** and **Maia Value**.
  - Presets: **Bullet Human**, **Bullet Turbo**, **Blitz Safe** and **Maia Pure** (pure policy, no guard).
  - Built-in weighted ECO Opening Book for the first 12 plies and custom profile save/apply.
- **Modernized Mobile UI**
  - 78% portrait bottom sheet with navigation-bar and keyboard insets, sticky header and tab bar, larger touch targets, visible slider notes, two-line setting titles and clearer contrast.
  - Clean Maia-only Engine, Bot and Display panels; ELO badge candidate cards show Maia Value evaluation (or policy % when Value scoring is disabled).
  - Dual-ELO batched ONNX (`[2, 64, C]`), predictive Maia ponder cache, model slot manager and Root Turbo performance toggles.

## Tech Stack & Build

- **Language:** Kotlin (JVM 17), Jetpack Compose (Material 3), Custom 2D Android Canvas
- **AI Runtime:** ONNX Runtime Android (`com.microsoft.onnxruntime:onnxruntime-android:1.20.0`) running Maia-3 `.onnx` models
- **SDK:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`, Gradle 8.9, `arm64-v8a`

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK (stable bundled debug signing for in-place updates)
./gradlew assembleDebug

# R8-minimized, resource-shrunk release (unsigned without release credentials)
./gradlew assembleRelease
```

### Release signing

Public `release` builds never use `maia_debug.keystore`. Supply all four values via Gradle properties or environment variables to produce a signed release; otherwise `assembleRelease` outputs an unsigned APK:

- `RELEASE_STORE_FILE`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

The GitHub Actions `Build & Release APK` workflow runs unit tests, builds the debug APK without downloading native engine binaries, and publishes dynamic `v${versionName}-r<run>` tags/APK filenames from `BuildConfig.VERSION_NAME`.

### Model download integrity

Official `MaiaModelSlot` downloads are pinned to Hugging Face commit `923df9a2e9396b54a09b168bb858ebbd5e5b76bc` with SHA-256 digests. Custom HTTPS URLs via `ModelManager.downloadModelFromUrl(...)` must either be one of those exact official URLs or pass a 64-hex `expectedSha256`. Downloads write to a temporary `.part` file and only replace the active model after byte-count and SHA-256 checks pass.
