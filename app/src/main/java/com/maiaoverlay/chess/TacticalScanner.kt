package com.maiaoverlay.chess

enum class TacticalMotifType(val symbol: String, val label: String) {
    FORK("⚡", "Fork"),
    PIN("📌", "Pin")
}

data class TacticalMotif(
    val type: TacticalMotifType,
    val square: Square,
    val description: String,
    val pinnerSquare: Square? = null,
    val anchorSquare: Square? = null
)

data class HangingPieceInfo(
    val squareIdx: Int,
    val netGainPawns: Int,
    val isFriendlyDanger: Boolean
)

data class ImmediateThreat(
    val move: Move,
    val gainPawns: Int,
    val isMateThreat: Boolean = false
)

/**
 * Pure-Kotlin tactical scanner (v17.4) identifying:
 * 1) Real SEE (Static Exchange Evaluation) hanging opponent pieces (+1/+3/+5/+9 net gain).
 * 2) Real SEE endangered friendly pieces (undefended, overloaded 2v1, or attacked by lower-value piece).
 * 3) Immediate Null-Move opponent threat (1-move Checkmate OR >=2-pawn winning capture).
 * 4) Tactical Forks & Absolute/Relative Pins with pinner->pinned->anchor laser coordinates.
 */
object TacticalScanner {

    fun findHangingOpponentPieces(board: ChessBoard): List<HangingPieceInfo> {
        val us = board.sideToMove
        val opp = us.opposite()
        val result = ArrayList<HangingPieceInfo>(4)

        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx) ?: continue
            if (piece.color != opp || piece.type == PieceType.KING) continue

