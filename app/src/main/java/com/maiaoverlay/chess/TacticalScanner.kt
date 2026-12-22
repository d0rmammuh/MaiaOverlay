package com.maiaoverlay.chess

/**
 * Pure-Kotlin tactical scanner that identifies undefended/hanging opponent pieces
 * currently attacked by the side to move (zero network or ONNX cost).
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
}
