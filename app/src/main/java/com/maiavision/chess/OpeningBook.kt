package com.maiavision.chess

/**
 * Built-in offline ECO Opening Book covering the most common chess openings
 * by UCI move prefix. Zero internet required, instant lookup.
 */
object OpeningBook {

    data class BookChoice(val move: Move, val displayName: String, val weight: Int)

    private data class Entry(val uciPrefix: String, val eco: String, val name: String)

    private val ENTRIES: List<Entry> = listOf(
        // 1. e4 openings
        Entry("e2e4 e7e5 g1f3 b8c6 f1b5 a7a6", "C70", "Ruy Lopez: Morphy"),
        Entry("e2e4 e7e5 g1f3 b8c6 f1b5", "C60", "Ruy Lopez"),
        Entry("e2e4 e7e5 g1f3 b8c6 f1c4 f8c5", "C50", "Giuoco Piano"),
        Entry("e2e4 e7e5 g1f3 b8c6 f1c4 g8f6", "C55", "Two Knights Defense"),
        Entry("e2e4 e7e5 g1f3 b8c6 f1c4", "C50", "Italian Game"),
        Entry("e2e4 e7e5 g1f3 b8c6 d2d4", "C44", "Scotch Game"),
        Entry("e2e4 e7e5 g1f3 g8f6", "C42", "Petrov Defense"),
        Entry("e2e4 e7e5 f2f4", "C30", "King's Gambit"),
        Entry("e2e4 e7e5 b1c3", "C25", "Vienna Game"),
        Entry("e2e4 e7e5", "C20", "Open Game"),

        // Sicilian
        Entry("e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6", "B90", "Sicilian Najdorf"),
        Entry("e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 g7g6", "B70", "Sicilian Dragon"),
        Entry("e2e4 c7c5 g1f3 d7d6", "B50", "Sicilian Defense"),
        Entry("e2e4 c7c5 g1f3 b8c6", "B30", "Sicilian: Nc6"),
        Entry("e2e4 c7c5 g1f3 e7e6", "B40", "Sicilian: e6"),
        Entry("e2e4 c7c5 c2c3", "B22", "Sicilian Alapin"),
        Entry("e2e4 c7c5 b1c3", "B23", "Closed Sicilian"),
        Entry("e2e4 c7c5", "B20", "Sicilian Defense"),

        // French / Caro-Kann / Scandinavian / Pirc
        Entry("e2e4 e7e6 d2d4 d7d5 b1c3", "C10", "French Defense"),
        Entry("e2e4 e7e6 d2d4 d7d5 e4e5", "C02", "French Advance"),
        Entry("e2e4 e7e6 d2d4 d7d5 e4d5", "C01", "French Exchange"),
        Entry("e2e4 e7e6", "C00", "French Defense"),
        Entry("e2e4 c7c6 d2d4 d7d5 e4e5", "B12", "Caro-Kann Advance"),
        Entry("e2e4 c7c6 d2d4 d7d5", "B12", "Caro-Kann Defense"),
        Entry("e2e4 c7c6", "B10", "Caro-Kann Defense"),
        Entry("e2e4 d7d5 e4d5 d8d5", "B01", "Scandinavian Defense"),
        Entry("e2e4 d7d5", "B01", "Scandinavian Defense"),
        Entry("e2e4 d7d6 d2d4 g8f6", "B07", "Pirc Defense"),
        Entry("e2e4 g7g6", "B06", "Modern Defense"),

        // 1. d4 openings
        Entry("d2d4 d7d5 c2c4 e7e6 b1c3 g8f6", "D30", "Queen's Gambit Declined"),
        Entry("d2d4 d7d5 c2c4 d5c4", "D20", "Queen's Gambit Accepted"),
        Entry("d2d4 d7d5 c2c4 c7c6", "D10", "Slav Defense"),
        Entry("d2d4 d7d5 c2c4", "D06", "Queen's Gambit"),
        Entry("d2d4 d7d5 c1f4", "D00", "London System"),
        Entry("d2d4 d7d5 g1f3 g8f6 c1f4", "D02", "London System"),
        Entry("d2d4 g8f6 c2c4 g7g6 b1c3 f8g7", "E60", "King's Indian Defense"),
        Entry("d2d4 g8f6 c2c4 g7g6 b1c3 d7d5", "D80", "Grünfeld Defense"),
        Entry("d2d4 g8f6 c2c4 e7e6 b1c3 f8b4", "E20", "Nimzo-Indian Defense"),
        Entry("d2d4 g8f6 c2c4 e7e6 g1f3 b7b6", "E12", "Queen's Indian Defense"),
        Entry("d2d4 g8f6 c1f4", "A45", "London System"),
        Entry("d2d4 f7f5", "A80", "Dutch Defense"),
        Entry("d2d4 d7d5", "D00", "Queen's Pawn Game"),
        Entry("d2d4 g8f6", "A45", "Indian Defense"),

        // Flank openings
        Entry("c2c4", "A10", "English Opening"),
        Entry("g1f3", "A04", "Réti Opening"),
        Entry("b2b3", "A01", "Nimzo-Larsen Attack"),
        Entry("f2f4", "A02", "Bird's Opening")
    ).sortedByDescending { it.uciPrefix.length }

