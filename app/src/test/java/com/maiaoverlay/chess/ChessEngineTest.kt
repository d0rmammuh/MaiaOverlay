package com.maiaoverlay.chess

import com.maiaoverlay.vision.BoardStateTracker
import com.maiaoverlay.vision.BoardUpdateResult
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
    fun boardStateTrackerAcceptsLegalMoveAndRejectsMidDragNoise() {
        val tracker = BoardStateTracker()
        val afterE4 = ChessBoard.startingPosition().applyMove(Move.fromUci("e2e4")!!)
        val e4Visual = boardToVisualMatrix(afterE4, isFlipped = false)

        val res1 = tracker.processDetectedMatrix(e4Visual, isFlipped = false)
        assertTrue(res1 is BoardUpdateResult.Transitioned)
        assertEquals("e2e4", (res1 as BoardUpdateResult.Transitioned).appliedMoves.single().toUci())
        assertEquals(Color.BLACK, res1.board.sideToMove)

        // Simulate noisy mid-drag frame where Black's e7 pawn vanished without landing
        val noisyVisual = boardToVisualMatrix(afterE4, isFlipped = false)
        noisyVisual[1][4] = null // e7 missing
        val resNoise = tracker.processDetectedMatrix(noisyVisual, isFlipped = false)
        assertTrue(resNoise is BoardUpdateResult.RejectedNoise)
        assertEquals(Color.BLACK, tracker.getCurrentBoard().sideToMove)
    }

    private fun boardToVisualMatrix(board: ChessBoard, isFlipped: Boolean): Array<Array<Piece?>> {
        val grid = Array(8) { arrayOfNulls<Piece>(8) }
        for (sqIndex in 0 until 64) {
            val (r, c) = ChessBoard.squareToVisualRowCol(Square(sqIndex), isFlipped)
            grid[r][c] = board.pieceAtIndex(sqIndex)
        }
        return grid
    }
}
