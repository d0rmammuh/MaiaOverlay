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
import org.junit.Assert.assertTrue
import org.junit.Test

class BotMoveSelectorTest {
    private fun rec(uci: String, prob: Float = 0.5f) = EngineMoveRecommendation(
        source = EngineSource.MAIA_ELO_1,
        move = Move.fromUci(uci)!!,
        tagText = uci,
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

        val blackTurn = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")
        assertTrue(BotMoveSelector.isBotTurn(blackTurn, BotPlayMode.MY_SIDE, playerIsWhite = false))
        assertFalse(BotMoveSelector.isBotTurn(blackTurn, BotPlayMode.MY_SIDE, playerIsWhite = true))
        assertTrue(BotMoveSelector.isBotTurn(blackTurn, BotPlayMode.BOTH, playerIsWhite = true))
    }

    @Test
    fun stockfishStyleUsesStockfishBest() {
        val board = ChessBoard.startingPosition()
        val res = AnalysisResult(
            fen = board.toFen(),
            stockfish = rec("d2d4").copy(source = EngineSource.STOCKFISH),
            maiaTopMoves = listOf(rec("e2e4"))
        )
        assertEquals("d2d4", BotMoveSelector.selectMove(board, res, BotEngineStyle.STOCKFISH, true, false)?.toUci())
    }

    @Test
    fun blunderGuardSkipsFlaggedMaiaMove() {
        val board = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")
        val m1 = rec("e7e5", 0.60f).move
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e7e5", 0.60f), rec("c7c5", 0.25f), rec("g8f6", 0.15f)),
            blunderMoves = mapOf(m1 to "Hanging piece")
        )
        assertEquals("c7c5", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_HUMAN, true, false)?.toUci())
        assertEquals("e7e5", BotMoveSelector.selectMove(board, res, BotEngineStyle.MAIA_HUMAN, false, false)?.toUci())
    }

    @Test
    fun hybridFallsBackToStockfishWhenMaiaUnsafe() {
        val board = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e7e5", 0.70f)),
            stockfish = rec("g8f6").copy(source = EngineSource.STOCKFISH),
            blunderMoves = mapOf(Move.fromUci("e7e5")!! to "Blunder")
        )
        assertEquals("g8f6", BotMoveSelector.selectMove(board, res, BotEngineStyle.HYBRID, true, false)?.toUci())
    }

    @Test
    fun underpromotionIsPreserved() {
        val board = ChessBoard.fromFen("7k/P7/8/8/8/8/8/K7 w - - 0 1")
        val knightPromo = rec("a7a8n").move
        val res = AnalysisResult(
            fen = board.toFen(),
            stockfish = EngineMoveRecommendation(EngineSource.STOCKFISH, knightPromo, "N")
        )
        assertEquals("a7a8n", BotMoveSelector.selectMove(board, res, BotEngineStyle.STOCKFISH, true, false)?.toUci())
    }
    @Test
    fun guardFindsSafeLegalMoveOutsideFlaggedTopPool() {
        val board = ChessBoard.startingPosition()
        val m1 = Move.fromUci("e2e4")!!
        val m2 = Move.fromUci("d2d4")!!
        val res = AnalysisResult(
            fen = board.toFen(),
            maiaTopMoves = listOf(rec("e2e4")),
            stockfish = EngineMoveRecommendation(EngineSource.STOCKFISH, m2, "d4"),
            blunderMoves = mapOf(m1 to "bad", m2 to "bad2")
        )
        val chosen = BotMoveSelector.selectMove(board, res, BotEngineStyle.HYBRID, true, false)
        assertTrue(chosen != null)
        assertFalse(chosen!!.toUci() in setOf("e2e4", "d2d4"))
    }

}
