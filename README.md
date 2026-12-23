# ♟️ Maia Vision — Android Chess AI Studio

**Maia Vision** (`com.maiavision`) is a native Android (Kotlin + Jetpack Compose) Chess AI Studio for **Chess.com** and **Lichess.org**, combining **Maia-3 ONNX** human-like move modeling with **Stockfish** tactical verification inside a sleek Liquid Glass interface.

> **Latest Release:** `v18.5` • **Made by @Dormammuh**

---

## ✨ Key Features

- **Maia-First Ultra-Fast Pipeline (`v18.3+`)**
  - **Batched Dual-ELO ONNX (`[2, 64, C]`)**: Evaluates Normal ELO (`#1`) and Higher ELO (`#2`) in a single forward pass.
  - **Predictive Ponder Cache**: Pre-analyzes top expected opponent replies in RAM while your opponent thinks for ~1–4ms instant arrows.
  - **100% Offline Bullet Fast-Path**: Skips cloud latency in Bullet mode and streams local Stockfish at your configured depth.
- **Chess.com-Style Evaluation Bar & Live Board Intelligence (`v18.5`)**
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
- **CI/CD:** Automated unit tests (`gradle testDebugUnitTest`) and direct APK releases via GitHub Actions (`.github/workflows/build-apk.yml`).

```bash
# Run unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug
```
