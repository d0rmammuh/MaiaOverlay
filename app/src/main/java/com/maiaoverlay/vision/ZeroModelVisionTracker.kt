package com.maiaoverlay.vision

import android.graphics.Bitmap
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Color
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.Piece
import com.maiaoverlay.chess.PieceType
import com.maiaoverlay.chess.Square
import kotlin.math.abs

/**
 * MaiaOverlay v3.0 Zero-Contamination Vision Tracker.
 *
 * Fixes the root cause of freezing after move 1 (`1. e4 e6` screenshot bug):
 * 1. **Overlay Arrow Pixel Masking:** Explicitly ignores pixels matching our own drawn
 *    arrow RGB colors (Green #22C55E, Orange #F97316, Blue #3B82F6, Red #EF4444) when
 *    computing piece silhouette edge energy, so an arrow sitting straight across `e2->e4`
 *    is NEVER mistaken for a chess piece remaining on `e2`!
 * 2. **Clean Baseline Capture:** Baseline is always learned with `arrowOverlay` hidden
 *    for 1 frame so arrows are never baked into reference stats.
 * 3. **Dual-Signal Move Matching:** Combines (a) piece occupancy transition (origin vacated,
 *    destination occupied) with (b) Chess.com / Lichess last-move square tint shift boost,
 *    handling rapid Bullet/Blitz moves cleanly without false tap triggers.
 */
class ZeroModelVisionTracker {

    private data class SquareStats(
        val edgeEnergy: Float,     // Clean silhouette edges excluding our overlay arrow pixels
        val hueTintShift: Float,   // Measures Chess.com/Lichess yellow-olive last-move highlight
        val luma: IntArray         // Background-normalized inner grayscale patch
    )

    private var baselineStats: Array<SquareStats>? = null
    private val learnedTemplates = HashMap<String, MutableList<SquareStats>>()

    // Single-frame fast confirmation in Bullet/Blitz, 2-frame in Rapid
    private var requiredConfirmFrames: Int = 1
    private var pendingCandidateMoves: List<Move>? = null
    private var pendingConfirmCount: Int = 0

    fun setConfirmFrames(frames: Int) {
        requiredConfirmFrames = frames.coerceIn(1, 2)
    }

    fun reset() {
        baselineStats = null
        learnedTemplates.clear()
        pendingCandidateMoves = null
        pendingConfirmCount = 0
    }

