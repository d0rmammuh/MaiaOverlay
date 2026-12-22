package com.maiaoverlay.chess

/**
 * Immutable chess position representation supporting full FEN parsing/export,
 * legal move application, attack queries, and visual screen-grid coordinate mapping.
 */
class ChessBoard(
    private val squares: Array<Piece?>,
    val sideToMove: Color = Color.WHITE,
    val castlingRights: CastlingRights = CastlingRights(),
    val enPassantSquare: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1
) {
    init {
        require(squares.size == 64) { "ChessBoard requires exactly 64 squares" }
    }

    fun pieceAt(square: Square): Piece? = squares[square.index]
    fun pieceAt(file: Int, rank: Int): Piece? = squares[(rank shl 3) or file]
    fun pieceAtIndex(index: Int): Piece? = squares[index]

    fun copyPieces(): Array<Piece?> = squares.copyOf()

    fun findKing(color: Color): Square? {
        for (i in 0 until 64) {
            val p = squares[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square(i)
            }
        }
        return null
    }

    fun isInCheck(color: Color): Boolean {
        val kingSq = findKing(color) ?: return false
        return isSquareAttacked(kingSq, color.opposite())
    }

    fun isSquareAttacked(target: Square, byColor: Color): Boolean {
        val tf = target.file
        val tr = target.rank

        // 1. Pawn attacks
        val pawnRank = if (byColor == Color.WHITE) tr - 1 else tr + 1
        if (pawnRank in 0..7) {
            if (tf - 1 >= 0) {
                val p = pieceAt(tf - 1, pawnRank)
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
            }
            if (tf + 1 <= 7) {
                val p = pieceAt(tf + 1, pawnRank)
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
            }
        }

        // 2. Knight attacks
        for (offset in KNIGHT_OFFSETS) {
            val nf = tf + offset[0]
            val nr = tr + offset[1]
            if (nf in 0..7 && nr in 0..7) {
                val p = pieceAt(nf, nr)
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // 3. King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val kf = tf + df
                val kr = tr + dr
                if (kf in 0..7 && kr in 0..7) {
                    val p = pieceAt(kf, kr)
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // 4. Orthogonal sliders (Rook / Queen)
        for (dir in ORTHOGONAL_DIRS) {
            var f = tf + dir[0]
            var r = tr + dir[1]
            while (f in 0..7 && r in 0..7) {
                val p = pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += dir[0]
                r += dir[1]
            }
        }

        // 5. Diagonal sliders (Bishop / Queen)
        for (dir in DIAGONAL_DIRS) {
            var f = tf + dir[0]
            var r = tr + dir[1]
            while (f in 0..7 && r in 0..7) {
                val p = pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += dir[0]
                r += dir[1]
            }
        }

        return false
    }

    /**
     * Applies a move (assumed pseudo-legal) and returns the resulting ChessBoard.
     */
    fun applyMove(move: Move): ChessBoard {
        val next = squares.copyOf()
        val movingPiece = next[move.from.index]
            ?: throw IllegalStateException("No piece on ${move.from.toAlgebraic()}")
        val capturedPiece = next[move.to.index]

        var isEnPassantCapture = false
        var newEnPassant: Square? = null

        // Clear origin
        next[move.from.index] = null

        // Handle En Passant capture
        if (movingPiece.type == PieceType.PAWN && move.to == enPassantSquare) {
            val capturedPawnRank = if (movingPiece.color == Color.WHITE) move.to.rank - 1 else move.to.rank + 1
            next[(capturedPawnRank shl 3) or move.to.file] = null
            isEnPassantCapture = true
        }

        // Handle Pawn double push -> set en passant target square
        if (movingPiece.type == PieceType.PAWN && kotlin.math.abs(move.to.rank - move.from.rank) == 2) {
            val epRank = (move.from.rank + move.to.rank) / 2
            newEnPassant = Square.of(move.from.file, epRank)
        }

        // Handle Castling rook transfer
        if (movingPiece.type == PieceType.KING && kotlin.math.abs(move.to.file - move.from.file) == 2) {
            val rank = move.from.rank
            if (move.to.file == 6) {
                // Kingside castle
                next[(rank shl 3) or 5] = next[(rank shl 3) or 7]
                next[(rank shl 3) or 7] = null
            } else if (move.to.file == 2) {
                // Queenside castle
                next[(rank shl 3) or 3] = next[(rank shl 3) or 0]
                next[(rank shl 3) or 0] = null
            }
        }

        // Place moving piece (with promotion if applicable)
        val placedPiece = if (move.promotion != null && movingPiece.type == PieceType.PAWN) {
            Piece(movingPiece.color, move.promotion)
        } else {
            movingPiece
        }
        next[move.to.index] = placedPiece

        // Update castling rights
        var wk = castlingRights.whiteKingSide
        var wq = castlingRights.whiteQueenSide
        var bk = castlingRights.blackKingSide
        var bq = castlingRights.blackQueenSide

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == Color.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        if (move.from.index == 0 || move.to.index == 0) wq = false
        if (move.from.index == 7 || move.to.index == 7) wk = false
        if (move.from.index == 56 || move.to.index == 56) bq = false
        if (move.from.index == 63 || move.to.index == 63) bk = false

        val isCapture = capturedPiece != null || isEnPassantCapture
        val nextHalfMove = if (movingPiece.type == PieceType.PAWN || isCapture) 0 else halfMoveClock + 1
        val nextFullMove = if (sideToMove == Color.BLACK) fullMoveNumber + 1 else fullMoveNumber

        return ChessBoard(
            squares = next,
            sideToMove = sideToMove.opposite(),
            castlingRights = CastlingRights(wk, wq, bk, bq),
            enPassantSquare = newEnPassant,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove
        )
    }

    fun withSideToMove(color: Color): ChessBoard = ChessBoard(
        squares = squares.copyOf(),
        sideToMove = color,
        castlingRights = castlingRights,
        enPassantSquare = null,
        halfMoveClock = halfMoveClock,
        fullMoveNumber = fullMoveNumber
    )

    fun matchesPiecePlacement(otherSquares: Array<Piece?>): Boolean {
        if (otherSquares.size != 64) return false
        for (i in 0 until 64) {
            if (squares[i] != otherSquares[i]) return false
        }
        return true
    }

    fun toFen(): String {
        val sb = StringBuilder(72)
        for (rank in 7 downTo 0) {
            var emptyCount = 0
            for (file in 0..7) {
                val piece = pieceAt(file, rank)
                if (piece == null) {
                    emptyCount++
                } else {
                    if (emptyCount > 0) {
                        sb.append(emptyCount)
                        emptyCount = 0
                    }
                    sb.append(piece.toFenChar())
                }
            }
            if (emptyCount > 0) sb.append(emptyCount)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ')
        sb.append(sideToMove.toFenChar())
        sb.append(' ')
        sb.append(castlingRights.toFenString())
        sb.append(' ')
        sb.append(enPassantSquare?.toAlgebraic() ?: "-")
        sb.append(' ')
        sb.append(halfMoveClock)
        sb.append(' ')
        sb.append(fullMoveNumber)
        return sb.toString()
    }

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        private val KNIGHT_OFFSETS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
        )
        private val ORTHOGONAL_DIRS = arrayOf(
            intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1)
        )
        private val DIAGONAL_DIRS = arrayOf(
            intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1)
        )

        fun startingPosition(): ChessBoard = fromFen(START_FEN)

        fun fromFen(fen: String): ChessBoard {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Invalid FEN (need at least 4 fields): $fen" }

            val board = arrayOfNulls<Piece>(64)
            val ranks = parts[0].split('/')
            require(ranks.size == 8) { "Invalid FEN board placement: ${parts[0]}" }

            for (rIdx in 0..7) {
                val rank = 7 - rIdx
                var file = 0
                for (ch in ranks[rIdx]) {
                    if (ch in '1'..'8') {
                        file += (ch - '0')
                    } else {
                        val piece = Piece.fromFenChar(ch)
                            ?: throw IllegalArgumentException("Invalid FEN piece char: $ch")
                        require(file in 0..7) { "FEN rank overflow in ${ranks[rIdx]}" }
                        board[(rank shl 3) or file] = piece
                        file++
                    }
                }
                require(file == 8) { "FEN rank underflow in ${ranks[rIdx]}" }
            }

            val side = Color.fromFenChar(parts[1][0])
            val castling = CastlingRights.fromFenString(parts[2])
            val ep = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3])
            val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

            return ChessBoard(board, side, castling, ep, halfMove, fullMove)
        }

        /**
         * Maps a visual 8x8 screen grid (row 0 = top of screen, col 0 = left of screen)
         * into a 64-element chess square array (index = rank * 8 + file).
         * - White at bottom (isFlipped = false): row 0 -> rank 7 (8th rank), col 0 -> file 0 (a-file)
         * - Black at bottom (isFlipped = true):  row 0 -> rank 0 (1st rank), col 0 -> file 7 (h-file)
         */
        fun visualGridToSquares(visualGrid: Array<Array<Piece?>>, isFlipped: Boolean): Array<Piece?> {
            require(visualGrid.size == 8) { "Visual grid must have 8 rows" }
            val result = arrayOfNulls<Piece>(64)
            for (row in 0..7) {
                require(visualGrid[row].size == 8) { "Visual grid row $row must have 8 cols" }
                for (col in 0..7) {
                    val rank = if (isFlipped) row else 7 - row
                    val file = if (isFlipped) 7 - col else col
                    result[(rank shl 3) or file] = visualGrid[row][col]
                }
            }
            return result
        }

        /**
         * Converts a chess Square to visual (row, col) coordinates in 0..7 for overlay drawing.
         * row 0 = top of board Rect, col 0 = left of board Rect.
         */
        fun squareToVisualRowCol(square: Square, isFlipped: Boolean): Pair<Int, Int> {
            val row = if (isFlipped) square.rank else 7 - square.rank
            val col = if (isFlipped) 7 - square.file else square.file
            return row to col
        }
    }
}
