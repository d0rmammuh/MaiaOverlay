package com.maiavision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BotGameSessionTest {
    @Test
    fun lifecycleTransitionsAndConfirmationAreAtomic() {
        val session = BotGameSession()
        assertEquals(BotPhase.IDLE, session.snapshot().phase)
        val gen = session.startTurn(nowMs = 100L)
        assertEquals(BotPhase.ANALYZING, session.snapshot().phase)
        assertTrue(session.beginDelay(gen, "e2e4"))
        assertEquals(BotPhase.WAIT_DELAY, session.snapshot().phase)
        assertNull("Delay must not claim a move before dispatch", session.snapshot().pendingMoveUci)
        assertTrue(session.beginDispatch(gen, "e2e4"))
        assertEquals(BotPhase.DISPATCHING, session.snapshot().phase)
        assertTrue(session.beginConfirm(gen))
        assertEquals(BotPhase.CONFIRMING, session.snapshot().phase)

        val change = session.onPositionChanged("e2e4", nowMs = 350L, active = true)
        assertTrue(change.acceptedBotMove)
        assertEquals(250L, change.nextResponseMs)
        assertEquals(BotPhase.ANALYZING, change.phase)
        assertEquals("e2e4", session.snapshot().lastConfirmedBotMoveUci)
        assertFalse(session.isValid(gen, "old", "old", true, false, false, false))
        assertTrue(session.isValid(change.generation, "new", "new", true, false, false, false))
    }

    @Test
    fun manualMoveAndPauseInvalidateSessionWithoutFalseAcceptance() {
        val session = BotGameSession()
        val gen = session.startTurn(100L)
        session.beginDispatch(gen, "d2d4")
        session.clearPendingMove() // user dragged another move
        val change = session.onPositionChanged("e2e4", 200L, active = true)
        assertFalse(change.acceptedBotMove)
        session.invalidateTurn(clearPendingMove = true)
        assertEquals(BotPhase.IDLE, session.snapshot().phase)
        assertFalse(session.isValid(change.generation + 1, "x", "x", false, false, false, false))
        assertNotEquals(gen, session.snapshot().generation)
    }

    @Test
    fun dockClampAlwaysKeepsHalfVisible() {
        val left = DockGeometry.clampOffset(-10000f, 0f, 1000, 1800, 600, 400)
        assertTrue(left.first >= -700f - 0.01f)
        val right = DockGeometry.clampOffset(10000f, 10000f, 1000, 1800, 600, 400)
        assertTrue(right.first <= 300f + 0.01f)
        assertTrue(right.second <= 200f + 0.01f)
    }
}
