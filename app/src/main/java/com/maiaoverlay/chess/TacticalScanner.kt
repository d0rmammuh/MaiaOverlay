package com.maiaoverlay.chess

enum class TacticalMotifType(val symbol: String, val label: String) {
    FORK("⚡", "Fork"),
    PIN("📌", "Pin")
}

data class TacticalMotif(
    val type: TacticalMotifType,
    val square: Square,
    val description: String
)

/**
 * Pure-Kotlin tactical scanner identifying:
 * 1) Hanging/undefended opponent pieces.
 * 2) Tactical Forks (a piece attacking 2+ valuable opponent pieces).
 * 3) Absolute/Relative Pins (opponent piece pinned against King or Queen along a ray).
 */
object TacticalScanner {

    fun findHangingOpponentSquares(board: ChessBoard): Set<Int> {
        val attacker = board.sideToMove
        val victim = attacker.opposite()
        val hanging = HashSet<Int>(4)

        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx) ?: continue
            if (piece.color != victim) continue
            if (piece.type == PieceType.KING) continue

            val sq = Square(sqIdx)
            val isAttacked = board.isSquareAttacked(sq, attacker)
            if (!isAttacked) continue

            val isDefended = board.isSquareAttacked(sq, victim)
            if (!isDefended) {
                hanging.add(sqIdx)
            }
        }
        return hanging
    }

    fun findTacticalMotifs(board: ChessBoard): List<TacticalMotif> {
        val motifs = ArrayList<TacticalMotif>(4)
        val attacker = board.sideToMove
        val victim = attacker.opposite()

        // 1. Detect active Pins against opponent King or Queen
        val orthogonalDirs = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        val diagonalDirs = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))

        for (sqIdx in 0 until 64) {
            val p = board.pieceAtIndex(sqIdx) ?: continue
            if (p.color != attacker) continue
            val dirs = when (p.type) {
                PieceType.ROOK -> orthogonalDirs
                PieceType.BISHOP -> diagonalDirs
                PieceType.QUEEN -> orthogonalDirs + diagonalDirs
                else -> continue
            }
            val startSq = Square(sqIdx)
            for (d in dirs) {
                var f = startSq.file + d[0]
                var r = startSq.rank + d[1]
                var firstVictimSq: Square? = null
                var firstVictimVal = 0
                while (f in 0..7 && r in 0..7) {
                    val target = board.pieceAt(f, r)
                    if (target != null) {
                        if (target.color == attacker) break
                        if (firstVictimSq == null) {
                            if (target.type == PieceType.KING) break
                            firstVictimSq = Square.of(f, r)
                            firstVictimVal = pieceValue(target.type)
                        } else {
                            val behindVal = pieceValue(target.type)
                            if (target.type == PieceType.KING || (target.type == PieceType.QUEEN && behindVal > firstVictimVal)) {
                                motifs.add(
                                    TacticalMotif(
                                        type = TacticalMotifType.PIN,
                                        square = firstVictimSq,
                                        description = "Pinned to ${target.type.name.lowercase()}"
                                    )
                                )
                            }
                            break
                        }
                    }
                    f += d[0]
                    r += d[1]
                }
            }
        }

        // 2. Detect active Knight or Pawn Forks (or 1-move Knight/Queen fork threats)
        val knightOffsets = arrayOf(
            intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
            intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2)
        )
        for (sqIdx in 0 until 64) {
            val p = board.pieceAtIndex(sqIdx) ?: continue
            if (p.color != attacker) continue
            val sq = Square(sqIdx)
            var highTargets = 0
            if (p.type == PieceType.KNIGHT) {
                for (o in knightOffsets) {
                    val nf = sq.file + o[0]
                    val nr = sq.rank + o[1]
                    if (nf in 0..7 && nr in 0..7) {
                        val t = board.pieceAt(nf, nr)
                        if (t != null && t.color == victim && pieceValue(t.type) >= 5) {
                            highTargets++
                        }
                    }
                }
            } else if (p.type == PieceType.PAWN) {
                val dr = if (attacker == Color.WHITE) 1 else -1
                val nr = sq.rank + dr
                if (nr in 0..7) {
                    for (df in intArrayOf(-1, 1)) {
                        val nf = sq.file + df
                        if (nf in 0..7) {
                            val t = board.pieceAt(nf, nr)
                            if (t != null && t.color == victim && pieceValue(t.type) >= 3) {
                                highTargets++
                            }
                        }
                    }
                }
            }
            if (highTargets >= 2) {
                motifs.add(
                    TacticalMotif(
                        type = TacticalMotifType.FORK,
                        square = sq,
                        description = "${p.type.name.lowercase()} forks $highTargets pieces"
                    )
                )
            }
        }

        return motifs.distinctBy { it.square.index }.take(4)
    }

    private fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT, PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 100
    }
}