    /**
     * MUST be called with a CLEAN board Bitmap (arrowOverlay temporarily INVISIBLE).
     */
    fun learnTemplates(boardBitmap: Bitmap, board: ChessBoard, isFlipped: Boolean) {
        val stats = extractCleanSquareStats(boardBitmap, isFlipped)
        baselineStats = stats
        pendingCandidateMoves = null
        pendingConfirmCount = 0
        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx)
            val key = templateKey(piece, sqIdx)
            val list = learnedTemplates.getOrPut(key) { ArrayList(4) }
            if (list.size < 4) list.add(stats[sqIdx])
        }
    }

    /**
     * Detects a legal 1-ply move using arrow-masked piece occupancy + last-move highlight delta.
     */
    fun detectLegalMoveFromDiff(
        boardBitmap: Bitmap,
        currentBoard: ChessBoard,
        isFlipped: Boolean
    ): List<Move>? {
        val curr = extractCleanSquareStats(boardBitmap, isFlipped)
        val prev = baselineStats
        if (prev == null) {
            learnTemplates(boardBitmap, currentBoard, isFlipped)
            return null
        }

        val occThreshold = estimateOccupancyThreshold(curr, currentBoard)
        val legalMoves = MoveGenerator.generateLegalMoves(currentBoard)
        if (legalMoves.isEmpty()) return null

        val wasOccupied = BooleanArray(64) { idx -> currentBoard.pieceAtIndex(idx) != null }
        val isNowOccupied = BooleanArray(64) { idx -> curr[idx].edgeEnergy >= occThreshold }
        val energyDrop = FloatArray(64) { idx -> prev[idx].edgeEnergy - curr[idx].edgeEnergy }
        val energyRise = FloatArray(64) { idx -> curr[idx].edgeEnergy - prev[idx].edgeEnergy }
        val patchDiff = DoubleArray(64) { idx -> normalizedPatchDiff(prev[idx], curr[idx]) }

        // Require at least one occupied square to genuinely lose its piece silhouette
        var anyVacated = false
        for (i in 0 until 64) {
            if (wasOccupied[i] && (!isNowOccupied[i] || energyDrop[i] > MIN_VACATE_ENERGY_DROP)) {
                anyVacated = true
                break
            }
        }
        if (!anyVacated) {
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            return null
        }

        var bestMove: Move? = null
        var bestScore = Double.NEGATIVE_INFINITY
        var secondScore = Double.NEGATIVE_INFINITY

        for (move in legalMoves) {
            val fromIdx = move.from.index
            val toIdx = move.to.index
            val isCapture = currentBoard.pieceAtIndex(toIdx) != null

            // 1. Origin must clearly lose piece edge energy (arrow pixels are already masked out!)
            if (energyDrop[fromIdx] < MIN_VACATE_ENERGY_DROP) continue
            if (isNowOccupied[fromIdx] && energyDrop[fromIdx] < MIN_VACATE_ENERGY_DROP * 1.45f) continue

            // 2. Destination must look occupied (or changed silhouette on capture)
            if (!isNowOccupied[toIdx] && !isCapture) continue
            if (!isCapture && energyRise[toIdx] < MIN_ARRIVE_ENERGY_RISE) continue
            if (isCapture && patchDiff[toIdx] < MIN_CAPTURE_SILHOUETTE_DIFF) continue

            val affected = affectedSquaresForMove(currentBoard, move)
            var badFlips = 0
            for (i in 0 until 64) {
                if (i !in affected && wasOccupied[i] != isNowOccupied[i]) badFlips++
            }
            if (badFlips > 2) continue

            // Castling verification
            val moving = currentBoard.pieceAtIndex(fromIdx)
            if (moving?.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
                val r = move.from.rank
                val rookFrom = if (move.to.file == 6) (r shl 3) or 7 else (r shl 3) or 0
                val rookTo = if (move.to.file == 6) (r shl 3) or 5 else (r shl 3) or 3
                if (energyDrop[rookFrom] < MIN_VACATE_ENERGY_DROP * 0.7f ||
                    energyRise[rookTo] < MIN_ARRIVE_ENERGY_RISE * 0.7f
                ) {
                    continue
                }
            }

            // Bonus if Chess.com/Lichess moved its yellow/green last-move highlight onto (from, to)
            val tintBonus = (
                abs(curr[fromIdx].hueTintShift - prev[fromIdx].hueTintShift) +
                    abs(curr[toIdx].hueTintShift - prev[toIdx].hueTintShift)
                ) * 0.65

            var score = energyDrop[fromIdx].toDouble() +
                (if (isCapture) patchDiff[toIdx] * 0.45 else energyRise[toIdx].toDouble()) +
                tintBonus - badFlips * 28.0
            if (move.promotion == PieceType.QUEEN) score += 8.0

            if (score > bestScore) {
                secondScore = bestScore
                bestScore = score
                bestMove = move
            } else if (score > secondScore) {
                secondScore = score
            }
        }

        if (bestMove == null) {
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            return null
        }

        if (secondScore > Double.NEGATIVE_INFINITY && (bestScore - secondScore) < 3.0) {
            return null
        }

        val candidateList = listOf(bestMove)
        if (pendingCandidateMoves == candidateList) {
            pendingConfirmCount++
        } else {
            pendingCandidateMoves = candidateList
            pendingConfirmCount = 1
        }

        if (pendingConfirmCount >= requiredConfirmFrames) {
            val nextBoard = currentBoard.applyMove(bestMove)
            baselineStats = curr
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            updateLearnedTemplatesIncremental(curr, nextBoard, affectedSquaresForMove(currentBoard, bestMove))
            return candidateList
        }

        return null
    }

    fun recognizeWithTemplates(boardBitmap: Bitmap, isFlipped: Boolean): Array<Array<Piece?>>? {
        if (learnedTemplates.size < 6) return null
        val curr = extractCleanSquareStats(boardBitmap, isFlipped)
        val visualGrid = Array(8) { arrayOfNulls<Piece>(8) }

        for (sqIdx in 0 until 64) {
            val stat = curr[sqIdx]
            var bestPiece: Piece? = null
            var bestDist = Double.POSITIVE_INFINITY

            for ((key, samples) in learnedTemplates) {
                val piece = parseTemplateKey(key)
                if (piece == null) {
                    val isLight = ((sqIdx ushr 3) + (sqIdx and 7)) % 2 == 1
                    if (isLight != key.endsWith("_L")) continue
                }
                for (sample in samples) {
                    val d = normalizedPatchDiff(stat, sample)
                    if (d < bestDist) {
                        bestDist = d
                        bestPiece = piece
                    }
                }
            }

            val (row, col) = ChessBoard.squareToVisualRowCol(Square(sqIdx), isFlipped)
            visualGrid[row][col] = bestPiece
        }
        return visualGrid
    }

    private fun estimateOccupancyThreshold(curr: Array<SquareStats>, board: ChessBoard): Float {
        var emptySum = 0f; var emptyCount = 0
        var occSum = 0f; var occCount = 0
        for (i in 0 until 64) {
            if (board.pieceAtIndex(i) == null) {
                emptySum += curr[i].edgeEnergy; emptyCount++
            } else {
                occSum += curr[i].edgeEnergy; occCount++
            }
        }
        val emptyAvg = if (emptyCount > 0) emptySum / emptyCount else 2.2f
        val occAvg = if (occCount > 0) occSum / occCount else 16.0f
        return (emptyAvg + (occAvg - emptyAvg) * 0.40f).coerceIn(4.5f, 15.0f)
    }

    private fun affectedSquaresForMove(board: ChessBoard, move: Move): Set<Int> {
        val set = HashSet<Int>(4)
        set.add(move.from.index)
        set.add(move.to.index)
        val moving = board.pieceAt(move.from) ?: return set
        if (moving.type == PieceType.PAWN && move.to == board.enPassantSquare) {
            val capRank = if (moving.color == Color.WHITE) move.to.rank - 1 else move.to.rank + 1
            set.add((capRank shl 3) or move.to.file)
        }
        if (moving.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
            val r = move.from.rank
            if (move.to.file == 6) {
                set.add((r shl 3) or 7); set.add((r shl 3) or 5)
            } else if (move.to.file == 2) {
                set.add((r shl 3) or 0); set.add((r shl 3) or 3)
            }
        }
        return set
    }

    private fun updateLearnedTemplatesIncremental(
        stats: Array<SquareStats>,
        board: ChessBoard,
        affected: Set<Int>
    ) {
        for (sqIdx in affected) {
            val key = templateKey(board.pieceAtIndex(sqIdx), sqIdx)
            val list = learnedTemplates.getOrPut(key) { ArrayList(4) }
            if (list.size < 4) list.add(stats[sqIdx])
        }
    }

    /**
     * Masks out pixels that match our own vivid overlay arrows (#22C55E, #F97316, #3B82F6, #EF4444)
     * so drawn arrows NEVER corrupt piece-edge energy or cause move freezes.
     */
    private fun isLikelyOverlayArrowPixel(r: Int, g: Int, b: Int): Boolean {
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val sat = maxC - minC
        if (sat < 55) return false // Chess pieces & board squares are much lower saturation

        // Blue (Stockfish #3B82F6)
        if (b > r + 40 && b > 130) return true
        // Orange (Maia 2 #F97316)
        if (r > 165 && g in 70..165 && b < 95) return true
        // Red (Threat #EF4444)
        if (r > 165 && g < 100 && b < 100) return true
        // Vivid Green (Maia 1 #22C55E — brighter & more saturated than Chess.com green #769656)
        if (g > 155 && g > r + 45 && b in 45..135) return true
        return false
    }

    private fun extractCleanSquareStats(boardBitmap: Bitmap, isFlipped: Boolean): Array<SquareStats> {
        val targetSide = PATCH_SIZE * 8
        val scaled = Bitmap.createScaledBitmap(boardBitmap, targetSide, targetSide, true)
        val allPixels = IntArray(targetSide * targetSide)
        return try {
            scaled.getPixels(allPixels, 0, targetSide, 0, 0, targetSide, targetSide)
            val out = arrayOfNulls<SquareStats>(64)

            for (row in 0 until 8) {
                for (col in 0 until 8) {
                    val luma = IntArray(PATCH_SIZE * PATCH_SIZE)
                    val isArrow = BooleanArray(PATCH_SIZE * PATCH_SIZE)
                    val baseY = row * PATCH_SIZE
                    val baseX = col * PATCH_SIZE

                    var cornerR = 0f; var cornerG = 0f; var cornerB = 0f; var cornerCount = 0
                    for (py in 0 until PATCH_SIZE) {
                        val rowOffset = (baseY + py) * targetSide + baseX
                        for (px in 0 until PATCH_SIZE) {
                            val p = allPixels[rowOffset + px]
                            val r = (p ushr 16) and 0xFF
                            val g = (p ushr 8) and 0xFF
                            val b = p and 0xFF
                            val idx = py * PATCH_SIZE + px
                            luma[idx] = (r * 77 + g * 150 + b * 29) ushr 8
                            isArrow[idx] = isLikelyOverlayArrowPixel(r, g, b)

                            if ((px <= 2 || px >= PATCH_SIZE - 3) && (py <= 2 || py >= PATCH_SIZE - 3)) {
                                if (!isArrow[idx]) {
                                    cornerR += r; cornerG += g; cornerB += b; cornerCount++
                                }
                            }
                        }
                    }

                    val cornerLuma = if (cornerCount > 0) {
                        ((cornerR / cornerCount) * 0.299f + (cornerG / cornerCount) * 0.587f + (cornerB / cornerCount) * 0.114f)
                    } else 128f
                    // Warm yellow-olive tint score (detects Chess.com & Lichess last-move highlights)
                    val tint = if (cornerCount > 0) {
                        ((cornerR + cornerG) / (2f * cornerCount)) - (cornerB / cornerCount)
                    } else 0f

                    var strongEdgeSum = 0f
                    var validCount = 0
                    for (py in 3 until PATCH_SIZE - 3) {
                        val rowIdx = py * PATCH_SIZE
                        for (px in 3 until PATCH_SIZE - 3) {
                            val idx = rowIdx + px
                            if (isArrow[idx] || isArrow[idx - 1] || isArrow[idx + 1] ||
                                isArrow[idx - PATCH_SIZE] || isArrow[idx + PATCH_SIZE]
                            ) {
                                continue
                            }
                            val gx = abs(luma[idx + 1] - luma[idx - 1])
                            val gy = abs(luma[idx + PATCH_SIZE] - luma[idx - PATCH_SIZE])
                            val mag = gx + gy
                            if (mag > 26) strongEdgeSum += mag
                            validCount++
                        }
                    }

                    val edgeEnergy = if (validCount >= 24) strongEdgeSum / validCount else 0f
                    val relLuma = IntArray(luma.size) { i -> (luma[i] - cornerLuma).toInt() }

                    val rank = if (isFlipped) row else 7 - row
                    val file = if (isFlipped) 7 - col else col
                    val sqIdx = (rank shl 3) or file
                    out[sqIdx] = SquareStats(
                        edgeEnergy = edgeEnergy,
                        hueTintShift = tint,
                        luma = relLuma
                    )
                }
            }
            @Suppress("UNCHECKED_CAST")
            out as Array<SquareStats>
        } finally {
            scaled.recycle()
        }
    }

    private fun normalizedPatchDiff(a: SquareStats, b: SquareStats): Double {
        var sumAbs = 0L
        var count = 0
        for (y in 4 until PATCH_SIZE - 4) {
            val row = y * PATCH_SIZE
            for (x in 4 until PATCH_SIZE - 4) {
                sumAbs += abs(a.luma[row + x] - b.luma[row + x])
                count++
            }
        }
        return sumAbs.toDouble() / count.coerceAtLeast(1)
    }

    private fun templateKey(piece: Piece?, sqIdx: Int): String {
        if (piece == null) {
            val isLight = ((sqIdx ushr 3) + (sqIdx and 7)) % 2 == 1
            return if (isLight) "EMPTY_L" else "EMPTY_D"
        }
        return piece.toFenChar().toString()
    }

    private fun parseTemplateKey(key: String): Piece? {
        if (key.startsWith("EMPTY")) return null
        return Piece.fromFenChar(key[0])
    }

    companion object {
        private const val PATCH_SIZE = 24
        private const val MIN_VACATE_ENERGY_DROP = 5.2f
        private const val MIN_ARRIVE_ENERGY_RISE = 4.2f
        private const val MIN_CAPTURE_SILHOUETTE_DIFF = 15.0
    }
}
