# ♟️ Maia Vision — Android Chess AI Studio

**Maia Vision** (`com.maiavision`) is a native Android (Kotlin + Jetpack Compose) Chess AI Studio for **Chess.com** and **Lichess.org**, combining **Maia-3 ONNX** human-like move modeling with **Stockfish** tactical verification inside a sleek Liquid Glass interface.

> **Latest Release:** `v23.0.0` • **Author:** `@Dormammuh`

---

## ✨ Key Features

- **v23.0.0 Stability, Security & Human Bot Update**
  - **Safe One-Shot Move:** `Best Move Now` waits for complete analysis matching the current FEN and never falls back to the first legal move.
  - **Exact Rules State:** Local transition tracking + DOM reconciliation preserve castling rights and en-passant targets on Chess.com and Lichess. Bridge state changes run on the main thread and `BotGameSession` drives `IDLE → ANALYZING → WAIT_DELAY → DISPATCHING → CONFIRMING`.
  - **Smart Human Bot:** Preloaded weighted ECO Opening Book fast-path for the first 12 plies (`<5ms` lookup), position-aware human timing (`30–60ms` quick recaptures, longer complex-position thought), 4 built-in presets and saved custom profiles. Maia Pure never lets Stockfish select a move.
  - **Hardened Security & Engines:** HTTPS-only downloads with pinned per-slot SHA-256 verification and atomic `.part` renames, custom HTTPS URL SHA-256 parameter, `chess.com` / `lichess.org` WebView navigation + JS bridge origin whitelist, `allowBackup=false`, cleartext traffic disabled, Stockfish auto-restart and bounded process cleanup, R8 + resource shrinking and separate release signing.
  - **Modernized Mobile UX:** 68%-height phone portrait bottom sheet, collapsible Bot sections, tab status badge, 40–42dp touch targets, vector button icons, Bangla/English toggle, human-readable move status, confirmed-move destination ring, higher muted-text contrast, Reset Dock Position and Reset Bot Defaults.
  - **Batched Dual-ELO ONNX (`[2, 64, C]`)**: Evaluates Normal ELO (`#1`) and Higher ELO (`#2`) in a single forward pass.
  - **Predictive Ponder Cache**: Pre-analyzes top expected opponent replies in RAM while your opponent thinks for ~1–4ms instant arrows.
  - **100% Offline Bullet Fast-Path**: Skips cloud latency in Bullet mode and streams local Stockfish at your configured depth.
- **Chess.com-Style Evaluation Bar & Live Board Intelligence (`v20.5`)**
  - Wide, zero-flicker **Evaluation Bar** with smooth easing, full-fill on forced mate (`♔ Mate N` / `⚠ -Mate N`), and persistent eval hold between moves.
  - **Live Win / Draw / Loss (WDL %) Bar** (`White % • Draw % • Black %`).
  - **Live Material & Captured Pieces Counter** with `+N` advantage display.
  - **King Safety Indicator** (`🟢 Safe` / `🟡 Exposed` / `🔴 Risk`) for both sides.
  - **Maia vs. Stockfish Split Badge** highlighting positions where human intuition diverges from engine tactics.
  - **Passed Pawn Highlight** directly on the board.
  - **Smart Haptic & Micro-Sound Alerts** (toggleable) for opponent blunders, danger pieces, and forced mates.
- **Tactical & Opening Intelligence**
  - **Opening Trap Guide** (26 FEN-verified opening traps with attack/defense hints).
  - **SEE Hanging & Danger Scanner**, dashed crimson **Immediate Threat Arrows** with crosshair, and **Pin Laser Lines**.
- **Responsive Scrollable Neon Game Review (`v18.2`)**
  - Independent scrollable glass modal with pinned header/footer, interactive **Eval Graph** (tap/scrub + turning point dot), White vs. Black accuracy rings + Est. Rating, phase breakdown, tap-to-filter Move Quality accordion, and **In-Modal Mini Chessboard Replay**.
- **Tablet & Phone Ergonomics**
  - **Tablet Docked Side-Panel Mode** for side-by-side landscape play.
  - **Pixel-Verified Auto-Orientation** + **1-Tap Floating Dock Flip Lock (`⇅`)**.
  - **Liquid Glass Neon Themes**, custom arrow color palettes, Zen Mode, Built-in Ad Blocker, and In-App **What's New** Changelog.

---

## 🛠️ Tech Stack & Build

- **Language:** Kotlin (JVM 17), Jetpack Compose (Material 3), Custom 2D Android Canvas
- **AI Engines:** ONNX Runtime Android (Maia-3 `.onnx`) + Bundled Stockfish ARM64 (`libstockfish.so`)
- **SDK:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`, Gradle 8.9
- **Build & CI:** Gradle Wrapper 8.9 (with distribution SHA-256), `compileSdk = 35`, `arm64-v8a` only. GitHub Actions downloads pinned official **Stockfish `sf_19`** ARM64 with archive SHA-256 and ELF machine checks, runs unit tests, verifies the bundled binary, and publishes dynamic `v${versionName}-r<run>` tags/APK filenames from `BuildConfig.VERSION_NAME` / Gradle `versionName`.

```bash
# If the archive tool did not preserve executable bits:
chmod +x gradlew scripts/fetch-stockfish.sh

# Fetch verified official Stockfish sf_19 ARM64 locally (CI runs this automatically)
./scripts/fetch-stockfish.sh

# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK (stable bundled debug signing for in-place updates)
./gradlew assembleDebug

# R8-minified, resource-shrunk release (unsigned without release credentials)
./gradlew assembleRelease
```

### Release signing

Public `release` builds never use `maia_debug.keystore`. Supply all four values via Gradle properties or environment variables to produce a signed release; otherwise `assembleRelease` outputs an unsigned APK:

- `RELEASE_STORE_FILE`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

The CI `Build & Release APK` workflow intentionally publishes the stable debug-signed installable APK for in-place updates, while `app/build.gradle.kts` keeps `release` builds R8-optimized and signed only by real release credentials.

### Model download integrity

Official `MaiaModelSlot` downloads are pinned to Hugging Face commit `923df9a2e9396b54a09b168bb858ebbd5e5b76bc` with SHA-256 digests. Custom HTTPS URLs via `ModelManager.downloadModelFromUrl(...)` must either be one of those exact official URLs or pass a 64-hex `expectedSha256`. Downloads write to a temporary `.part` file and only replace the active model after byte-count and SHA-256 checks pass.

### Third-party notices

Stockfish `sf_19` is distributed under the GNU GPL v3; source and license are published in the official [Stockfish releases](https://github.com/official-stockfish/Stockfish/releases/tag/sf_19).
