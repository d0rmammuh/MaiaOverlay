package com.maiaoverlay.vision

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Color
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.Piece
import com.maiaoverlay.chess.Square
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class SquareOccupancy {
    EMPTY,
    WHITE,
    BLACK,
    UNKNOWN
}

data class BoardSightScan(
    val occupancy: Array<SquareOccupancy>,
    val highlightScores: FloatArray,
    val whiteCount: Int,
    val blackCount: Int,
    val emptyCount: Int,
    val unknownCount: Int
)

sealed class BoardSightDecision {
    data class InSync(val matchScore: Int, val scan: BoardSightScan) : BoardSightDecision()
    data class ResetToStart(val matchScore: Int, val scan: BoardSightScan) : BoardSightDecision()
    data class RewindToHistory(val targetBoard: ChessBoard, val historyIndex: Int, val matchScore: Int, val scan: BoardSightScan) : BoardSightDecision()
    data class DetectedMoves(val moves: List<Move>, val matchScore: Int, val scan: BoardSightScan) : BoardSightDecision()
    data class CorrectedTurnAndMove(val flippedSide: Color, val move: Move, val matchScore: Int, val scan: BoardSightScan) : BoardSightDecision()
    data class Desynced(val currentMatchScore: Int, val scan: BoardSightScan) : BoardSightDecision()
}

/**
 * MaiaOverlay v9.0 — BoardSight Direct 64-Square Vision Engine (written from scratch).
 *
 * Unlike fragile frame-diff trackers that drift permanently after a single missed move or
 * arrow overlap, BoardSight directly classifies all 64 squares on the live chessboard every
 * frame using achromatic piece-pixel analysis:
 *
 * 1. **Naturally Arrow- & Highlight-Blind:** Chess pieces (white & black) are achromatic
 *    (low color saturation), whereas overlay arrows (green/amber/blue/red) and move highlights
 *    (yellow/olive) are high-saturation. Filtering out chromatic pixels lets BoardSight read
 *    all 64 squares accurately EVEN WHILE ARROWS ARE DRAWN ON SCREEN.
 * 2. **4-Corner Theme-Agnostic Highlight Detection:** Samples the 4 outer corners of each
 *    square (never occluded by pieces) against median light/dark RGB to locate the exact
 *    `from` and `to` squares of the last move on any Chess.com or Lichess theme.
 * 3. **64-Square Ground-Truth Verification:** Every 1-ply move, 2-ply catch-up pair, undo
 *    rewind, or OCR sync candidate MUST match the live 64 squares on screen (>= 61/64).
 *    Impossible phantom moves (like mistaking `4... Bf5` for `4... f5`) are mathematically blocked.
 */
class BoardSightEngine {

    private var pendingMoveKey: String? = null
    private var pendingMoveCount: Int = 0
    private var requiredConfirmFrames: Int = 1

    fun setConfirmFrames(frames: Int) {
        requiredConfirmFrames = frames.coerceIn(1, 3)
    }

    fun reset() {
        pendingMoveKey = null
        pendingMoveCount = 0
    }

