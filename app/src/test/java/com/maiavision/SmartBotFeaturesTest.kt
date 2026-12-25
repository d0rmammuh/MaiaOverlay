package com.maiavision

import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.OpeningBook
import com.maiavision.data.BotEngineStyle
import com.maiavision.engine.AnalysisResult
import com.maiavision.engine.EngineMoveRecommendation
import com.maiavision.engine.EngineSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SmartBotFeaturesTest {
    private fun rec(uci: String, prob: Float) = EngineMoveRecommendation(
        EngineSource.MAIA_ELO_1, Move.fromUci(uci)!!, "$prob", probability = prob
    )

    @Test
    fun selectorRefusesEmptyEnginePoolAndMaiaPureNeverUsesStockfish() {
        val board = ChessBoard.startingPosition()
        val empty = AnalysisResult(fen = board.toFen())
        for (style in BotEngineStyle.entries) {
            assertNull(BotMoveSelector.selectMove(board, empty, style, true, false))
        }
        val onlySf = AnalysisResult(
            fen = board.toFen(),
            stockfish = rec("d2d4", 0.5f).copy(source = EngineSource.STOCKFISH)
        )
        assertNull(BotMoveSelector.selectMove(board, onlySf, BotEngineStyle.MAIA_HUMAN, true, false, humanEnhance = true))
        assertEquals("d2d4", BotMoveSelector.selectMove(board, onlySf, BotEngineStyle.HYBRID, true, false, humanEnhance = true)?.toUci())
    }

    @Test
    fun humanTimingSeparatesQuickRecaptureAndComplexPositions() {
        val board = ChessBoard.startingPosition()
        val move = Move.fromUci("e2e4")!!
        val clear = AnalysisResult(fen = board.toFen(), maiaTopMoves = listOf(rec("e2e4", 0.88f)))
        val complex = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e2e4", 0.34f), rec("d2d4", 0.32f), rec("g1f3", 0.20f)),
            blunderShieldTriggered = true
        )
        val quick = BotHumanTiming.compute(75, 60000L, true, false, true, board, move, clear, 20, null, Random(3))
        val hard = BotHumanTiming.compute(75, 60000L, true, false, true, board, move, complex, 20, null, Random(3))
        assertTrue(quick.delayMs in 30L..60L)
        assertTrue(hard.delayMs in 150L..300L)
        assertTrue(hard.delayMs > quick.delayMs)
    }

    @Test
    fun openingBookReturnsVerifiedLegalMovesAndRejectsMismatchedHistory() {
        OpeningBook.prewarm()
        val start = ChessBoard.startingPosition()
        val root = OpeningBook.selectBookMove(emptyList(), start, MoveGenerator.generateLegalMoves(start), false)
        assertNotNull(root)
        assertTrue(MoveGenerator.generateLegalMoves(start).contains(root!!.move))

        val afterE4 = start.applyMove(Move.fromUci("e2e4")!!)
        // Empty history on a non-start board must not pretend it is opening move 1.
        assertNull(OpeningBook.selectBookMove(emptyList(), afterE4, MoveGenerator.generateLegalMoves(afterE4), false))
        val withHistory = OpeningBook.selectBookMove(listOf("e2e4"), afterE4, MoveGenerator.generateLegalMoves(afterE4), false)
        assertNotNull(withHistory)
        assertTrue(MoveGenerator.generateLegalMoves(afterE4).contains(withHistory!!.move))
    }

    @Test
    fun builtInProfilesContainRequiredFourPresets() {
        assertEquals(4, BotProfiles.builtIns.size)
        val titles = BotProfiles.builtIns.map { it.title }.toSet()
        assertTrue(titles.containsAll(setOf("Bullet Human", "Bullet Turbo", "Blitz Safe", "Maia Pure (No Stockfish)")))
        val pure = BotProfiles.builtIns.first { it.id == "maia_pure" }
        assertEquals(BotEngineStyle.MAIA_HUMAN, pure.engineStyle)
        assertFalse(pure.useStockfish)
    }
}
