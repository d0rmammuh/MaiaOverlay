package com.maiaoverlay.vision

import android.graphics.Bitmap
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.Piece
import com.maiaoverlay.chess.Square
import kotlin.math.abs

/**
 * Zero-model built-in chess vision engine that works out-of-the-box WITHOUT piece_classifier.onnx:
 * 1. Legal Move Square-Diff Tracking: compares 64 square signatures between consecutive stable
 *    frames and matches the changed squares against all legal 1-ply (and fast 2-ply) chess moves.
 * 2. Self-Learning Piece Templates: automatically captures visual fingerprints of all 12 piece
 *    types + empty light/dark squares from known board positions so Force Sync FEN works offline
 *    on any chess app, board theme, or piece set (Chess.com, Lichess, etc.).
 */
class ZeroModelVisionTracker {

    private data class SquarePatch(
        val luma: IntArray, // PATCH_SIZE * PATCH_SIZE
        val meanLuma: Float,
        val edgeEnergy: Float
    )

    private var lastBoardPatches: Array<SquarePatch>? = null
    private val learnedTemplates = HashMap<String, MutableList<SquarePatch>>()

    fun reset() {
        lastBoardPatches = null
        learnedTemplates.clear()
    }

    /**
     * Learns visual piece/empty templates from a cropped board Bitmap corresponding to a known [board].
     */
    fun learnTemplates(boardBitmap: Bitmap, board: ChessBoard, isFlipped: Boolean) {
        val patches = extractChessSquarePatches(boardBitmap, isFlipped)
        lastBoardPatches = patches
        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx)
            val key = templateKey(piece, sqIdx)
            val list = learnedTemplates.getOrPut(key) { ArrayList(4) }
            if (list.size < 4) {
                list.add(patches[sqIdx])
            }
        }
    }

    /**
     * Detects a legal 1-ply or 2-ply move purely from visual square changes between the previous
     * stable board frame and [boardBitmap], updating [lastBoardPatches] on match.
     */
    fun detectLegalMoveFromDiff(
        boardBitmap: Bitmap,
        currentBoard: ChessBoard,
        isFlipped: Boolean
    ): List<Move>? {
        val currPatches = extractChessSquarePatches(boardBitmap, isFlipped)
        val prevPatches = lastBoardPatches
        if (prevPatches == null) {
            learnTemplates(boardBitmap, currentBoard, isFlipped)
            return null
        }

        // Compute visual MSE change for every square 0..63
        val diffs = DoubleArray(64) { idx -> patchMse(prevPatches[idx], currPatches[idx]) }
        val maxDiff = diffs.maxOrNull() ?: 0.0
        if (maxDiff < MIN_MOVE_SQUARE_MSE) return null

        val legalMoves = MoveGenerator.generateLegalMoves(currentBoard)
        if (legalMoves.isEmpty()) return null

        // 1. Score every 1-ply legal move
        var bestMove: Move? = null
        var bestScore = Double.NEGATIVE_INFINITY
        var secondBestScore = Double.NEGATIVE_INFINITY

        for (move in legalMoves) {
            val affected = affectedSquaresForMove(currentBoard, move)
            val score = scoreAffectedSquares(diffs, affected, currPatches, currentBoard, move)
            if (score > bestScore) {
                secondBestScore = bestScore
                bestScore = score
                bestMove = move
            } else if (score > secondBestScore) {
                secondBestScore = score
            }
        }

        // Require clear winner over background noise and runner-up
        if (bestMove != null && bestScore > MIN_LEGAL_MATCH_SCORE && (bestScore - secondBestScore) > 12.0) {
            val nextBoard = currentBoard.applyMove(bestMove)
            lastBoardPatches = currPatches
            updateLearnedTemplatesIncremental(currPatches, nextBoard, affectedSquaresForMove(currentBoard, bestMove))
            return listOf(bestMove)
        }

        // 2. Check fast 2-ply move pair (e.g., player moved + opponent premoved within one interval)
        val topChangedIndices = diffs.indices.sortedByDescending { diffs[it] }.take(6)
        val activeChanged = topChangedIndices.filter { diffs[it] > MIN_MOVE_SQUARE_MSE * 0.65 }.toSet()
        if (activeChanged.size in 3..6) {
            var bestPair: List<Move>? = null
            var bestPairScore = Double.NEGATIVE_INFINITY
            for (m1 in legalMoves) {
                if (m1.from.index !in activeChanged && m1.to.index !in activeChanged) continue
                val after1 = currentBoard.applyMove(m1)
                val replies = MoveGenerator.generateLegalMoves(after1)
                for (m2 in replies) {
                    val combined = affectedSquaresForMove(currentBoard, m1) + affectedSquaresForMove(after1, m2)
                    val score = scoreCombinedDiff(diffs, combined)
                    if (score > bestPairScore) {
                        bestPairScore = score
                        bestPair = listOf(m1, m2)
                    }
                }
            }
            if (bestPair != null && bestPairScore > MIN_LEGAL_MATCH_SCORE * 1.15) {
                lastBoardPatches = currPatches
                return bestPair
            }
        }

        return null
    }

    /**
     * Reconstructs an 8x8 visual piece matrix using self-learned templates (fallback for Force Sync FEN
     * when piece_classifier.onnx is not installed).
     */
    fun recognizeWithTemplates(boardBitmap: Bitmap, isFlipped: Boolean): Array<Array<Piece?>>? {
        if (learnedTemplates.size < 6) return null
        val chessPatches = extractChessSquarePatches(boardBitmap, isFlipped)
        val visualGrid = Array(8) { arrayOfNulls<Piece>(8) }

        for (sqIdx in 0 until 64) {
            val patch = chessPatches[sqIdx]
            var bestPiece: Piece? = null
            var bestDist = Double.POSITIVE_INFINITY

            for ((key, samples) in learnedTemplates) {
                val piece = parseTemplateKey(key)
                // Only match empty templates of matching square parity (light/dark)
                if (piece == null) {
                    val isLight = ((sqIdx ushr 3) + (sqIdx and 7)) % 2 == 1
                    val keyLight = key.endsWith("_L")
                    if (isLight != keyLight) continue
                }
                for (sample in samples) {
                    val d = patchMse(patch, sample)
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

    private fun scoreAffectedSquares(
        diffs: DoubleArray,
        affected: Set<Int>,
        currPatches: Array<SquarePatch>,
        board: ChessBoard,
        move: Move
    ): Double {
        var affectedMean = 0.0
        for (idx in affected) affectedMean += diffs[idx]
        affectedMean /= affected.size.coerceAtLeast(1)

        // Penalize large unexplained diffs outside affected squares
        var outsideMax = 0.0
        var outsideSum = 0.0
        var outsideCount = 0
        for (i in 0 until 64) {
            if (i !in affected) {
                val d = diffs[i]
                if (d > outsideMax) outsideMax = d
                outsideSum += d
                outsideCount++
            }
        }
        val outsideMean = outsideSum / outsideCount.coerceAtLeast(1)

        // Bonus: origin square should now look empty (lower edge energy than destination square)
        val originEnergy = currPatches[move.from.index].edgeEnergy
        val destEnergy = currPatches[move.to.index].edgeEnergy
        val occupancyBonus = if (destEnergy > originEnergy + 3.0f) 22.0 else -10.0

        // Penalize if the origin square barely changed
        if (diffs[move.from.index] < MIN_MOVE_SQUARE_MSE * 0.5 ||
            diffs[move.to.index] < MIN_MOVE_SQUARE_MSE * 0.5
        ) {
            return -1000.0
        }

        // Promotion disambiguation: default to Queen if visual diff cannot distinguish underpromotion
        val promoBias = when (move.promotion) {
            null -> 0.0
            com.maiaoverlay.chess.PieceType.QUEEN -> 15.0
            else -> 0.0
        }

        return affectedMean - outsideMean * 2.4 - outsideMax * 0.35 + occupancyBonus + promoBias
    }

    private fun scoreCombinedDiff(diffs: DoubleArray, affected: Set<Int>): Double {
        var affectedSum = 0.0
        for (idx in affected) affectedSum += diffs[idx]
        val affectedMean = affectedSum / affected.size.coerceAtLeast(1)

        var outsideSum = 0.0
        var outsideCount = 0
        for (i in 0 until 64) {
            if (i !in affected) {
                outsideSum += diffs[i]
                outsideCount++
            }
        }
        val outsideMean = outsideSum / outsideCount.coerceAtLeast(1)
        return affectedMean - outsideMean * 2.8
    }

    private fun affectedSquaresForMove(board: ChessBoard, move: Move): Set<Int> {
        val set = HashSet<Int>(4)
        set.add(move.from.index)
        set.add(move.to.index)

        val moving = board.pieceAt(move.from)
        if (moving != null) {
            // En passant also clears the captured pawn square
            if (moving.type == com.maiaoverlay.chess.PieceType.PAWN && move.to == board.enPassantSquare) {
                val capRank = if (moving.color == com.maiaoverlay.chess.Color.WHITE) move.to.rank - 1 else move.to.rank + 1
                set.add((capRank shl 3) or move.to.file)
            }
            // Castling also moves the rook
            if (moving.type == com.maiaoverlay.chess.PieceType.KING && abs(move.to.file - move.from.file) == 2) {
                val rank = move.from.rank
                if (move.to.file == 6) {
                    set.add((rank shl 3) or 7)
                    set.add((rank shl 3) or 5)
                } else if (move.to.file == 2) {
                    set.add((rank shl 3) or 0)
                    set.add((rank shl 3) or 3)
                }
            }
        }
        return set
    }

    private fun updateLearnedTemplatesIncremental(
        patches: Array<SquarePatch>,
        board: ChessBoard,
        affected: Set<Int>
    ) {
        for (sqIdx in affected) {
            val key = templateKey(board.pieceAtIndex(sqIdx), sqIdx)
            val list = learnedTemplates.getOrPut(key) { ArrayList(4) }
            if (list.size < 4) list.add(patches[sqIdx])
        }
    }

    private fun extractChessSquarePatches(boardBitmap: Bitmap, isFlipped: Boolean): Array<SquarePatch> {
        val targetSide = PATCH_SIZE * 8
        val scaled = Bitmap.createScaledBitmap(boardBitmap, targetSide, targetSide, true)
        val allPixels = IntArray(targetSide * targetSide)
        return try {
            scaled.getPixels(allPixels, 0, targetSide, 0, 0, targetSide, targetSide)
            val out = arrayOfNulls<SquarePatch>(64)

            for (row in 0 until 8) {
                for (col in 0 until 8) {
                    val luma = IntArray(PATCH_SIZE * PATCH_SIZE)
                    var sum = 0L
                    var edgeSum = 0L
                    val baseY = row * PATCH_SIZE
                    val baseX = col * PATCH_SIZE

                    for (py in 0 until PATCH_SIZE) {
                        val rowOffset = (baseY + py) * targetSide + baseX
                        for (px in 0 until PATCH_SIZE) {
                            val p = allPixels[rowOffset + px]
                            val l = (((p ushr 16) and 0xFF) * 77 + ((p ushr 8) and 0xFF) * 150 + (p and 0xFF) * 29) ushr 8
                            luma[py * PATCH_SIZE + px] = l
                            sum += l
                            if (px in 3 until PATCH_SIZE - 3 && py in 3 until PATCH_SIZE - 3) {
                                edgeSum += abs(l - luma[py * PATCH_SIZE + px - 1])
                            }
                        }
                    }

                    val rank = if (isFlipped) row else 7 - row
                    val file = if (isFlipped) 7 - col else col
                    val sqIdx = (rank shl 3) or file
                    val area = (PATCH_SIZE * PATCH_SIZE).toFloat()
                    out[sqIdx] = SquarePatch(
                        luma = luma,
                        meanLuma = sum / area,
                        edgeEnergy = edgeSum / ((PATCH_SIZE - 6) * (PATCH_SIZE - 6)).toFloat()
                    )
                }
            }
            @Suppress("UNCHECKED_CAST")
            out as Array<SquarePatch>
        } finally {
            scaled.recycle()
        }
    }

    private fun patchMse(a: SquarePatch, b: SquarePatch): Double {
        var sumSq = 0L
        // Focus on inner region (margin 2..13) to ignore square borders and coordinate letters
        for (y in 2 until PATCH_SIZE - 2) {
            val row = y * PATCH_SIZE
            for (x in 2 until PATCH_SIZE - 2) {
                val d = (a.luma[row + x] - b.luma[row + x]).toLong()
                sumSq += d * d
            }
        }
        val innerCount = (PATCH_SIZE - 4) * (PATCH_SIZE - 4)
        return sumSq.toDouble() / innerCount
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
        private const val PATCH_SIZE = 16
        private const val MIN_MOVE_SQUARE_MSE = 95.0
        private const val MIN_LEGAL_MATCH_SCORE = 70.0
    }
}
