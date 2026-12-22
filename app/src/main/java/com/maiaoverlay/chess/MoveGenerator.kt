package com.maiaoverlay.chess

/**
 * Pure-Kotlin legal chess move generator supporting all standard rules:
 * pawn pushes/captures/en-passant/promotions, sliding pieces, knights,
 * kings, and kingside/queenside castling with check verification.
 */
object MoveGenerator {

    private val KNIGHT_OFFSETS = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
    )
    private val BISHOP_DIRS = arrayOf(
        intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1)
    )
    private val ROOK_DIRS = arrayOf(
        intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1)
    )
    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS

    fun generateLegalMoves(board: ChessBoard): List<Move> {
        val side = board.sideToMove
        val pseudoLegal = ArrayList<Move>(48)

        for (sqIndex in 0 until 64) {
            val piece = board.pieceAtIndex(sqIndex) ?: continue
            if (piece.color != side) continue
            val from = Square(sqIndex)

            when (piece.type) {
                PieceType.PAWN -> generatePawnMoves(board, from, side, pseudoLegal)
                PieceType.KNIGHT -> generateLeaperMoves(board, from, side, KNIGHT_OFFSETS, pseudoLegal)
                PieceType.BISHOP -> generateSliderMoves(board, from, side, BISHOP_DIRS, pseudoLegal)
                PieceType.ROOK -> generateSliderMoves(board, from, side, ROOK_DIRS, pseudoLegal)
                PieceType.QUEEN -> generateSliderMoves(board, from, side, QUEEN_DIRS, pseudoLegal)
                PieceType.KING -> generateKingMoves(board, from, side, pseudoLegal)
            }
        }

        // Filter out moves that leave our own king in check
        val legal = ArrayList<Move>(pseudoLegal.size)
        for (move in pseudoLegal) {
            val nextBoard = board.applyMove(move)
            if (!nextBoard.isInCheck(side)) {
                legal.add(move)
            }
        }
        return legal
    }

    private fun generatePawnMoves(
        board: ChessBoard,
        from: Square,
        side: Color,
        out: MutableList<Move>
    ) {
        val dir = if (side == Color.WHITE) 1 else -1
        val startRank = if (side == Color.WHITE) 1 else 6
        val promoRank = if (side == Color.WHITE) 7 else 0

        val f = from.file
        val r = from.rank
        val oneStepRank = r + dir

        if (oneStepRank in 0..7) {
            // Single forward push
            if (board.pieceAt(f, oneStepRank) == null) {
                val to = Square.of(f, oneStepRank)
                addPawnMove(from, to, oneStepRank == promoRank, out)

                // Double push from starting rank
                val twoStepRank = r + 2 * dir
                if (r == startRank && board.pieceAt(f, twoStepRank) == null) {
                    out.add(Move(from, Square.of(f, twoStepRank)))
                }
            }

            // Diagonal captures and en passant
            for (df in intArrayOf(-1, 1)) {
                val cf = f + df
                if (cf !in 0..7) continue
                val targetSq = Square.of(cf, oneStepRank)
                val targetPiece = board.pieceAt(cf, oneStepRank)
                if (targetPiece != null && targetPiece.color != side) {
                    addPawnMove(from, targetSq, oneStepRank == promoRank, out)
                } else if (board.enPassantSquare == targetSq) {
                    out.add(Move(from, targetSq))
                }
            }
        }
    }

    private fun addPawnMove(from: Square, to: Square, isPromotion: Boolean, out: MutableList<Move>) {
        if (isPromotion) {
            for (promo in PieceType.PROMOTIONS) {
                out.add(Move(from, to, promo))
            }
        } else {
            out.add(Move(from, to))
        }
    }

    private fun generateLeaperMoves(
        board: ChessBoard,
        from: Square,
        side: Color,
        offsets: Array<IntArray>,
        out: MutableList<Move>
    ) {
        val f = from.file
        val r = from.rank
        for (o in offsets) {
            val nf = f + o[0]
            val nr = r + o[1]
            if (nf in 0..7 && nr in 0..7) {
                val target = board.pieceAt(nf, nr)
                if (target == null || target.color != side) {
                    out.add(Move(from, Square.of(nf, nr)))
                }
            }
        }
    }

    private fun generateSliderMoves(
        board: ChessBoard,
        from: Square,
        side: Color,
        dirs: Array<IntArray>,
        out: MutableList<Move>
    ) {
        val f0 = from.file
        val r0 = from.rank
        for (d in dirs) {
            var f = f0 + d[0]
            var r = r0 + d[1]
            while (f in 0..7 && r in 0..7) {
                val target = board.pieceAt(f, r)
                if (target == null) {
                    out.add(Move(from, Square.of(f, r)))
                } else {
                    if (target.color != side) {
                        out.add(Move(from, Square.of(f, r)))
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }
    }

    private fun generateKingMoves(
        board: ChessBoard,
        from: Square,
        side: Color,
        out: MutableList<Move>
    ) {
        val f = from.file
        val r = from.rank
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val nf = f + df
                val nr = r + dr
                if (nf in 0..7 && nr in 0..7) {
                    val target = board.pieceAt(nf, nr)
                    if (target == null || target.color != side) {
                        out.add(Move(from, Square.of(nf, nr)))
                    }
                }
            }
        }

        // Castling
        val enemy = side.opposite()
        val homeRank = if (side == Color.WHITE) 0 else 7
        if (from.file == 4 && from.rank == homeRank && !board.isSquareAttacked(from, enemy)) {
            val canKingSide = if (side == Color.WHITE) {
                board.castlingRights.whiteKingSide
            } else {
                board.castlingRights.blackKingSide
            }
            if (canKingSide) {
                val fSq = Square.of(5, homeRank)
                val gSq = Square.of(6, homeRank)
                val rook = board.pieceAt(7, homeRank)
                if (rook?.color == side && rook.type == PieceType.ROOK &&
                    board.pieceAt(fSq) == null &&
                    board.pieceAt(gSq) == null &&
                    !board.isSquareAttacked(fSq, enemy) &&
                    !board.isSquareAttacked(gSq, enemy)
                ) {
                    out.add(Move(from, gSq))
                }
            }

            val canQueenSide = if (side == Color.WHITE) {
                board.castlingRights.whiteQueenSide
            } else {
                board.castlingRights.blackQueenSide
            }
            if (canQueenSide) {
                val dSq = Square.of(3, homeRank)
                val cSq = Square.of(2, homeRank)
                val bSq = Square.of(1, homeRank)
                val rook = board.pieceAt(0, homeRank)
                if (rook?.color == side && rook.type == PieceType.ROOK &&
                    board.pieceAt(dSq) == null &&
                    board.pieceAt(cSq) == null &&
                    board.pieceAt(bSq) == null &&
                    !board.isSquareAttacked(dSq, enemy) &&
                    !board.isSquareAttacked(cSq, enemy)
                ) {
                    out.add(Move(from, cSq))
                }
            }
        }
    }
}
