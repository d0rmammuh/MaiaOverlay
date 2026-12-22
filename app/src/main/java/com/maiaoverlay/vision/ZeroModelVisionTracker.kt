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
 * MaiaOverlay v4.0 Zero-Stuck Vision Tracker.
 *
 * Permanently eliminates mid-game freezes:
 * 1. **Always-Clean Baseline Support (`updateCleanBaseline`):** Called by the service
 *    after every confirmed move with `arrowOverlay` briefly hidden (~50ms), so drawn
 *    arrows are NEVER baked into reference stats on ANY move.
 * 2. **1-Ply + Automatic 2-Ply Catch-Up Search:** If both players move quickly between
 *    polls (or 1 move is missed mid-animation), runs a fast 2-ply beam search to catch
 *    back up immediately instead of locking up forever!
 * 3. **Dual-Signal Occupancy + Last-Move Highlight Tint:** Detects Chess.com/Lichess
 *    yellow-olive last-move highlights alongside arrow-masked silhouette edge energy.
 */
class ZeroModelVisionTracker {

    private data class SquareStats(
        val edgeEnergy: Float,
        val hueTintShift: Float,
        val luma: IntArray
    )

    private var baselineStats: Array<SquareStats>? = null
    private val learnedTemplates = HashMap<String, MutableList<SquareStats>>()

    private var requiredConfirmFrames: Int = 1
    private var pendingCandidateMoves: List<Move>? = null
    private var pendingConfirmCount: Int = 0
    private var lastRawDiffStreak: Int = 0

    fun setConfirmFrames(frames: Int) {
        requiredConfirmFrames = frames.coerceIn(1, 2)
    }

    fun reset() {
        baselineStats = null
        learnedTemplates.clear()
        pendingCandidateMoves = null
        pendingConfirmCount = 0
        lastRawDiffStreak = 0
    }