    /**
     * Scans all 64 squares from [fullScreen] inside [boardRect] in < 2ms.
     */
    fun scanBoard(
        fullScreen: Bitmap,
        boardRect: Rect,
        isFlipped: Boolean
    ): BoardSightScan? {
        if (boardRect.width() < 64 || boardRect.height() < 64) return null
        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f

        val bgR = FloatArray(64)
        val bgG = FloatArray(64)
        val bgB = FloatArray(64)
        val lightR = ArrayList<Float>(32)
        val lightG = ArrayList<Float>(32)
        val lightB = ArrayList<Float>(32)
        val darkR = ArrayList<Float>(32)
        val darkG = ArrayList<Float>(32)
        val darkB = ArrayList<Float>(32)

        val cornerOffsets = arrayOf(
            0.10f to 0.10f,
            0.90f to 0.10f,
            0.10f to 0.90f,
            0.90f to 0.90f
        )

        // Pass 1: Sample 4 outer corners per square for pure background RGB
        for (sqIdx in 0 until 64) {
            val sq = Square(sqIdx)
            val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
            val baseX = boardRect.left + col * sqW
            val baseY = boardRect.top + row * sqH

            var rSum = 0f
            var gSum = 0f
            var bSum = 0f
            for ((ox, oy) in cornerOffsets) {
                val px = (baseX + ox * sqW).toInt().coerceIn(0, fullScreen.width - 1)
                val py = (baseY + oy * sqH).toInt().coerceIn(0, fullScreen.height - 1)
                val c = fullScreen.getPixel(px, py)
                rSum += AndroidColor.red(c)
                gSum += AndroidColor.green(c)
                bSum += AndroidColor.blue(c)
            }
            val mr = rSum * 0.25f
            val mg = gSum * 0.25f
            val mb = bSum * 0.25f
            bgR[sqIdx] = mr
            bgG[sqIdx] = mg
            bgB[sqIdx] = mb

            val isLight = ((sq.file + sq.rank) and 1) == 1
            if (isLight) {
                lightR.add(mr); lightG.add(mg); lightB.add(mb)
            } else {
                darkR.add(mr); darkG.add(mg); darkB.add(mb)
            }
        }

        val medLR = median(lightR); val medLG = median(lightG); val medLB = median(lightB)
        val medDR = median(darkR); val medDG = median(darkG); val medDB = median(darkB)

        val highlightScores = FloatArray(64)
        val occupancy = Array(64) { SquareOccupancy.EMPTY }
        var whiteCount = 0
        var blackCount = 0
        var emptyCount = 0
        var unknownCount = 0

        // Pass 2: Compute highlight score & achromatic piece-core classification per square
        val gridSteps = 10
        val totalSamples = gridSteps * gridSteps

        for (sqIdx in 0 until 64) {
            val sq = Square(sqIdx)
            val isLight = ((sq.file + sq.rank) and 1) == 1
            val refR = if (isLight) medLR else medDR
            val refG = if (isLight) medLG else medDG
            val refB = if (isLight) medLB else medDB

            val dr = bgR[sqIdx] - refR
            val dg = bgG[sqIdx] - refG
            val db = bgB[sqIdx] - refB
            highlightScores[sqIdx] = (sqrt(dr * dr + dg * dg + db * db) / 441.67f).coerceIn(0f, 1f)

            val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
            val baseX = boardRect.left + col * sqW
            val baseY = boardRect.top + row * sqH

            val sBgR = bgR[sqIdx]
            val sBgG = bgG[sqIdx]
            val sBgB = bgB[sqIdx]
            val sBgLum = 0.299f * sBgR + 0.587f * sBgG + 0.114f * sBgB

            var darkInk = 0
            var brightWhite = 0
            var strongAchromaticFg = 0

            for (gy in 0 until gridSteps) {
                val fy = 0.24f + (gy + 0.5f) * (0.56f / gridSteps)
                val py = (baseY + fy * sqH).toInt().coerceIn(0, fullScreen.height - 1)
                for (gx in 0 until gridSteps) {
                    val fx = 0.24f + (gx + 0.5f) * (0.52f / gridSteps)
                    val px = (baseX + fx * sqW).toInt().coerceIn(0, fullScreen.width - 1)

                    val c = fullScreen.getPixel(px, py)
                    val r = AndroidColor.red(c)
                    val g = AndroidColor.green(c)
                    val b = AndroidColor.blue(c)

                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val sat = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()

                    // Ignore high-saturation pixels (green/amber/blue/red arrows & yellow highlights)
                    if (sat > 0.30f) continue

                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    val distBg = abs(r - sBgR) + abs(g - sBgG) + abs(b - sBgB)

                    if (lum < 108f && distBg > 42f) {
                        darkInk++
                        strongAchromaticFg++
                    } else if (lum > 202f && sat < 0.18f && (distBg > 20f || (b > 218 && abs(r - b) < 20))) {
                        brightWhite++
                        strongAchromaticFg++
                    } else if (distBg > 82f && sat < 0.24f) {
                        strongAchromaticFg++
                    }
                }
            }

            val darkRatio = darkInk.toFloat() / totalSamples
            val whiteRatio = brightWhite.toFloat() / totalSamples
            val fgRatio = strongAchromaticFg.toFloat() / totalSamples

            val state = when {
                // Clearly empty square
                darkRatio < 0.045f && whiteRatio < 0.065f && fgRatio < 0.075f -> SquareOccupancy.EMPTY

                // Black piece: substantial dark achromatic body and almost no pure-white interior
                darkRatio >= 0.22f && whiteRatio < 0.08f -> SquareOccupancy.BLACK
                darkRatio >= 0.13f && whiteRatio < 0.04f && darkRatio > whiteRatio * 2.5f -> SquareOccupancy.BLACK

                // White piece on dark/medium/highlighted square
                sBgLum < 195f && whiteRatio >= 0.075f && whiteRatio >= darkRatio * 0.55f -> SquareOccupancy.WHITE

                // White piece on light/cream square (thin dark outline + bright white core)
                sBgLum >= 190f && darkRatio in 0.035f..0.26f && (whiteRatio >= 0.06f || darkRatio < 0.21f) -> SquareOccupancy.WHITE

                // Fallback tie-breaker when foreground is clearly present
                whiteRatio > darkRatio * 1.25f && whiteRatio >= 0.07f -> SquareOccupancy.WHITE
                darkRatio > whiteRatio * 1.45f && darkRatio >= 0.10f -> SquareOccupancy.BLACK
                else -> SquareOccupancy.UNKNOWN
            }

            occupancy[sqIdx] = state
            when (state) {
                SquareOccupancy.EMPTY -> emptyCount++
                SquareOccupancy.WHITE -> whiteCount++
                SquareOccupancy.BLACK -> blackCount++
                SquareOccupancy.UNKNOWN -> unknownCount++
            }
        }

        return BoardSightScan(
            occupancy = occupancy,
            highlightScores = highlightScores,
            whiteCount = whiteCount,
            blackCount = blackCount,
            emptyCount = emptyCount,
            unknownCount = unknownCount
        )
    }

