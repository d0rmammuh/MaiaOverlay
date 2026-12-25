package com.maiavision

import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Move
import com.maiavision.data.BotEngineStyle
import com.maiavision.data.BotPlayMode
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

class BotMoveSelectorTest {
    private fun rec(uci: String, prob: Float = 0.5f) = EngineMoveRecommendation(
        source = EngineSource.MAIA_ELO_1,
        move = Move.fromUci(uci)!!,
        tagText = "${(prob * 100).toInt()}%",
        probability = prob
    )

    @Test
    fun playModeGateRespectsSideAndTurn() {
        val whiteTurn = ChessBoard.startingPosition()
        assertTrue(BotMoveSelector.isBotTurn(whiteTurn, BotPlayMode.MY_SIDE, playerIsWhite = true))
        assertFalse(BotMoveSelector.isBotTurn(whiteTurn, BotPlayMode.MY_SIDE, playerIsWhite = false))
        assertTrue(BotMoveSelector.isBotTurn(whiteTurn, BotPlayMode.WHITE, playerIsWhite = false))
        assertFalse(BotMoveSelector.isBotTurn(whiteTurn, BotPlayMode.BLACK, playerIsWhite = true))
        assertTrue(BotMoveSelector.isBotTurn(whiteTurn, BotPlayMode.BOTH, playerIsWhite = false))

        val blackTurn = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")!!
        assertTrue(BotMoveSelector.isBotTurn(blackTurn, BotPlayMode.MY_SIDE, playerIsWhite = false))
        assertFalse(BotMoveSelector.isBotTurn(blackTurn, BotPlayMode.MY_SIDE, playerIsWhite = true))
        assertTrue(BotMoveSelector.isBotTurn(blackTurn, BotPlayMode.BOTH, playerIsWhite = true))
    }

    @Test
    fun selectorReturnsNullUntilMaiaCandidatesExist() {
        val board = ChessBoard.startingPosition()
        val empty = AnalysisResult(fen = board.toFen())
        for (style in BotEngineStyle.entries) {
            assertNull(BotMoveSelector.selectMove(board, empty, style, true, false))
        }
    }

    @Test
    fun blunderGuardSkipsFlaggedMaiaMove() {
        val board = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")!!
        val m1 = Move.fromUci("e7e5")!!
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e7e5", 0.60f), rec("c7c5", 0.25f), rec("g8f6", 0.15f)),
            blunderMoves = mapOf(m1 to "Value -20%")
        )
        assertEquals("c7c5", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_HUMAN, true, false, humanEnhance = false)?.toUci())
        assertEquals("e7e5", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_HUMAN, false, false, humanEnhance = false)?.toUci())
    }

    @Test
    fun humanEnhanceAndStyleChangeUseMaiaValueScores() {
        val board = ChessBoard.startingPosition()
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e2e4", 0.60f), rec("d2d4", 0.25f), rec("c2c4", 0.15f)),
            maiaMoveWinProbs = mapOf(
                Move.fromUci("e2e4")!! to 0.42f,
                Move.fromUci("d2d4")!! to 0.78f,
                Move.fromUci("c2c4")!! to 0.55f
            )
        )
        assertEquals("e2e4", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_VALUE, false, false, humanEnhance = false)?.toUci())
        assertEquals("d2d4", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_VALUE, false, false, humanEnhance = true)?.toUci())
        assertEquals("e2e4", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_HUMAN, false, false, humanEnhance = true)?.toUci())
    }

    @Test
    fun humanVariationIsDeterministicWhenOffAndVariesWhenOn() {
        val board = ChessBoard.startingPosition()
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e2e4", 0.36f), rec("d2d4", 0.33f), rec("c2c4", 0.31f)),
            maiaMoveWinProbs = mapOf(
                Move.fromUci("e2e4")!! to 0.55f,
                Move.fromUci("d2d4")!! to 0.54f,
                Move.fromUci("c2c4")!! to 0.53f
            )
        )
        val fixed = (1..20).map { seed ->
            BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_BALANCED, true, false, Random(seed), true)?.toUci()
        }.toSet()
        assertEquals(1, fixed.size)

        val varied = (1..60).map { seed ->
            BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_BALANCED, true, true, Random(seed), true)?.toUci()
        }.toSet()
        assertTrue("Expected more than one human move choice, got $varied", varied.size >= 2)
        assertTrue(varied.all { it in setOf("e2e4", "d2d4", "c2c4") })
    }

    @Test
    fun blunderGuardNeverStallsBotWhenEveryCandidateIsFlagged() {
        val board = ChessBoard.startingPosition()
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e2e4", 0.5f), rec("d2d4", 0.3f)),
            blunderMoves = mapOf(
                Move.fromUci("e2e4")!! to "Value -20%",
                Move.fromUci("d2d4")!! to "Value -22%"
            )
        )
        val chosen = BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_BALANCED, true, false, humanEnhance = false)
        assertNotNull(chosen)
        assertTrue(chosen!!.toUci() in setOf("e2e4", "d2d4"))
    }

    @Test
    fun promotionCandidateMatchesExactLegalPromotion() {
        val board = ChessBoard.fromFen("7k/P7/8/8/8/8/8/K7 w - - 0 1")!!
        val promo = Move.fromUci("a7a8n")!!
        val res = AnalysisResult(fen = board.toFen(), maiaTopMoves = listOf(rec("a7a8n", 0.7f)))
        assertEquals(promo, BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_HUMAN, true, false))
    }
}
