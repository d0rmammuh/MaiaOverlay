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
 * Stabilized Zero-Model Chess Vision Tracker (v2.1):
 * Fixes false-positive phantom moves caused by:
 * 1. Our own drawn overlay arrows appearing inside MediaProjection screenshots
 * 2. Chess.com / Lichess tap highlights (yellow squares) & translucent legal-move dots
 *
 * Uses **structural occupancy / piece-edge energy** instead of raw RGB square color:
 * - A tapped empty square with a faint move dot still has LOW edge energy (empty!).
 * - A tapped piece square turned yellow still has HIGH edge energy (piece is still there!).
 * - A real move ALWAYS causes the origin square's edge energy to collapse (occupied -> empty)
 *   AND the destination square to have high edge energy (empty -> occupied, or piece replaced).
 */
class ZeroModelVisionTracker {

    private data class SquareStats(
        val edgeEnergy: Float,      // Strong silhouette edges inside central 70% of square
        val cornerLuma: Float,      // Square background brightness (used to detect last-move tint)
        val luma: IntArray          // Normalized inner grayscale patch (for template & capture diffs)
    )

    private var baselineStats: Array<SquareStats>? = null
    private val learnedTemplates = HashMap<String, MutableList<SquareStats>>()

    /** Squares currently covered by our own drawn overlay arrows (excluded from false triggers). */
    @Volatile
    private var ignoredOverlaySquares: Set<Int> = emptySet()

    // 2-frame confirmation hysteresis to prevent mid-animation glitches
    private var pendingCandidateMoves: List<Move>? = null
    private var pendingConfirmCount: Int = 0

    fun reset() {
        baselineStats = null
        learnedTemplates.clear()
        pendingCandidateMoves = null
        pendingConfirmCount = 0
    }

    fun setIgnoredOverlaySquares(squares: Set<Int>) {
        ignoredOverlaySquares = squares
    }