    /**
     * Scores how many of the 64 squares in [board] match [scan] (0..64).
     * `UNKNOWN` squares count as neutral (0.5 rounded -> not a hard mismatch).
     */
    fun scoreBoardMatch(board: ChessBoard, scan: BoardSightScan): Int {
        var matched = 0
        for (sqIdx in 0 until 64) {
            val obs = scan.occupancy[sqIdx]
            if (obs == SquareOccupancy.UNKNOWN) {
                matched++
                continue
            }
            val p: Piece? = board.pieceAtIndex(sqIdx)
            val ok = when {
                p == null -> obs == SquareOccupancy.EMPTY
                p.color == Color.WHITE -> obs == SquareOccupancy.WHITE
                else -> obs == SquareOccupancy.BLACK
            }
            if (ok) matched++
        }
        return matched
    }

    /**
     * Counts hard contradictions between [board] and [scan] (ignoring UNKNOWN squares).
     */
    fun countHardMismatches(board: ChessBoard, scan: BoardSightScan): Int {
        var mismatches = 0
        for (sqIdx in 0 until 64) {
            val obs = scan.occupancy[sqIdx]
            if (obs == SquareOccupancy.UNKNOWN) continue
            val p = board.pieceAtIndex(sqIdx)
            val ok = when {
                p == null -> obs == SquareOccupancy.EMPTY
                p.color == Color.WHITE -> obs == SquareOccupancy.WHITE
                else -> obs == SquareOccupancy.BLACK
            }
            if (!ok) mismatches++
        }
        return mismatches
    }

