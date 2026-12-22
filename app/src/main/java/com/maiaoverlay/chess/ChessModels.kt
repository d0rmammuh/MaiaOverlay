package com.maiaoverlay.chess

enum class Color {
    WHITE,
    BLACK;

    fun opposite(): Color = if (this == WHITE) BLACK else WHITE
    fun toFenChar(): Char = if (this == WHITE) 'w' else 'b'

    companion object {
        fun fromFenChar(c: Char): Color = when (c.lowercaseChar()) {
            'w' -> WHITE
            'b' -> BLACK
            else -> throw IllegalArgumentException("Invalid FEN color: $c")
        }
    }
}

enum class PieceType(val fenChar: Char, val promoChar: Char) {
    PAWN('p', 'p'),
    KNIGHT('n', 'n'),
    BISHOP('b', 'b'),
    ROOK('r', 'r'),
    QUEEN('q', 'q'),
    KING('k', 'k');

    companion object {
        val PROMOTIONS = listOf(QUEEN, ROOK, BISHOP, KNIGHT)

        fun fromChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }
    }
}

data class Piece(val color: Color, val type: PieceType) {
    fun toFenChar(): Char = if (color == Color.WHITE) type.fenChar.uppercaseChar() else type.fenChar

    companion object {
        fun fromFenChar(c: Char): Piece? {
            val type = PieceType.fromChar(c) ?: return null
            val color = if (c.isUpperCase()) Color.WHITE else Color.BLACK
            return Piece(color, type)
        }
    }
}

/**
 * 0-based square representation:
 * file: 0..7 ('a'..'h')
 * rank: 0..7 ('1'..'8')
 * index: rank * 8 + file (0 = a1, 7 = h1, 56 = a8, 63 = h8)
 */
@JvmInline
value class Square(val index: Int) {
    val file: Int get() = index and 7
    val rank: Int get() = index ushr 3

    fun toAlgebraic(): String = "${('a' + file)}${('1' + rank)}"

    /**
     * Vertical mirror used by Maia-3 when encoding positions from Black's perspective:
     * rank -> 7 - rank, file unchanged (e.g., e7 <-> e2, a8 <-> a1).
     */
    fun mirrorVertically(): Square = of(file, 7 - rank)

    companion object {
        fun of(file: Int, rank: Int): Square {
            require(file in 0..7 && rank in 0..7) { "Square out of bounds: ($file, $rank)" }
            return Square((rank shl 3) or file)
        }

        fun fromAlgebraic(text: String): Square? {
            if (text.length != 2) return null
            val f = text[0].lowercaseChar() - 'a'
            val r = text[1] - '1'
            if (f !in 0..7 || r !in 0..7) return null
            return of(f, r)
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFenString(): String {
        val sb = StringBuilder(4)
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        val NONE = CastlingRights(false, false, false, false)

        fun fromFenString(s: String): CastlingRights {
            if (s == "-") return NONE
            return CastlingRights(
                whiteKingSide = 'K' in s,
                whiteQueenSide = 'Q' in s,
                blackKingSide = 'k' in s,
                blackQueenSide = 'q' in s
            )
        }
    }
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null
) {
    fun toUci(): String = buildString(5) {
        append(from.toAlgebraic())
        append(to.toAlgebraic())
        if (promotion != null) append(promotion.promoChar)
    }

    fun mirrorVertically(): Move = Move(
        from = from.mirrorVertically(),
        to = to.mirrorVertically(),
        promotion = promotion
    )

    companion object {
        fun fromUci(uci: String): Move? {
            if (uci.length !in 4..5) return null
            val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
            val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
            val promo = if (uci.length == 5) PieceType.fromChar(uci[4]) else null
            if (uci.length == 5 && (promo == null || promo == PieceType.PAWN || promo == PieceType.KING)) {
                return null
            }
            return Move(from, to, promo)
        }
    }
}
