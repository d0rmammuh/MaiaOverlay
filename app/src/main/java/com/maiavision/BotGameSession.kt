package com.maiavision

/**
 * Single source of truth for a bot turn lifecycle:
 * IDLE -> ANALYZING -> WAIT_DELAY -> DISPATCHING -> CONFIRMING.
 * Methods are synchronized so bridge/engine callbacks can never split a state transition.
 */
internal enum class BotPhase {
    IDLE,
    ANALYZING,
    WAIT_DELAY,
    DISPATCHING,
    CONFIRMING
}

internal data class BotSessionSnapshot(
    val phase: BotPhase,
    val generation: Long,
    val pendingMoveUci: String?,
    val lastMoveDispatchFen: String?,
    val lastMoveDispatchAtMs: Long,
    val botTurnStartedAtMs: Long,
    val lastConfirmedBotMoveUci: String?,
    val lastConfirmedBotMoveAtMs: Long
)

internal data class BotPositionChange(
    val generation: Long,
    val acceptedBotMove: Boolean,
    val previousPendingMoveUci: String?,
    val nextResponseMs: Long?,
    val phase: BotPhase
)

internal class BotGameSession {
    private var phase: BotPhase = BotPhase.IDLE
    private var generation: Long = 0L
    private var pendingMoveUci: String? = null
    private var lastMoveDispatchFen: String? = null
    private var lastMoveDispatchAtMs: Long = 0L
    private var botTurnStartedAtMs: Long = 0L
    private var lastConfirmedBotMoveUci: String? = null
    private var lastConfirmedBotMoveAtMs: Long = 0L

    @Synchronized
    fun snapshot(): BotSessionSnapshot = BotSessionSnapshot(
        phase, generation, pendingMoveUci, lastMoveDispatchFen, lastMoveDispatchAtMs,
        botTurnStartedAtMs, lastConfirmedBotMoveUci, lastConfirmedBotMoveAtMs
    )

    @Synchronized
    fun generation(): Long = generation

    @Synchronized
    fun startTurn(nowMs: Long, analyzing: Boolean = true): Long {
        generation++
        pendingMoveUci = null
        botTurnStartedAtMs = nowMs
        phase = if (analyzing) BotPhase.ANALYZING else BotPhase.IDLE
        return generation
    }

    @Synchronized
    fun cancelPendingTurn(): Long {
        generation++
        pendingMoveUci = null
        phase = BotPhase.IDLE
        return generation
    }

    @Synchronized
    fun markAnalyzing(): Long {
        phase = BotPhase.ANALYZING
        return generation
    }

    @Synchronized
    fun beginDelay(expectedGeneration: Long, moveUci: String): Boolean {
        if (generation != expectedGeneration) return false
        // Only reserve the pending move at actual dispatch, never during the thinking delay.
        phase = BotPhase.WAIT_DELAY
        return true
    }

    @Synchronized
    fun invalidateTurn(clearPendingMove: Boolean) {
        generation++
        if (clearPendingMove) pendingMoveUci = null
        phase = BotPhase.IDLE
    }

    @Synchronized
    fun clearPendingMove() {
        pendingMoveUci = null
    }

    @Synchronized
    fun beginDispatch(expectedGeneration: Long, moveUci: String): Boolean {
        if (generation != expectedGeneration) return false
        pendingMoveUci = moveUci
        phase = BotPhase.DISPATCHING
        return true
    }

    @Synchronized
    fun beginConfirm(expectedGeneration: Long): Boolean {
        if (generation != expectedGeneration) return false
        phase = BotPhase.CONFIRMING
        return true
    }

    @Synchronized
    fun canDispatch(fen: String, nowMs: Long, cooldownMs: Long): Boolean {
        return lastMoveDispatchFen != fen || nowMs - lastMoveDispatchAtMs >= cooldownMs
    }

    @Synchronized
    fun recordDispatch(fen: String, nowMs: Long, botMoveUci: String?) {
        lastMoveDispatchFen = fen
        lastMoveDispatchAtMs = nowMs
        if (botMoveUci != null) pendingMoveUci = botMoveUci
    }

    @Synchronized
    fun clearDispatchCooldown() {
        lastMoveDispatchFen = null
        lastMoveDispatchAtMs = 0L
    }

    @Synchronized
    fun onPositionChanged(transitionUci: String?, nowMs: Long, active: Boolean): BotPositionChange {
        val previousPending = pendingMoveUci
        val accepted = previousPending != null && transitionUci != null && previousPending == transitionUci
        val responseMs = if (accepted && botTurnStartedAtMs > 0L) {
            (nowMs - botTurnStartedAtMs).coerceIn(0L, 60000L)
        } else {
            null
        }
        if (accepted) {
            lastConfirmedBotMoveUci = transitionUci
            lastConfirmedBotMoveAtMs = nowMs
        }
        generation++
        pendingMoveUci = null
        botTurnStartedAtMs = nowMs
        phase = if (active) BotPhase.ANALYZING else BotPhase.IDLE
        return BotPositionChange(generation, accepted, previousPending, responseMs, phase)
    }

    @Synchronized
    fun isValid(
        expectedGeneration: Long,
        expectedFen: String,
        currentFen: String?,
        enabled: Boolean,
        paused: Boolean,
        manualTurnOverrideActive: Boolean,
        reviewOpen: Boolean
    ): Boolean {
        return generation == expectedGeneration &&
            enabled &&
            !paused &&
            !manualTurnOverrideActive &&
            !reviewOpen &&
            currentFen == expectedFen
    }
}