            val sq = Square(sqIdx)
            val seeGain = computeStaticExchangeGain(board, sq, us)
            if (seeGain >= 1) {
                result.add(HangingPieceInfo(sqIdx, seeGain, isFriendlyDanger = false))
            }
        }
        return result.sortedByDescending { it.netGainPawns }
    }

    fun findHangingOpponentSquares(board: ChessBoard): Set<Int> =
        findHangingOpponentPieces(board).mapTo(HashSet()) { it.squareIdx }

    fun findDangerFriendlyPieces(board: ChessBoard): List<HangingPieceInfo> {
        val us = board.sideToMove
        val enemy = us.opposite()
        val result = ArrayList<HangingPieceInfo>(4)

        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx) ?: continue
            if (piece.color != us || piece.type == PieceType.KING) continue

            val sq = Square(sqIdx)
            val seeLoss = computeStaticExchangeGain(board, sq, enemy)
            if (seeLoss >= 1) {
                result.add(HangingPieceInfo(sqIdx, seeLoss, isFriendlyDanger = true))
            }
        }
        return result.sortedByDescending { it.netGainPawns }
    }

    fun findDangerFriendlySquares(board: ChessBoard): Set<Int> =
        findDangerFriendlyPieces(board).mapTo(HashSet()) { it.squareIdx }

    /**
     * Null-Move Threat Scan: finds the opponent's strongest IMMEDIATE threat if side-to-move does nothing.
     * Priority 1: Direct Checkmate-in-1 threat.
     * Priority 2: Highest winning capture with SEE >= 2 pawns (clean board on quiet positions).
     */
    fun findImmediateOpponentThreat(board: ChessBoard): ImmediateThreat? {
        val us = board.sideToMove
        val enemy = us.opposite()

        // 1. Check for direct 1-move Checkmate threat if we pass the turn (only when we aren't already in check)
        if (!board.isInCheck(us)) {
            val fenParts = board.toFen().split(' ')
            if (fenParts.size >= 6) {
                val oppTurn = if (enemy == Color.WHITE) "w" else "b"
                val nullFen = "${fenParts[0]} $oppTurn ${fenParts[2]} - ${fenParts[4]} ${fenParts[5]}"
                val oppBoard = ChessBoard.fromFen(nullFen)
                if (oppBoard != null) {
                    val oppMoves = MoveGenerator.generateLegalMoves(oppBoard)
                    for (m in oppMoves) {
                        val after = oppBoard.applyMove(m)
                        if (after.isInCheck(us) && MoveGenerator.generateLegalMoves(after).isEmpty()) {
                            return ImmediateThreat(move = m, gainPawns = 100, isMateThreat = true)
                        }
                    }
                }
            }
        }

        // 2. Find highest SEE >= 2 pawn capture threat on our pieces
        var bestThreat: ImmediateThreat? = null
        for (sqIdx in 0 until 64) {
            val piece = board.pieceAtIndex(sqIdx) ?: continue
            if (piece.color != us || piece.type == PieceType.KING) continue
            val targetSq = Square(sqIdx)
            val seeGain = computeStaticExchangeGain(board, targetSq, enemy)
            if (seeGain >= 2) {
                val attackerSq = findLowestAttackerSquare(board, targetSq, enemy) ?: continue
                if (bestThreat == null || seeGain > bestThreat.gainPawns) {
                    bestThreat = ImmediateThreat(
                        move = Move(attackerSq, targetSq),
                        gainPawns = seeGain,
                        isMateThreat = false
                    )
                }
            }
        }
        return bestThreat
    }

    /**
     * Lightweight Static Exchange Evaluation (SEE) on [target] initiated by [attacker].
     * Simulates alternating least-valuable-attacker captures and returns net material gain in pawns.
     */
    fun computeStaticExchangeGain(board: ChessBoard, target: Square, attacker: Color): Int {
        val victimPiece = board.pieceAt(target) ?: return 0
        if (victimPiece.color == attacker) return 0

        val attList = collectDirectAttackers(board, target, attacker).toMutableList()
        if (attList.isEmpty()) return 0
        val defList = collectDirectAttackers(board, target, attacker.opposite()).toMutableList()

        val gains = IntArray(16)
        var depth = 0
        var occupiedVal = pieceValue(victimPiece.type)
        var sideIsAttacker = true

        while (depth < 15) {
            val list = if (sideIsAttacker) attList else defList
            if (list.isEmpty()) break
            val nextVal = list.removeAt(0)
            gains[depth] = if (depth == 0) occupiedVal else occupiedVal - gains[depth - 1]
            occupiedVal = nextVal
            depth++
            sideIsAttacker = !sideIsAttacker
        }

        for (i in depth - 1 downTo 1) {
            gains[i - 1] = -maxOf(-gains[i - 1], gains[i])
        }
        return gains[0].coerceAtLeast(0)
    }

    private fun collectDirectAttackers(board: ChessBoard, target: Square, attacker: Color): List<Int> {
        val values = ArrayList<Int>(6)
        val tf = target.file
        val tr = target.rank

        // 1. Pawns
        val pawnRank = if (attacker == Color.WHITE) tr - 1 else tr + 1
        if (pawnRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = tf + df
                if (pf in 0..7) {
                    val p = board.pieceAt(pf, pawnRank)
                    if (p != null && p.color == attacker && p.type == PieceType.PAWN) values.add(1)
                }
            }
        }

        // 2. Knights
        val knightOffsets = arrayOf(
            intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
            intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2)
        )
        for (o in knightOffsets) {
            val nf = tf + o[0]
            val nr = tr + o[1]
            if (nf in 0..7 && nr in 0..7) {
                val p = board.pieceAt(nf, nr)
                if (p != null && p.color == attacker && p.type == PieceType.KNIGHT) values.add(3)
            }
        }

        // 3. Diagonal rays (Bishop / Queen / X-ray behind first attacker of same color)
        val diagDirs = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))
        for (d in diagDirs) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val p = board.pieceAt(f, r)
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        values.add(pieceValue(p.type))
                        // Continue scanning for battery behind same-color slider
                        f += d[0]
                        r += d[1]
                        continue
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        // 4. Orthogonal rays (Rook / Queen / battery)
        val orthoDirs = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        for (d in orthoDirs) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val p = board.pieceAt(f, r)
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        values.add(pieceValue(p.type))
                        f += d[0]
                        r += d[1]
                        continue
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        // 5. King
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val kf = tf + df
                val kr = tr + dr
                if (kf in 0..7 && kr in 0..7) {
                    val p = board.pieceAt(kf, kr)
                    if (p != null && p.color == attacker && p.type == PieceType.KING) values.add(100)
                }
            }
        }

        values.sort()
        return values
    }

    private fun findLowestAttackerSquare(board: ChessBoard, target: Square, attacker: Color): Square? {
        var bestSq: Square? = null
        var bestVal = 999
        val tf = target.file
        val tr = target.rank

        val pawnRank = if (attacker == Color.WHITE) tr - 1 else tr + 1
        if (pawnRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = tf + df
                if (pf in 0..7) {
                    val p = board.pieceAt(pf, pawnRank)
                    if (p != null && p.color == attacker && p.type == PieceType.PAWN) {
                        return Square.of(pf, pawnRank)
                    }
                }
            }
        }

        val knightOffsets = arrayOf(
            intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
            intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2)
        )
        for (o in knightOffsets) {
            val nf = tf + o[0]
            val nr = tr + o[1]
            if (nf in 0..7 && nr in 0..7) {
                val p = board.pieceAt(nf, nr)
                if (p != null && p.color == attacker && p.type == PieceType.KNIGHT && 3 < bestVal) {
                    bestVal = 3; bestSq = Square.of(nf, nr)
                }
            }
        }

        val diagDirs = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))
        for (d in diagDirs) {
            var f = tf + d[0]; var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val p = board.pieceAt(f, r)
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        val v = pieceValue(p.type)
                        if (v < bestVal) { bestVal = v; bestSq = Square.of(f, r) }
                    }
                    break
                }
                f += d[0]; r += d[1]
            }
        }

        val orthoDirs = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        for (d in orthoDirs) {
            var f = tf + d[0]; var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val p = board.pieceAt(f, r)
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        val v = pieceValue(p.type)
                        if (v < bestVal) { bestVal = v; bestSq = Square.of(f, r) }
                    }
                    break
                }
                f += d[0]; r += d[1]
            }
        }

        return bestSq
    }

    fun findTacticalMotifs(board: ChessBoard): List<TacticalMotif> {
        val motifs = ArrayList<TacticalMotif>(4)
        val attacker = board.sideToMove
        val victim = attacker.opposite()

        // 1. Detect active Pins against opponent King or Queen (including pinner & anchor for laser line)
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
                                        description = "Pinned to ${target.type.name.lowercase()}",
                                        pinnerSquare = startSq,
                                        anchorSquare = Square.of(f, r)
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

        // 2. Detect active Knight or Pawn Forks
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
