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
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SmartBotFeaturesTest {
    private fun rec(uci: String, prob: Float) = EngineMoveRecommendation(
        EngineSource.MAIA_ELO_1, Move.fromUci(uci)!!, "$prob", probability = prob
    )

    @Test
    fun smartTimingOffRespectsExactBaseDelayRegardlessOfClock() {
        val board = ChessBoard.startingPosition()
        val move = Move.fromUci("e2e4")!!
        val res = AnalysisResult(fen = board.toFen(), maiaTopMoves = listOf(rec("e2e4", 0.7f)))
        val lowClockFixed = BotHumanTiming.compute(1200, 3000L, false, false, false, board, move, res, 20, null, Random(1))
        assertEquals(1200L, lowClockFixed.delayMs)

        val variedFixed = BotHumanTiming.compute(1200, 60000L, false, true, false, board, move, res, 20, null, Random(4))
        assertTrue(variedFixed.delayMs in 1000L..1400L)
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
        assertEquals(null, OpeningBook.selectBookMove(emptyList(), afterE4, MoveGenerator.generateLegalMoves(afterE4), false))
        val withHistory = OpeningBook.selectBookMove(listOf("e2e4"), afterE4, MoveGenerator.generateLegalMoves(afterE4), false)
        assertNotNull(withHistory)
        assertTrue(MoveGenerator.generateLegalMoves(afterE4).contains(withHistory!!.move))
    }

    @Test
    fun builtInProfilesAreFourMaiaPresets() {
        assertEquals(4, BotProfiles.builtIns.size)
        val titles = BotProfiles.builtIns.map { it.title }.toSet()
        assertTrue(titles.containsAll(setOf("Bullet Human", "Bullet Turbo", "Blitz Safe", "Maia Pure")))
        val pure = BotProfiles.builtIns.first { it.id == "maia_pure" }
        assertEquals(BotEngineStyle.MAIA_HUMAN, pure.engineStyle)
        assertFalse(pure.humanEnhance)
        assertFalse(pure.blunderGuard)
        assertTrue(BotProfiles.builtIns.all { it.engineStyle in BotEngineStyle.entries })
    }

    @Test
    fun customProfilesRoundTripAllHumanFlagsAndMigrateLegacyStyle() {
        val custom = BotProfileSpec(
            id = "custom_1",
            title = "My Human",
            engineStyle = BotEngineStyle.MAIA_VALUE,
            moveDelayMs = 850,
            blunderGuard = false,
            humanVariation = true,
            bulletTurbo = false,
            humanEnhance = true,
            instantAnim = true,
            openingBook = false,
            humanTimeManagement = false,
            isCustom = true
        )
        val decoded = BotProfiles.decode(BotProfiles.encode(listOf(custom))).single()
        assertEquals(custom, decoded)

        val legacy = """[{"title":"Old","engineStyle":"HYBRID","moveDelayMs":400}]"""
        assertEquals(BotEngineStyle.MAIA_BALANCED, BotProfiles.decode(legacy).single().engineStyle)
        assertEquals(BotEngineStyle.MAIA_BALANCED, BotEngineStyle.fromString("LEGACY_UNKNOWN"))
    }

    @Test
    fun policyIntuitionSliderChangesLookaheadTradeoffMonotonically() {
        // A is the natural policy favorite; B is the safer Maia Value choice.
        val policyHeavyA = com.maiavision.engine.MaiaScoringPolicy.blendCandidate(0.42f, 0.42f, 0.42f, 0.42f, 0.62f, 85)
        val policyHeavyB = com.maiavision.engine.MaiaScoringPolicy.blendCandidate(0.24f, 0.62f, 0.42f, 0.42f, 0.62f, 85)
        val valueOpenA = com.maiavision.engine.MaiaScoringPolicy.blendCandidate(0.42f, 0.42f, 0.42f, 0.42f, 0.62f, 55)
        val valueOpenB = com.maiavision.engine.MaiaScoringPolicy.blendCandidate(0.24f, 0.62f, 0.42f, 0.42f, 0.62f, 55)
        assertTrue(policyHeavyA > policyHeavyB)
        assertTrue(valueOpenB > valueOpenA)
    }
}