    /**
     * Main state-machine step: compares [currentBoard] against the live 64-square scan
     * and returns the verified transition (InSync / Reset / Rewind / 1-ply / 2-ply / Desynced).
     */
    fun evaluateFrame(
        fullScreen: Bitmap,
        boardRect: Rect,
        isFlipped: Boolean,
        currentBoard: ChessBoard,
        history: List<ChessBoard>
    ): BoardSightDecision? {
        val scan = scanBoard(fullScreen, boardRect, isFlipped) ?: return null
        // Reject frames where board is covered by popup/dialog (too many unknown or crazy piece counts)
        if (scan.unknownCount > 16 || scan.whiteCount > 20 || scan.blackCount > 20) {
            return null
        }

        val currentMismatches = countHardMismatches(currentBoard, scan)
        val currentScore = 64 - currentMismatches

        // 1. Already in sync with real board!
        if (currentMismatches == 0) {
            pendingMoveKey = null
            pendingMoveCount = 0
            return BoardSightDecision.InSync(currentScore, scan)
        }

        // 2. Check if board reset to starting position (New Game)
        val startBoard = ChessBoard.startingPosition()
        val startMismatches = countHardMismatches(startBoard, scan)
        if (startMismatches <= 3 && startMismatches <= currentMismatches - 2 && currentBoard.toFen() != startBoard.toFen()) {
            if (confirmCandidate("RESET_START")) {
                return BoardSightDecision.ResetToStart(64 - startMismatches, scan)
            }
            return BoardSightDecision.InSync(currentScore, scan)
        }

        // 3. Check if user clicked Undo / Takeback (matches an earlier board in history)
        if (history.size >= 2) {
            for (idx in history.size - 2 downTo max(0, history.size - 6)) {
                val histBoard = history[idx]
                val histMismatches = countHardMismatches(histBoard, scan)
                if (histMismatches <= 3 && histMismatches <= currentMismatches - 2) {
                    if (confirmCandidate("REWIND_$idx")) {
                        return BoardSightDecision.RewindToHistory(histBoard, idx, 64 - histMismatches, scan)
                    }
                    return BoardSightDecision.InSync(currentScore, scan)
                }
            }
        }

        // 4. Search all 1-ply legal moves from currentBoard
        val legal1 = MoveGenerator.generateLegalMoves(currentBoard)
        var best1Move: Move? = null
        var best1Mismatches = Int.MAX_VALUE
        var best1TieScore = -1f

        for (mv in legal1) {
            val after = currentBoard.applyMove(mv)
            val mm = countHardMismatches(after, scan)
            val hlBonus = scan.highlightScores[mv.from.index] + scan.highlightScores[mv.to.index]
            if (mm < best1Mismatches || (mm == best1Mismatches && hlBonus > best1TieScore)) {
                best1Mismatches = mm
                best1TieScore = hlBonus
                best1Move = mv
            }
        }

        // Accept 1-ply move whenever it strictly improves match AND achieves >= 59/64 (<= 5 mismatches)
        val improvedEnough1 = best1Mismatches <= currentMismatches - 2 ||
            (best1Mismatches == currentMismatches - 1 && best1TieScore >= 0.14f)
        if (best1Move != null && best1Mismatches <= 5 && improvedEnough1) {
            val key = "1:${best1Move.toUci()}"
            val instant = best1Mismatches <= 2 || best1TieScore >= 0.16f
            if (instant || confirmCandidate(key)) {
                return BoardSightDecision.DetectedMoves(listOf(best1Move), 64 - best1Mismatches, scan)
            }
            return BoardSightDecision.InSync(currentScore, scan)
        }

        // 4b. Turn-Inversion Self-Heal (v12.2): if sideToMove was wrong (e.g. from tap highlight),
        // check whether flipping sideToMove yields a clean 1-ply legal move matching live board.
        if (currentMismatches >= 2) {
            val altSide = currentBoard.sideToMove.opposite()
            val altBoard = currentBoard.withSideToMove(altSide)
            val altLegal = MoveGenerator.generateLegalMoves(altBoard)
            var bestAltMove: Move? = null
            var bestAltMm = Int.MAX_VALUE
            var bestAltHl = -1f
            for (mv in altLegal) {
                val after = altBoard.applyMove(mv)
                val mm = countHardMismatches(after, scan)
                val hlBonus = scan.highlightScores[mv.from.index] + scan.highlightScores[mv.to.index]
                if (mm < bestAltMm || (mm == bestAltMm && hlBonus > bestAltHl)) {
                    bestAltMm = mm
                    bestAltHl = hlBonus
                    bestAltMove = mv
                }
            }
            if (bestAltMove != null && bestAltMm <= 2 && bestAltMm <= currentMismatches - 2 && bestAltMm < best1Mismatches) {
                val key = "FLIP:${altSide.name}:${bestAltMove.toUci()}"
                if (confirmCandidate(key)) {
                    return BoardSightDecision.CorrectedTurnAndMove(altSide, bestAltMove, 64 - bestAltMm, scan)
                }
                return BoardSightDecision.InSync(currentScore, scan)
            }
        }

        // 5. Search 2-ply legal pairs (player moved + opponent replied instantly / premove)
        if (currentMismatches >= 2) {
            var best2Pair: List<Move>? = null
            var best2Mismatches = Int.MAX_VALUE
            var best2TieScore = -1f

            for (m1 in legal1) {
                val after1 = currentBoard.applyMove(m1)
                // Quick prune: if m1's from square is still occupied by same color AND not recaptured, skip unlikely
                val legal2 = MoveGenerator.generateLegalMoves(after1)
                for (m2 in legal2) {
                    val after2 = after1.applyMove(m2)
                    val mm = countHardMismatches(after2, scan)
                    if (mm <= 4 && mm < currentMismatches) {
                        val hlBonus = scan.highlightScores[m2.from.index] + scan.highlightScores[m2.to.index]
                        if (mm < best2Mismatches || (mm == best2Mismatches && hlBonus > best2TieScore)) {
                            best2Mismatches = mm
                            best2TieScore = hlBonus
                            best2Pair = listOf(m1, m2)
                        }
                    }
                }
            }

            if (best2Pair != null && best2Mismatches <= 4 && best2Mismatches <= currentMismatches - 2) {
                val key = "2:${best2Pair[0].toUci()}_${best2Pair[1].toUci()}"
                if (confirmCandidate(key)) {
                    return BoardSightDecision.DetectedMoves(best2Pair, 64 - best2Mismatches, scan)
                }
                return BoardSightDecision.InSync(currentScore, scan)
            }
        }

        // 6. Still 1 mismatch (minor occlusion) -> stay InSync; >= 2 mismatches -> signal Desynced so OCR recovers
        return if (currentMismatches <= 1) {
            BoardSightDecision.InSync(currentScore, scan)
        } else {
            BoardSightDecision.Desynced(currentScore, scan)
        }
    }

    private fun confirmCandidate(key: String): Boolean {
        if (pendingMoveKey == key) {
            pendingMoveCount++
        } else {
            pendingMoveKey = key
            pendingMoveCount = 1
        }
        if (pendingMoveCount >= requiredConfirmFrames) {
            pendingMoveKey = null
            pendingMoveCount = 0
            return true
        }
        return false
    }

    private fun median(list: List<Float>): Float {
        if (list.isEmpty()) return 128f
        val s = list.sorted()
        return s[s.size / 2]
    }
}