    fun learnTemplates(boardBitmap: Bitmap, board: ChessBoard, isFlipped: Boolean) {
        val stats = extractAllSquareStats(boardBitmap, isFlipped)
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
     * Detects a genuine legal move from [boardBitmap] using piece-occupancy transitions
     * rather than raw color changes. Requires 2 consecutive matching frames to confirm.
     */
    fun detectLegalMoveFromDiff(
        boardBitmap: Bitmap,
        currentBoard: ChessBoard,
        isFlipped: Boolean
    ): List<Move>? {
        val curr = extractAllSquareStats(boardBitmap, isFlipped)
        val prev = baselineStats
        if (prev == null) {
            learnTemplates(boardBitmap, currentBoard, isFlipped)
            return null
        }

        // Compute adaptive occupancy threshold from current board's genuinely occupied vs empty squares
        val occThreshold = estimateOccupancyThreshold(curr, currentBoard)

        val legalMoves = MoveGenerator.generateLegalMoves(currentBoard)
        if (legalMoves.isEmpty()) return null

        // Precompute per-square occupancy classification & structural diff
        val wasOccupied = BooleanArray(64) { idx -> currentBoard.pieceAtIndex(idx) != null }
        val isNowOccupied = BooleanArray(64) { idx -> curr[idx].edgeEnergy >= occThreshold }
        val energyDrop = FloatArray(64) { idx -> prev[idx].edgeEnergy - curr[idx].edgeEnergy }
        val energyRise = FloatArray(64) { idx -> curr[idx].edgeEnergy - prev[idx].edgeEnergy }
        val patchDiff = DoubleArray(64) { idx -> normalizedPatchDiff(prev[idx], curr[idx]) }

        // If NO square that previously had a piece became clearly empty, nobody moved yet!
        // (This immediately ignores yellow tap highlights, legal-move dots, and our own arrows!)
        var anyRealVacatedSquare = false
        for (i in 0 until 64) {
            if (wasOccupied[i] && !isNowOccupied[i] && energyDrop[i] > MIN_VACATE_ENERGY_DROP) {
                anyRealVacatedSquare = true
                break
            }
        }
        if (!anyRealVacatedSquare) {
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            return null
        }

        // Score every legal 1-ply move by exact occupancy match + structural difference
        var bestMove: Move? = null
        var bestScore = Double.NEGATIVE_INFINITY
        var secondScore = Double.NEGATIVE_INFINITY

        for (move in legalMoves) {
            val fromIdx = move.from.index
            val toIdx = move.to.index
            val isCapture = currentBoard.pieceAtIndex(toIdx) != null

            // Hard requirement 1: origin MUST have vacated (occupied -> empty)
            if (isNowOccupied[fromIdx] || energyDrop[fromIdx] < MIN_VACATE_ENERGY_DROP) continue

            // Hard requirement 2: destination MUST now be occupied
            if (!isNowOccupied[toIdx]) continue

            // Hard requirement 3: for non-captures, destination edge energy must clearly rise
            if (!isCapture && energyRise[toIdx] < MIN_ARRIVE_ENERGY_RISE) continue

            // Hard requirement 4: for captures, destination piece silhouette must change
            if (isCapture && patchDiff[toIdx] < MIN_CAPTURE_SILHOUETTE_DIFF) continue

            // Count unexplained occupancy flips outside this move's affected squares
            val affected = affectedSquaresForMove(currentBoard, move)
            var badFlips = 0
            for (i in 0 until 64) {
                if (i in affected) continue
                if (i in ignoredOverlaySquares) continue
                if (wasOccupied[i] != isNowOccupied[i]) badFlips++
            }
            if (badFlips > 1) continue

            var score = (energyDrop[fromIdx] + (if (isCapture) patchDiff[toIdx] * 0.4 else energyRise[toIdx].toDouble()))
            score -= badFlips * 35.0

            // Prefer Queen promotion when ambiguous
            if (move.promotion == PieceType.QUEEN) score += 8.0

            // Check castling rook transfer requirement
            val moving = currentBoard.pieceAtIndex(fromIdx)
            if (moving?.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
                val r = move.from.rank
                val rookFrom = if (move.to.file == 6) (r shl 3) or 7 else (r shl 3) or 0
                val rookTo = if (move.to.file == 6) (r shl 3) or 5 else (r shl 3) or 3
                if (isNowOccupied[rookFrom] || !isNowOccupied[rookTo]) continue
                score += 25.0
            }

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

        // Require a clear score advantage if multiple candidates matched
        val isAmbiguous = (secondScore > Double.NEGATIVE_INFINITY) && (bestScore - secondScore < 4.0)
        if (isAmbiguous) return null

        val candidateList = listOf(bestMove)
        if (pendingCandidateMoves == candidateList) {
            pendingConfirmCount++
        } else {
            pendingCandidateMoves = candidateList
            pendingConfirmCount = 1
        }

        // Confirm on 2nd consecutive stable frame so nothing ever flickers!
        if (pendingConfirmCount >= 2) {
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
        val curr = extractAllSquareStats(boardBitmap, isFlipped)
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
        var emptySum = 0f
        var emptyCount = 0
        var occSum = 0f
        var occCount = 0
        for (i in 0 until 64) {
            if (i in ignoredOverlaySquares) continue
            if (board.pieceAtIndex(i) == null) {
                emptySum += curr[i].edgeEnergy
                emptyCount++
            } else {
                occSum += curr[i].edgeEnergy
                occCount++
            }
        }
        val emptyAvg = if (emptyCount > 0) emptySum / emptyCount else 2.5f
        val occAvg = if (occCount > 0) occSum / occCount else 18.0f
        return (emptyAvg + (occAvg - emptyAvg) * 0.44f).coerceIn(5.0f, 16.0f)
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

    private fun extractAllSquareStats(boardBitmap: Bitmap, isFlipped: Boolean): Array<SquareStats> {
        val targetSide = PATCH_SIZE * 8
        val scaled = Bitmap.createScaledBitmap(boardBitmap, targetSide, targetSide, true)
        val allPixels = IntArray(targetSide * targetSide)
        return try {
            scaled.getPixels(allPixels, 0, targetSide, 0, 0, targetSide, targetSide)
            val out = arrayOfNulls<SquareStats>(64)

            for (row in 0 until 8) {
                for (col in 0 until 8) {
                    val luma = IntArray(PATCH_SIZE * PATCH_SIZE)
                    val baseY = row * PATCH_SIZE
                    val baseX = col * PATCH_SIZE

                    for (py in 0 until PATCH_SIZE) {
                        val rowOffset = (baseY + py) * targetSide + baseX
                        for (px in 0 until PATCH_SIZE) {
                            val p = allPixels[rowOffset + px]
                            luma[py * PATCH_SIZE + px] =
                                (((p ushr 16) and 0xFF) * 77 + ((p ushr 8) and 0xFF) * 150 + (p and 0xFF) * 29) ushr 8
                        }
                    }

                    // Compute background brightness from corners (unoccluded by pieces/dots)
                    val cornerLuma = (
                        luma[1 * PATCH_SIZE + 1] +
                            luma[1 * PATCH_SIZE + (PATCH_SIZE - 2)] +
                            luma[(PATCH_SIZE - 2) * PATCH_SIZE + 1] +
                            luma[(PATCH_SIZE - 2) * PATCH_SIZE + (PATCH_SIZE - 2)]
                        ) / 4f

                    // Compute strong silhouette edge energy strictly inside central 70% (margin 3..20)
                    // Translucent legal-move dots have gentle gradients (<12) and are ignored!
                    var strongEdgeSum = 0f
                    var innerCount = 0
                    for (py in 4 until PATCH_SIZE - 4) {
                        val rowIdx = py * PATCH_SIZE
                        for (px in 4 until PATCH_SIZE - 4) {
                            val gx = abs(luma[rowIdx + px + 1] - luma[rowIdx + px - 1])
                            val gy = abs(luma[rowIdx + PATCH_SIZE + px] - luma[rowIdx - PATCH_SIZE + px])
                            val mag = gx + gy
                            if (mag > 28) strongEdgeSum += mag
                            innerCount++
                        }
                    }
                    val edgeEnergy = strongEdgeSum / innerCount.coerceAtLeast(1)

                    // Subtract corner background luma so yellow square highlight doesn't look like a move
                    val relLuma = IntArray(luma.size) { i -> (luma[i] - cornerLuma).toInt() }

                    val rank = if (isFlipped) row else 7 - row
                    val file = if (isFlipped) 7 - col else col
                    val sqIdx = (rank shl 3) or file
                    out[sqIdx] = SquareStats(
                        edgeEnergy = edgeEnergy,
                        cornerLuma = cornerLuma,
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
        private const val MIN_VACATE_ENERGY_DROP = 6.5f
        private const val MIN_ARRIVE_ENERGY_RISE = 5.5f
        private const val MIN_CAPTURE_SILHOUETTE_DIFF = 18.0
    }
}
