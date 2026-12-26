package com.maiavision

import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import com.maiavision.chess.PieceType
import com.maiavision.data.KeepScreenOnMode
import com.maiavision.data.PremoveMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PremoveSessionTest {
    private fun mv(uci: String): Move = Move.fromUci(uci)!!

    private fun rootAfterE4(): ChessBoard {
        val start = ChessBoard.startingPosition()
        return start.applyMove(mv("e2e4"))
    }

    private fun smartOption(root: ChessBoard, opponentUci: String, responseUci: String): SmartPremoveOption {
        val afterOpp = root.applyMove(mv(opponentUci))
        return SmartPremoveOption(
            opponentUci = opponentUci,
            responseUci = responseUci,
            resultingFen = afterOpp.toFen(),
            opponentProbability = 0.32f
        )
    }

    @Test
    fun manualResolverAcceptsUciAndSanOnlyForOurSide() {
        val root = rootAfterE4() // Black (opponent) to move; bot is White
        assertEquals("g1f3", PremoveSession.resolveManualMove(root, Color.WHITE, "g1f3")?.toUci())
        assertEquals("g1f3", PremoveSession.resolveManualMove(root, Color.WHITE, "Nf3")?.toUci())
        assertNull(PremoveSession.resolveManualMove(root, Color.WHITE, "e7e5"))
        assertNull(PremoveSession.resolveManualMove(root, Color.WHITE, "zz99"))
    }

    @Test
    fun manualResolverHandlesExactUnderpromotionAndDefaultsQueen() {
        val root = ChessBoard.fromFen("4k3/6P1/8/8/8/8/8/4K3 b - - 0 1")!!
        assertEquals(PieceType.KNIGHT, PremoveSession.resolveManualMove(root, Color.WHITE, "g7g8n")?.promotion)
        assertEquals(PieceType.QUEEN, PremoveSession.resolveManualMove(root, Color.WHITE, "g7g8")?.promotion)
    }

    @Test
    fun armSmartFiltersInconsistentPlansAndShowsBlackArrowCandidate() {
        val root = rootAfterE4()
        val session = PremoveSession()
        val token = session.beginSmartPreparation(root, 1_000L)
        val good = smartOption(root, "e7e5", "g1f3")
        val tampered = good.copy(opponentUci = "d7d5", responseUci = "e2e4") // illegal our move
        val badFen = good.copy(opponentUci = "c7c5", resultingFen = root.toFen())

        assertTrue(session.armSmart(token, root, listOf(tampered, badFen, good), 1_100L))
        assertEquals(PremovePhase.ARMED_SMART, session.currentPhase())
        assertEquals("g1f3", session.blackArrowUci())
        assertEquals(1, session.snapshot().optionCount)
        assertFalse(session.suppressesNormalAutoPlay())
    }

    @Test
    fun smartPremoveFiresOnMatchingMoveOrExactResultingFenOnly() {
        val root = rootAfterE4()
        val afterE5 = root.applyMove(mv("e7e5"))
        val session = PremoveSession()
        val token = session.beginSmartPreparation(root, 100L)
        assertTrue(session.armSmart(token, root, listOf(smartOption(root, "e7e5", "g1f3")), 200L))

        // Spurious same-position update never fires it.
        assertEquals(PremoveEventType.NONE, session.onPositionChanged(root, null, 250L, true).type)
        assertTrue(session.onPositionChanged(root, null, 260L, true).type == PremoveEventType.NONE)

        // Exact resulting position matches even if transition detector returned null.
        val fire = session.onPositionChanged(afterE5, null, 300L, true)
        assertEquals(PremoveEventType.FIRE_SMART, fire.type)
        assertEquals("g1f3", fire.moveUci)
        assertEquals(PremovePhase.IDLE, session.currentPhase())
        assertNull(session.blackArrowUci())

        // Surprise move cancels instead of firing.
        val t2 = session.beginSmartPreparation(root, 400L)
        assertTrue(session.armSmart(t2, root, listOf(smartOption(root, "e7e5", "g1f3")), 410L))
        val surpriseBoard = root.applyMove(mv("c7c5"))
        val cancel = session.onPositionChanged(surpriseBoard, "c7c5", 450L, true)
        assertEquals(PremoveEventType.CANCELLED_SURPRISE, cancel.type)
        assertEquals(PremovePhase.IDLE, session.currentPhase())
        assertNull(session.blackArrowUci())
    }

    @Test
    fun smartPremoveExpiresByTtlAndRespectsBotActiveFlag() {
        val root = rootAfterE4()
        val session = PremoveSession(smartTtlMs = 1_000L)
        val token = session.beginSmartPreparation(root, 100L)
        assertTrue(session.armSmart(token, root, listOf(smartOption(root, "e7e5", "g1f3")), 200L))
        assertEquals(PremoveEventType.NONE, session.onTick(root, 1_000L, true).type)
        assertEquals(PremoveEventType.CANCELLED_TIMEOUT, session.onTick(root, 1_300L, true).type)

        val t2 = session.beginSmartPreparation(root, 2_000L)
        assertTrue(session.armSmart(t2, root, listOf(smartOption(root, "e7e5", "g1f3")), 2_010L))
        assertEquals(PremoveEventType.CANCELLED_SESSION, session.onTick(root, 2_100L, active = false).type)
        assertFalse(session.suppressesNormalAutoPlay())
    }

    @Test
    fun manualNativePremoveWaitsThroughOpponentMoveAndConfirmsOurMove() {
        val root = rootAfterE4()
        val session = PremoveSession()
        assertTrue(session.markManualSiteQueued(root, true, mv("g1f3"), 1_000L))
        assertEquals("g1f3", session.blackArrowUci())
        assertTrue(session.suppressesNormalAutoPlay())

        val afterOpp = root.applyMove(mv("e7e5"))
        assertEquals(PremoveEventType.NONE, session.onPositionChanged(afterOpp, "e7e5", 2_000L, true).type)
        assertTrue(session.suppressesNormalAutoPlay())
        assertEquals("g1f3", session.blackArrowUci())

        // Still inside grace window: do not release normal bot auto-play yet.
        assertEquals(PremoveEventType.NONE, session.onTick(afterOpp, 2_500L, true, nativeGraceMs = 900L).type)
        assertTrue(session.suppressesNormalAutoPlay())

        val afterOur = afterOpp.applyMove(mv("g1f3"))
        val confirmed = session.onPositionChanged(afterOur, "g1f3", 2_600L, true)
        assertEquals(PremoveEventType.NATIVE_CONFIRMED, confirmed.type)
        assertEquals("g1f3", confirmed.moveUci)
        assertFalse(session.suppressesNormalAutoPlay())
        assertNull(session.blackArrowUci())
    }

    @Test
    fun manualNativePremoveDetectsCombinedTransitionByPiecePlacement() {
        val root = rootAfterE4()
        val session = PremoveSession()
        assertTrue(session.markManualSiteQueued(root, true, mv("g1f3"), 1_000L))
        val afterOpp = root.applyMove(mv("e7e5"))
        val afterOur = afterOpp.applyMove(mv("g1f3"))
        val event = session.onPositionChanged(afterOur, transitionUci = null, nowMs = 2_200L, active = true)
        assertEquals(PremoveEventType.NATIVE_CONFIRMED, event.type)
        assertFalse(session.suppressesNormalAutoPlay())
    }

    @Test
    fun manualNativePremoveExpiredOrCancelGuardNeverLeavesDoubleMoveSuppressionStuck() {
        val root = rootAfterE4()
        val afterOpp = root.applyMove(mv("e7e5"))

        // Case 1: site premove did not fire after grace -> resume normal bot on our turn.
        val s1 = PremoveSession()
        assertTrue(s1.markManualSiteQueued(root, true, mv("g1f3"), 1_000L))
        s1.onPositionChanged(afterOpp, "e7e5", 2_000L, true)
        val resume = s1.onTick(afterOpp, 3_000L, true, nativeGraceMs = 900L)
        assertEquals(PremoveEventType.NATIVE_EXPIRED_RESUME_BOT, resume.type)
        assertFalse(s1.suppressesNormalAutoPlay())

        // Case 2: user requests cancel while site cannot confirm -> arrow hides immediately, guard stays until grace.
        val s2 = PremoveSession()
        assertTrue(s2.markManualSiteQueued(root, true, mv("g1f3"), 1_000L))
        s2.onPositionChanged(afterOpp, "e7e5", 2_000L, true)
        s2.requestSiteCancelGuard()
        assertNull(s2.blackArrowUci())
        assertTrue("Guard must stay until site turn sync", s2.suppressesNormalAutoPlay())
        val resume2 = s2.onTick(afterOpp, 3_000L, true, nativeGraceMs = 900L)
        assertEquals(PremoveEventType.NATIVE_EXPIRED_RESUME_BOT, resume2.type)
        assertFalse(s2.suppressesNormalAutoPlay())
    }

    @Test
    fun userPlayingDifferentMoveClearsQueuedPremoveWithoutTriggeringExtraBotMove() {
        val root = rootAfterE4()
        val session = PremoveSession()
        assertTrue(session.markManualSiteQueued(root, true, mv("g1f3"), 1_000L))
        val afterOpp = root.applyMove(mv("e7e5"))
        session.onPositionChanged(afterOpp, "e7e5", 2_000L, true)
        val afterUserOtherMove = afterOpp.applyMove(mv("b1c3"))
        val event = session.onPositionChanged(afterUserOtherMove, "b1c3", 2_300L, true)
        assertEquals(PremoveEventType.CANCELLED_SESSION, event.type)
        assertEquals(PremovePhase.IDLE, session.currentPhase())
        assertFalse(session.suppressesNormalAutoPlay())
    }

    @Test
    fun modeEnumsHaveStableDefaultsForPersistence() {
        assertEquals(PremoveMode.OFF, PremoveMode.fromString("MISSING"))
        assertEquals(PremoveMode.SMART, PremoveMode.fromString("SMART"))
        assertEquals(KeepScreenOnMode.WHILE_BOT_ACTIVE, KeepScreenOnMode.fromString("LEGACY"))
        assertEquals(KeepScreenOnMode.ON_CHESS_PAGE, KeepScreenOnMode.fromString("ON_CHESS_PAGE"))
        assertNotNull(PremoveMode.MANUAL.label)
    }

    @Test
    fun staleSmartPreparationTokenCannotOverwriteNewerPlan() {
        val root = rootAfterE4()
        val session = PremoveSession()
        val first = session.beginSmartPreparation(root, 100L)
        val second = session.beginSmartPreparation(root, 200L)
        val plan = listOf(smartOption(root, "e7e5", "g1f3"))
        assertFalse(session.armSmart(first, root, plan, 210L))
        assertTrue(session.armSmart(second, root, plan, 220L))
        assertEquals("g1f3", session.blackArrowUci())
    }
}
