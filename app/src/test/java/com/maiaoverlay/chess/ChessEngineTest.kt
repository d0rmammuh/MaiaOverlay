package com.maiaoverlay.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun startingPositionHas20LegalMovesAndValidFen() {
        val board = ChessBoard.startingPosition()
        assertEquals(ChessBoard.START_FEN, board.toFen())
        val moves = MoveGenerator.generateLegalMoves(board)
        assertEquals(20, moves.size)
    }

    @Test
    fun kiwipetePositionHas48LegalMoves() {
        val kiwipeteFen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        val board = ChessBoard.fromFen(kiwipeteFen)
        assertEquals(kiwipeteFen, board.toFen())
        val moves = MoveGenerator.generateLegalMoves(board)
        assertEquals(48, moves.size)
    }

    @Test
    fun enPassantAndCastlingWorkCorrectly() {
        val board = ChessBoard.fromFen("r3k2r/8/8/3pP3/8/8/8/R3K2R w KQkq d6 0 1")
        val moves = MoveGenerator.generateLegalMoves(board).map { it.toUci() }.toSet()
        assertTrue("e5d6" in moves) // En passant
        assertTrue("e1g1" in moves) // White kingside castle
        assertTrue("e1c1" in moves) // White queenside castle

        val afterEp = board.applyMove(Move.fromUci("e5d6")!!)
        assertEquals(null, afterEp.pieceAt(Square.fromAlgebraic("d5")!!))
        assertEquals(Piece(Color.WHITE, PieceType.PAWN), afterEp.pieceAt(Square.fromAlgebraic("d6")!!))
    }

    @Test
    fun winProbabilityClassifierAvoidsFalseBlunderInWinningPosition() {
        val tracker = GameReviewTracker()
        tracker.recordMove("e2e4")
        tracker.classifyAndRecordMove(newEvalWhiteCp = 800, movedBy = Color.WHITE)
        tracker.recordMove("e7e5")
        // White goes from +8.0 to +5.5 (still completely winning) -> must NOT be Blunder!
        val clsWinning = tracker.classifyAndRecordMove(newEvalWhiteCp = 550, movedBy = Color.WHITE)
        assertTrue(clsWinning != MoveClassification.BLUNDER)

        // Dropping from +5.5 to -2.0 -> genuine Blunder!
        tracker.recordMove("d1h5")
        val clsBlunder = tracker.classifyAndRecordMove(
            newEvalWhiteCp = -200,
            movedBy = Color.WHITE,
            playedUci = "d1h5",
            bestUci = "g1f3"
        )
        assertEquals(MoveClassification.BLUNDER, clsBlunder)
        assertTrue(tracker.summary().keyMoments.isNotEmpty())
    }
}
