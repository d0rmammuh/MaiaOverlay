<div align="center">

# ♟️ MaiaOverlay

**Humanized Chess Analysis Studio & Real-Time Android Overlay**  
*Powered by Maia-3 (ONNX Runtime), Hybrid Stockfish MultiPV-3, and Jetpack Compose Material 3*

[![Build APK](https://github.com/d0rmammuh/MaiaOverlay/actions/workflows/build-apk.yml/badge.svg)](https://github.com/d0rmammuh/MaiaOverlay/actions/workflows/build-apk.yml)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-17-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose M3](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![ONNX Runtime](https://img.shields.io/badge/Maia--3-ONNX%20Runtime%201.20-005CED?style=flat-square&logo=onnx&logoColor=white)](https://onnxruntime.ai/)
[![Release](https://img.shields.io/badge/Version-v16.1%20Lite%20Pro-10B981?style=flat-square)](https://github.com/d0rmammuh/MaiaOverlay)

[Features](#-key-features) • [Play Modes](#-play-styles--engines) • [Architecture](#-architecture) • [Build & Install](#-build--installation) • [Tech Stack](#-tech-stack) • [Disclaimer](#-fair-play--disclaimer)

</div>

---

## ✨ Overview

**MaiaOverlay** is a modular, offline-capable native Android chess analysis studio built for **Chess.com** and **Lichess.org**. Unlike robotic engine overlays that only spit out a single 3500-ELO computer line, MaiaOverlay puts **Maia-3 human move prediction first**, pairs it with a **Silent Stockfish MultiPV-3 Blunder Guard**, and renders everything through a sleek **Jetpack Compose Material 3 Frosted Glass HUD**.

It runs in two seamless modes:
1. **Built-in WebView Direct-FEN Studio:** Zero-latency DOM board sync on Chess.com & Lichess with live clock detection, opponent rating sync, and an interactive Compose HUD.
2. **Native App Floating Overlay:** System-wide `WindowManager` overlay with `MediaProjection` board recognition, `AccessibilityService` move-list sync, and turn-inversion self-healing.

---

## 🚀 Key Features

| Module | What It Does |
| :--- | :--- |
| 🧠 **Maia-First Humanized Engine** | Runs **Maia-3** locally via ONNX Runtime (`600–2600` continuous ELO) to surface the **Top-3 human moves (`M1`, `M2`, `M3`)** with softmax probabilities (`%`) and **1-tap `Opp +100` Auto-ELO** matching. |
| ⚡ **Hybrid Stockfish MultiPV-3** | Queries Lichess Cloud Eval (MultiPV-3) first and seamlessly falls back to the local offline `libstockfish.so` UCI engine configured with native **`MultiPV = 3`**—guaranteeing Top-3 candidate moves in openings, middlegames, and endgames. |
| 📊 **Chess.com-Style Game Review** | Full in-app modal featuring a **filled White-vs-Black Advantage Area Graph**, side-by-side **White & Black Accuracy %**, **Estimated Game Rating**, a 2-column breakdown across all **9 move tiers**, and **1-tap Full PGN Export**. |
| 🎯 **Win% Move Classification** | Uses the standard **Expected Points (Win%) logistic curve** + exact engine best-move matching + true sacrifice verification to classify `Brilliant !!`, `Great !`, `Best ★`, `Excellent ✓`, `Good ○`, `Book 📖`, `Inaccuracy ?!`, `Mistake ?`, and `Blunder ??` without false blunders in winning positions. |
| 🔎 **Tactical & Endgame Radar** | Pure-Kotlin tactical scanner displaying on-board **Fork (`⚡`)** and **Pin (`📌`)** micro-badges, **Hanging Piece** rings, **Opponent Threat** arrows, **Chess.com/Lichess animated Eval Bar**, and **👑 Forced Mate in N** banners. |
| 🎨 **Custom Arrow Color Picker** | Customize and persist distinct colors for **Maia #1**, **Maia #2 / Alt #2**, **Maia #3 / Alt #3**, **Stockfish Best**, and **Threat Arrow** from 8 curated high-contrast swatches. |
| 🪟 **3-Tab Glass Studio & Auto-Dim Dock** | Draggable Obsidian Glass capsule dock with 5-second auto-dim (`40%` alpha), safe status-bar insets, color-matched pre-move pills, and a clean 3-tab drawer (**Play** • **Engine** • **Display**). |
| ⏱️ **Auto Time-Control Detection** | Reads live Chess.com & Lichess game clocks to automatically tune search depth and move-time for **Bullet (`≤ 135s`)**, **Blitz (`136–450s`)**, and **Rapid (`> 450s`)**. |

---

## 🎮 Play Styles & Engines

- **Human Mode (Default):** Highlights Maia-3 Top-3 human moves (`M1`, `M2`, `M3`) in distinct colors while Stockfish runs quietly in the background as a **Blunder Guard** (`✓ Safe Human` / `⚠ Check <move>`). Automatically falls back to Stockfish MultiPV-3 if the Maia ONNX model is not loaded.
- **Balanced Mode:** Combines Maia's human intuition with Stockfish MultiPV-3 candidate arrows so you can weigh natural moves against concrete engine lines.
- **Engine Mode:** Pure Stockfish MultiPV-3 with exact pawn evaluations (`+4.9`, `-1.2`, `+M3`) and pre-move quality tiers.

---

## 🏗️ Architecture

```mermaid
flowchart LR
    A["WebView DOM Observer\n(Chess.com / Lichess)"] --> B["ChessBoard & FEN Sync\n(Turn & Clock Detector)"]
    A2["Native Overlay\n(MediaProjection + Accessibility)"] --> B
    B --> C["TacticalScanner\n(Forks, Pins, Hanging)"]
    B --> D["EngineCoordinator"]
    D --> E["Maia3Engine\n(Local ONNX Top-3)"]
    D --> F["Hybrid Stockfish\n(Cloud + Local MultiPV-3)"]
    E --> G["WebBoardArrowView\n(Custom Palette Canvas)"]
    F --> G
    F --> H["GameReviewTracker\n(Win% Classifier + Eval Graph)"]
    C --> G
    H --> I["Compose M3 Glass HUD\n(Dock • 3-Tab Studio • Review)"]
```

### Project Structure

```text
MaiaOverlay/
├── .github/workflows/
│   └── build-apk.yml                # Automated CI/CD APK build (downloads libstockfish.so)
└── app/src/main/java/com/maiaoverlay/
    ├── MainActivity.kt              # Launcher, model setup & overlay controls
    ├── WebChessActivity.kt          # Built-in Direct-FEN WebView Studio + Compose M3 HUD
    ├── chess/
    │   ├── ChessBoard.kt            # Bitboard-free fast board & FEN engine
    │   ├── MoveGenerator.kt         # Full legal move generator
    │   ├── OpeningBook.kt           # ECO opening recognition
    │   ├── TacticalScanner.kt       # Pure-Kotlin Fork, Pin & Hanging scanner
    │   └── GameReviewTracker.kt     # Win% Expected-Points classifier & PGN exporter
    ├── engine/
    │   ├── Maia3Engine.kt           # ONNX Runtime Maia-3 dual-ELO & Top-3 softmax inference
    │   ├── StockfishEngine.kt       # Native UCI Stockfish wrapper with MultiPV=3
    │   ├── CloudStockfishEngine.kt  # Lichess Cloud Eval & Stockfish.online client
    │   └── EngineCoordinator.kt     # Parallel Maia + Hybrid Stockfish orchestrator
    ├── overlay/                     # WindowManager arrow canvas, calibration & floating bubble
    ├── service/                     # Foreground MediaProjection & Accessibility move-list sync
    └── vision/                      # On-device board auto-detection & OCR sync
```

---

## 🛠️ Build & Installation

### Option 1: Download Pre-Built APK from GitHub Actions (Recommended)
1. Open the **[Actions](https://github.com/d0rmammuh/MaiaOverlay/actions/workflows/build-apk.yml)** tab in this repository.
2. Select the latest successful **Build APK** workflow run.
3. Download the compiled APK artifact (`app-debug.apk` / release artifact) and install it on your Android device (Android 8.0+).
   > The CI workflow automatically bundles the ARM64 `libstockfish.so` binary during the build—no manual binary setup required.

### Option 2: Build Locally with Gradle
```bash
git clone https://github.com/d0rmammuh/MaiaOverlay.git
cd MaiaOverlay
./gradlew assembleDebug
```
> **Note:** To run Maia-3 offline, import your `maia3.onnx` model file inside the app's model manager. Without `maia3.onnx`, MaiaOverlay seamlessly operates using Hybrid Stockfish MultiPV-3.

---

## 📦 Tech Stack

- **Language & Build:** Kotlin 17, Gradle Kotlin DSL (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`)
- **UI Framework:** Jetpack Compose (`BOM 2024.12.01`), Material 3, Custom Android 2D `Canvas`
- **AI & Chess Engines:** ONNX Runtime Mobile (`1.20.0`) for Maia-3 + Native UCI Stockfish (`MultiPV=3`) + Lichess Cloud Eval API
- **Vision & Sync:** Android `MediaProjection`, `AccessibilityService`, Google ML Kit Text Recognition (`16.0.1`)

---

## ⚖️ Fair-Play & Disclaimer

MaiaOverlay is designed strictly for **personal study, post-game analysis, offline training, and playing against bots or consenting practice partners**. Using real-time engine assistance in rated online games violates the Terms of Service and Fair Play policies of Chess.com and Lichess.org. Please use responsibly.