    private data class WeightedBookTarget(val uci: String, val weight: Int, val name: String)

    /** Precomputed prefix -> weighted legal next-move candidates. Lookup is O(1). */
    private val weightedNextMoves: Map<String, List<WeightedBookTarget>> by lazy {
        val buckets = HashMap<String, MutableList<Triple<String, String, Int>>>()
        for (entry in ENTRIES) {
            val tokens = entry.uciPrefix.split(' ')
            val maxPrefix = minOf(tokens.size - 1, 11)
            for (depth in 0..maxPrefix) {
                val prefix = tokens.take(depth).joinToString(" ")
                val list = buckets.getOrPut(prefix) { mutableListOf() }
                val idx = list.indexOfFirst { it.first == tokens[depth] }
                val addWeight = if (depth == 0) 3 else 2
                if (idx >= 0) {
                    val old = list[idx]
                    list[idx] = Triple(old.first, old.second, old.third + addWeight)
                } else {
                    list.add(Triple(tokens[depth], entry.name, addWeight))
                }
            }
        }
        buckets.mapValues { (_, values) ->
            values.map { (uci, name, weight) -> WeightedBookTarget(uci, weight, name) }
        }
    }

    /** True when recorded UCI history really leads to the current board (prevents midgame root-book mistakes). */
    fun historyMatchesBoard(uciMoves: List<String>, board: ChessBoard): Boolean {
        return try {
            var cursor = ChessBoard.startingPosition()
            for (uci in uciMoves.take(12)) {
                val move = Move.fromUci(uci) ?: return false
                cursor = cursor.applyMove(move)
            }
            cursor.sideToMove == board.sideToMove && cursor.matchesPiecePlacement(board.copyPieces())
        } catch (_: Exception) {
            false
        }
    }

    fun prewarm() {
        // Force lazy weighted map construction before the first bullet turn.
        weightedNextMoves.size
    }

    fun selectBookMove(
        uciMoves: List<String>,
        board: ChessBoard,
        legalMoves: List<Move>,
        humanVariation: Boolean,
        random: kotlin.random.Random = kotlin.random.Random.Default,
        maxPlies: Int = 12
    ): BookChoice? {
        if (uciMoves.size >= maxPlies) return null
        if (!historyMatchesBoard(uciMoves, board)) return null
        val prefix = uciMoves.joinToString(" ")
        val options = weightedNextMoves[prefix] ?: return null
        val legalByUci = legalMoves.associateBy { it.toUci() }
        val pool = options.mapNotNull { option ->
            legalByUci[option.uci]?.let { move -> Triple(move, option.weight, option.name) }
        }
        if (pool.isEmpty()) return null
        val chosen = if (!humanVariation || pool.size == 1) {
            pool.maxByOrNull { it.second }!!
        } else {
            val total = pool.sumOf { it.second }.coerceAtLeast(1)
            var ticket = random.nextInt(total)
            var picked = pool.last()
            for (candidate in pool) {
                ticket -= candidate.second
                if (ticket < 0) { picked = candidate; break }
            }
            picked
        }
        val name = lookup(uciMoves + chosen.first.toUci()) ?: "${chosen.third}"
        return BookChoice(chosen.first, name, chosen.second)
    }

    fun lookup(uciMoves: List<String>): String? {
        if (uciMoves.isEmpty()) return null
        val line = uciMoves.joinToString(" ")
        val match = ENTRIES.firstOrNull { line == it.uciPrefix || line.startsWith(it.uciPrefix + " ") }
        return match?.let { "${it.eco} • ${it.name}" }
    }
}