    /**
     * MUST be called with a CLEAN board Bitmap (arrowOverlay temporarily INVISIBLE).
     */
    fun learnTemplates(boardBitmap: Bitmap, board: ChessBoard, isFlipped: Boolean) {
        val stats = extractCleanSquareStats(boardBitmap, isFlipped)
        baselineStats = stats
        pendingCandidateMoves = null
        pendingConfirmCount = 0
        lastRawDiffStreak = 0
        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx)
            val key = templateKey(piece, sqIdx)
            val list = learnedTemplates.getOrPut(key) { ArrayList(4) }
            if (list.size < 4) list.add(stats[sqIdx])
        }
    }

    /**
     * Updates the reference baseline with a freshly captured arrow-free Bitmap
     * after a move is confirmed so arrows never accumulate into baselineStats.
     */
    fun updateCleanBaseline(boardBitmap: Bitmap, board: ChessBoard, isFlipped: Boolean) {
        val stats = extractCleanSquareStats(boardBitmap, isFlipped)
        baselineStats = stats
        pendingCandidateMoves = null
        pendingConfirmCount = 0
        lastRawDiffStreak = 0
        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx)
            val key = templateKey(piece, sqIdx)
            val list = learnedTemplates.getOrPut(key) { ArrayList(4) }
            if (list.size < 4) list.add(stats[sqIdx])
        }
    }

    /**
     * Detects a legal 1-ply move — or falls back to a fast 2-ply catch-up sequence
     * when two moves happen rapidly between frames.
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
        val tintDelta = FloatArray(64) { idx -> (curr[idx].hueTintShift - prev[idx].hueTintShift).coerceAtLeast(0f) }

        var vacatedCount = 0
        var changedCount = 0
        for (i in 0 until 64) {
            if (wasOccupied[i] && (!isNowOccupied[i] || energyDrop[i] > MIN_VACATE_ENERGY_DROP)) {
                vacatedCount++
            }
            if (wasOccupied[i] != isNowOccupied[i] || patchDiff[i] > 18.0 || tintDelta[i] > 14.0f) {
                changedCount++
            }
        }

        if (vacatedCount == 0 && changedCount < 2) {
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            lastRawDiffStreak = 0
            return null
        }

        // --- Stage 1: Try exact 1-ply legal move match ---
        val onePlyResult = findBestOnePlyMove(
            board = currentBoard,
            legalMoves = legalMoves,
            wasOccupied = wasOccupied,
            isNowOccupied = isNowOccupied,
            energyDrop = energyDrop,
            energyRise = energyRise,
            patchDiff = patchDiff,
            tintDelta = tintDelta
        )

        var candidateList: List<Move>? = onePlyResult?.let { listOf(it) }

        // --- Stage 2: Automatic 2-ply catch-up if 1-ply failed & multiple squares changed ---
        if (candidateList == null && (vacatedCount >= 2 || changedCount >= 3)) {
            lastRawDiffStreak++
            if (lastRawDiffStreak >= 1) {
                candidateList = findBestTwoPlySequence(
                    board = currentBoard,
                    legalMoves = legalMoves,
                    isNowOccupied = isNowOccupied,
                    energyDrop = energyDrop,
                    energyRise = energyRise,
                    patchDiff = patchDiff,
                    tintDelta = tintDelta
                )
            }
        } else {
            lastRawDiffStreak = 0
        }

        if (candidateList == null) {
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            return null
        }

        if (pendingCandidateMoves == candidateList) {
            pendingConfirmCount++
        } else {
            pendingCandidateMoves = candidateList
            pendingConfirmCount = 1
        }

        val needed = if (candidateList.size == 2) 1 else requiredConfirmFrames
        if (pendingConfirmCount >= needed) {
            var nextBoard = currentBoard
            val allAffected = HashSet<Int>(8)
            for (m in candidateList) {
                allAffected.addAll(affectedSquaresForMove(nextBoard, m))
                nextBoard = nextBoard.applyMove(m)
            }
            baselineStats = curr
            pendingCandidateMoves = null
            pendingConfirmCount = 0
            lastRawDiffStreak = 0
            updateLearnedTemplatesIncremental(curr, nextBoard, allAffected)
            return candidateList
        }

        return null
    }

    private fun findBestOnePlyMove(
        board: ChessBoard,
        legalMoves: List<Move>,
        wasOccupied: BooleanArray,
        isNowOccupied: BooleanArray,
        energyDrop: FloatArray,
        energyRise: FloatArray,
        patchDiff: DoubleArray,
        tintDelta: FloatArray
    ): Move? {
        var bestMove: Move? = null
        var bestScore = Double.NEGATIVE_INFINITY
        var secondScore = Double.NEGATIVE_INFINITY

        for (move in legalMoves) {
            val fromIdx = move.from.index
            val toIdx = move.to.index
            val isCapture = board.pieceAtIndex(toIdx) != null

            val hasHighlightMatch = tintDelta[fromIdx] > 10.0f || tintDelta[toIdx] > 10.0f
            val minDrop = if (hasHighlightMatch) MIN_VACATE_ENERGY_DROP * 0.65f else MIN_VACATE_ENERGY_DROP

            // Origin MUST genuinely lose piece silhouette energy (highlight alone cannot fake departure)
            if (energyDrop[fromIdx] < minDrop) continue
            if (isNowOccupied[fromIdx] && energyDrop[fromIdx] < minDrop * 1.35f) continue

            // Destination MUST actually look occupied for non-captures (fixes phantom Ne2 on empty e2!)
            if (!isCapture && !isNowOccupied[toIdx]) continue
            if (!isCapture && energyRise[toIdx] < MIN_ARRIVE_ENERGY_RISE * 0.80f) continue
            if (isCapture && patchDiff[toIdx] < MIN_CAPTURE_SILHOUETTE_DIFF) continue

            val affected = affectedSquaresForMove(board, move)
            var badFlips = 0
            for (i in 0 until 64) {
                if (i !in affected && wasOccupied[i] != isNowOccupied[i]) badFlips++
            }
            if (badFlips > 1) continue

            // Castling check
            val moving = board.pieceAtIndex(fromIdx)
            if (moving?.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
                val r = move.from.rank
                val rookFrom = if (move.to.file == 6) (r shl 3) or 7 else (r shl 3) or 0
                val rookTo = if (move.to.file == 6) (r shl 3) or 5 else (r shl 3) or 3
                if (energyDrop[rookFrom] < MIN_VACATE_ENERGY_DROP * 0.6f &&
                    energyRise[rookTo] < MIN_ARRIVE_ENERGY_RISE * 0.6f
                ) {
                    continue
                }
            }

            val tintBonus = (tintDelta[fromIdx] + tintDelta[toIdx]) * 0.85
            var score = energyDrop[fromIdx].toDouble() +
                (if (isCapture) patchDiff[toIdx] * 0.50 else energyRise[toIdx].toDouble()) +
                tintBonus - badFlips * 36.0
            if (move.promotion == PieceType.QUEEN) score += 8.0

            if (score > bestScore) {
                secondScore = bestScore
                bestScore = score
                bestMove = move
            } else if (score > secondScore) {
                secondScore = score
            }
        }

        if (bestMove == null) return null
        if (bestScore < 10.0) return null
        if (secondScore > Double.NEGATIVE_INFINITY && (bestScore - secondScore) < 2.2) return null
        return bestMove
    }

    /**
     * Fast 2-ply catch-up beam search when two moves happened between captures.
     * Pre-filters candidate first moves to those touching changed/vacated squares.
     */
    private fun findBestTwoPlySequence(
        board: ChessBoard,
        legalMoves: List<Move>,
        isNowOccupied: BooleanArray,
        energyDrop: FloatArray,
        energyRise: FloatArray,
        patchDiff: DoubleArray,
        tintDelta: FloatArray
    ): List<Move>? {
        val candidateM1 = legalMoves
            .map { m ->
                val f = m.from.index
                val t = m.to.index
                val s = energyDrop[f] + energyRise[t] + patchDiff[t].toFloat() * 0.4f + tintDelta[f] * 0.5f + tintDelta[t] * 0.5f
                m to s
            }
            .sortedByDescending { it.second }
            .take(10)
            .map { it.first }

        var bestPair: List<Move>? = null
        var bestMismatch = Int.MAX_VALUE
        var bestScore = Double.NEGATIVE_INFINITY

        for (m1 in candidateM1) {
            val b1 = board.applyMove(m1)
            val m2List = MoveGenerator.generateLegalMoves(b1)
            for (m2 in m2List) {
                val f2 = m2.from.index
                val t2 = m2.to.index
                if (energyDrop[f2] < 3.5f && patchDiff[f2] < 14.0) continue

                val b2 = b1.applyMove(m2)
                var mismatch = 0
                for (i in 0 until 64) {
                    val occ = b2.pieceAtIndex(i) != null
                    if (occ != isNowOccupied[i]) {
                        mismatch++
                        if (mismatch > 2) break
                    }
                }
                if (mismatch > 2) continue

                val score = (
                    energyDrop[m1.from.index] + energyRise[m1.to.index] +
                        energyDrop[f2] + energyRise[t2] +
                        (tintDelta[f2] + tintDelta[t2]) * 0.9 +
                        patchDiff[m1.from.index] * 0.25 + patchDiff[t2] * 0.35 -
                        mismatch * 18.0
                    )

                if (mismatch < bestMismatch || (mismatch == bestMismatch && score > bestScore)) {
                    bestMismatch = mismatch
                    bestScore = score
                    bestPair = listOf(m1, m2)
                }
            }
        }

        return if (bestPair != null && bestScore > 20.0) bestPair else null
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
        val occAvg = if (occCount > 0) occSum / occCount else 15.0f
        return (emptyAvg + (occAvg - emptyAvg) * 0.38f).coerceIn(4.2f, 14.5f)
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

    private fun isLikelyOverlayArrowPixel(r: Int, g: Int, b: Int): Boolean {
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val sat = maxC - minC
        if (sat < 50) return false

        // Blue (Stockfish)
        if (b > r + 35 && b > 120) return true
        // Orange (Maia 2)
        if (r > 160 && g in 65..170 && b < 100) return true
        // Red (Threat)
        if (r > 160 && g < 105 && b < 105) return true
        // Vivid Green (Maia 1 — excludes Chess.com olive #769656)
        if (g > 150 && g > r + 42 && b in 40..145) return true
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

                    val edgeEnergy = if (validCount >= 20) strongEdgeSum / validCount else 0f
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
        private const val MIN_VACATE_ENERGY_DROP = 4.6f
        private const val MIN_ARRIVE_ENERGY_RISE = 3.8f
        private const val MIN_CAPTURE_SILHOUETTE_DIFF = 13.5
    }
}
