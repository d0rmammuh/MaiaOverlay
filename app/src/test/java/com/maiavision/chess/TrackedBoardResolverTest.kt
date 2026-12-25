package com.maiavision.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackedBoardResolverTest {

    private fun domFallback(board: ChessBoard, side: Color = board.sideToMove): ChessBoard {
        val placement = board.toFen().substringBefore(' ')
        return ChessBoard.fromFen("$placement $side KQkq - 0 1")
    }

    private fun moveUci(board: ChessBoard, uci: String): Move =
        MoveGenerator.generateLegalMoves(board).firstOrNull { it.toUci() == uci } ?: error("Expected legal move $uci")

    @Test
    fun doublePawnPushTracksEnPassantAndEnablesEpCapture() {
        var current = ChessBoard.startingPosition()
        val steps = listOf("e2e4", "a7a6", "e4e5", "d7d5")
        for (uci in steps) {
            moveUci(current, uci) // verify legal on trusted board
            val moved = current.applyMove(Move.fromUci(uci)!!)
            val brokenDom = domFallback(moved) // no EP square and bogus KQkq flags
            val resolved = TrackedBoardResolver.resolve(current, brokenDom)
            assertEquals(moved.toFen(), resolved.board.toFen())
            assertEquals(uci, resolved.transitionMove?.toUci())
            current = resolved.board
        }
        assertEquals("d6", current.enPassantSquare?.toAlgebraic())
        assertTrue(MoveGenerator.generateLegalMoves(current).any { it.toUci() == "e5d6" })
    }

    @Test
    fun castlingRightsLostByKingAndRookMovesAreNeverRestored() {
        var current = ChessBoard.startingPosition()
        val steps = listOf("e2e4", "e7e5", "e1e2", "b8c6", "e2e1", "a7a6", "a2a3", "b7b6", "a1a2", "h7h6", "a2a1")
        for (uci in steps) {
            assertTrue("Expected $uci legal", MoveGenerator.generateLegalMoves(current).any { it.toUci() == uci })
            val moved = current.applyMove(Move.fromUci(uci)!!)
            val resolved = TrackedBoardResolver.resolve(current, domFallback(moved))
            assertEquals("castling lost for $uci", moved.castlingRights, resolved.board.castlingRights)
            current = resolved.board
        }
        assertFalse(current.castlingRights.whiteKingSide)
        assertFalse(current.castlingRights.whiteQueenSide)
        assertTrue(current.castlingRights.blackKingSide)
        assertTrue(current.castlingRights.blackQueenSide)
        assertFalse(MoveGenerator.generateLegalMoves(current).any { it.from.toAlgebraic() == "e1" && it.to.toAlgebraic() in setOf("g1", "c1") })
    }

    @Test
    fun clockOnlyObservationPreservesMetadataAndManualOverrideClearsTransition() {
        val start = ChessBoard.startingPosition()
        val afterE4 = start.applyMove(Move.fromUci("e2e4")!!)
        val first = TrackedBoardResolver.resolve(start, domFallback(afterE4))
        val clockTick = ChessBoard.fromFen(afterE4.toFen().replace(" 0 1", " 1 1"))
        val second = TrackedBoardResolver.resolve(first.board, domFallback(clockTick))
        assertEquals(first.board.toFen(), second.board.toFen())
        assertNull(second.transitionMove)

        val override = TrackedBoardResolver.resolve(first.board, domFallback(afterE4), Color.BLACK)
        assertEquals(Color.BLACK, override.board.sideToMove)
        assertNull(override.board.enPassantSquare)
        assertNull(override.transitionMove)
    }
}
