package com.maiavision

import com.maiavision.chess.BoardInsightsAnalyzer
import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Color
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.PieceType
import com.maiavision.data.PremoveMode

internal data class SmartPremoveOption(
    val opponentUci: String,
    val responseUci: String,
    val resultingFen: String,
    val expectedAfterResponseFen: String = "",
    val opponentProbability: Float = 0f
)

internal enum class PremovePhase {
    IDLE,
    PREPARING,
    ARMED_SMART,
    SITE_QUEUED
}

internal enum class PremoveEventType {
    NONE,
    FIRE_SMART,
    NATIVE_CONFIRMED,
    NATIVE_EXPIRED_RESUME_BOT,
    CANCELLED_SURPRISE,
    CANCELLED_TIMEOUT,
    CANCELLED_SESSION
}

internal data class PremoveEvent(
    val type: PremoveEventType = PremoveEventType.NONE,
    val moveUci: String? = null,
    val message: String = ""
) {
    companion object {
        val NONE = PremoveEvent()
    }
}

internal data class PremoveSessionSnapshot(
    val phase: PremovePhase,
    val mode: PremoveMode,
    val rootFen: String,
    val optionCount: Int,
    val queuedMoveUci: String?,
    val blackArrowUci: String?,
    val suppressNormalAutoPlay: Boolean,
    val siteCancelRequested: Boolean
)

/**
 * Separate premove state machine. It intentionally does NOT reuse BotGameSession.pendingMoveUci:
 * after a native site premove is queued, the next transition on the board is the opponent's move,
 * not our premoved move.
 */
internal class PremoveSession(
    private val smartTtlMs: Long = 45_000L,
    private val nativeSafetyTtlMs: Long = 600_000L
) {
    private var generation: Long = 0L
    private var phase: PremovePhase = PremovePhase.IDLE
    private var mode: PremoveMode = PremoveMode.OFF
    private var rootFen: String = ""
    private var plans: List<SmartPremoveOption> = emptyList()
    private var queuedMoveUci: String? = null
    private var queuedFromTo: Pair<Int, Int>? = null
    private var ourSideIsWhite: Boolean = true
    private var expectedPieceType: PieceType? = null
    private var armedAtMs: Long = 0L
    private var deadlineMs: Long = 0L
    private var opponentSeenAtMs: Long? = null
    private var siteCancelRequested: Boolean = false

    companion object {
        fun positionKey(fen: String): String =
            fen.trim().split(Regex("\\s+")).take(4).joinToString(" ")

        private fun sameSquareMove(a: Move?, b: Move?, exactPromotion: Boolean = false): Boolean {
            if (a == null || b == null) return false
            if (a.from != b.from || a.to != b.to) return false
            if (a.promotion != null && b.promotion != null) return a.promotion == b.promotion
            return !exactPromotion || a.promotion == b.promotion
        }

        private fun findLegalMove(board: ChessBoard, candidate: Move?, exactPromotion: Boolean = false): Move? {
            if (candidate == null) return null
            val legal = MoveGenerator.generateLegalMoves(board)
            if (exactPromotion) {
                return legal.firstOrNull { it == candidate || sameSquareMove(it, candidate, exactPromotion = true) }
            }
            return legal.firstOrNull { it.promotion == candidate.promotion && it.from == candidate.from && it.to == candidate.to }
                ?: legal.firstOrNull { it.from == candidate.from && it.to == candidate.to }
        }

        /** Resolves a user-entered UCI (e2e4, e7e8n) or SAN (Nf3, O-O, exd5) for OUR side. */
        fun resolveManualMove(board: ChessBoard, ourColor: Color, rawInput: String): Move? {
            val input = rawInput.trim()
            if (input.isEmpty()) return null
            val ourBoard = if (board.sideToMove == ourColor) board else board.withSideToMove(ourColor)
            val legal = MoveGenerator.generateLegalMoves(ourBoard)
            if (legal.isEmpty()) return null

            val uciCandidate = runCatching { Move.fromUci(input.lowercase()) }.getOrNull()
            if (uciCandidate != null) {
                val exact = legal.firstOrNull { it == uciCandidate }
                if (exact != null) return exact
                val sameSquares = legal.filter { it.from == uciCandidate.from && it.to == uciCandidate.to }
                return sameSquares.firstOrNull { it.promotion == PieceType.QUEEN } ?: sameSquares.firstOrNull()
            }

            val cleanSan = input.removeSuffix("+").removeSuffix("#")
            return legal.firstOrNull { mv ->
                val san = BoardInsightsAnalyzer.moveToSan(ourBoard, mv)
                val bare = san.removeSuffix("+").removeSuffix("#")
                bare.equals(cleanSan, ignoreCase = true)
            }
        }
    }

    @Synchronized
    fun generation(): Long = generation

    @Synchronized
    fun currentPhase(): PremovePhase = phase

    @Synchronized
    fun suppressesNormalAutoPlay(): Boolean =
        phase == PremovePhase.SITE_QUEUED

    @Synchronized
    fun blackArrowUci(): String? {
        if (siteCancelRequested) return null
        return when (phase) {
            PremovePhase.ARMED_SMART -> plans.firstOrNull()?.responseUci
            PremovePhase.SITE_QUEUED -> queuedMoveUci
            else -> null
        }
    }

    @Synchronized
    fun blackArrowMove(): Move? = blackArrowUci()?.let { Move.fromUci(it) }

    @Synchronized
    fun statusText(): String = when (phase) {
        PremovePhase.IDLE -> "Premove idle"
        PremovePhase.PREPARING -> "Maia is preparing smart premove..."
        PremovePhase.ARMED_SMART -> {
            val first = plans.firstOrNull()
            val pct = ((first?.opponentProbability ?: 0f) * 100f).toInt().coerceIn(1, 99)
            val sanHint = first?.let { " · ${it.responseUci}" } ?: ""
            "Smart premove armed (${plans.size} trigger${if (plans.size == 1) "" else "s"})$sanHint · top trigger $pct%"
        }
        PremovePhase.SITE_QUEUED -> when {
            siteCancelRequested -> "Site premove cancel pending — guarding turn sync..."
            opponentSeenAtMs == null -> "Manual premove queued on site (black arrow) · $queuedMoveUci"
            else -> "Opponent moved — confirming site premove $queuedMoveUci..."
        }
    }

    @Synchronized
    fun snapshot(): PremoveSessionSnapshot = PremoveSessionSnapshot(
        phase = phase,
        mode = mode,
        rootFen = rootFen,
        optionCount = plans.size,
        queuedMoveUci = queuedMoveUci,
        blackArrowUci = blackArrowUci(),
        suppressNormalAutoPlay = suppressesNormalAutoPlay(),
        siteCancelRequested = siteCancelRequested
    )

    private fun clearInternalLocked() {
        generation++
        phase = PremovePhase.IDLE
        mode = PremoveMode.OFF
        rootFen = ""
        plans = emptyList()
        queuedMoveUci = null
        queuedFromTo = null
        expectedPieceType = null
        armedAtMs = 0L
        deadlineMs = 0L
        opponentSeenAtMs = null
        siteCancelRequested = false
    }

    @Synchronized
    fun forceReset() {
        clearInternalLocked()
    }

    /** Starts Smart preparation; returns token to validate async results, or -1 if a site premove is active. */
    @Synchronized
    fun beginSmartPreparation(board: ChessBoard, nowMs: Long): Long {
        if (phase == PremovePhase.SITE_QUEUED) return -1L
        clearInternalLocked()
        generation++
        phase = PremovePhase.PREPARING
        mode = PremoveMode.SMART
        rootFen = board.toFen()
        armedAtMs = nowMs
        deadlineMs = nowMs + smartTtlMs * 3L
        return generation
    }

    @Synchronized
    fun isPreparationValid(token: Long, board: ChessBoard): Boolean =
        phase == PremovePhase.PREPARING && token == generation && positionKey(rootFen) == positionKey(board.toFen())

    @Synchronized
    fun armSmart(
        token: Long,
        board: ChessBoard,
        options: List<SmartPremoveOption>,
        nowMs: Long
    ): Boolean {
        if (phase != PremovePhase.PREPARING || token != generation || positionKey(rootFen) != positionKey(board.toFen())) {
            return false
        }
        val rootLegal = MoveGenerator.generateLegalMoves(board)
        val verified = options.mapNotNull { opt ->
            val oppMove = findLegalMove(board, Move.fromUci(opt.opponentUci), exactPromotion = true) ?: return@mapNotNull null
            if (rootLegal.none { it.from == oppMove.from && it.to == oppMove.to }) return@mapNotNull null
            val afterOpp = runCatching { board.applyMove(oppMove) }.getOrNull() ?: return@mapNotNull null
            // Re-verify the stored resulting position and legal response; never arm an inconsistent plan.
            if (positionKey(afterOpp.toFen()) != positionKey(opt.resultingFen)) return@mapNotNull null
            val respMove = findLegalMove(afterOpp, Move.fromUci(opt.responseUci), exactPromotion = true) ?: return@mapNotNull null
            opt.copy(
                opponentUci = oppMove.toUci(),
                responseUci = respMove.toUci(),
                resultingFen = afterOpp.toFen()
            )
        }.distinctBy { it.opponentUci }

        if (verified.isEmpty()) {
            clearInternalLocked()
            return false
        }
        phase = PremovePhase.ARMED_SMART
        plans = verified
        armedAtMs = nowMs
        deadlineMs = nowMs + smartTtlMs
        return true
    }

    /** Records a native site premove after touch-drag was dispatched during the opponent's turn. */
    @Synchronized
    fun markManualSiteQueued(
        board: ChessBoard,
        ourSideIsWhite: Boolean,
        requestedMove: Move,
        nowMs: Long
    ): Boolean {
        val ourColor = if (ourSideIsWhite) Color.WHITE else Color.BLACK
        if (board.sideToMove == ourColor) return false
        val ourTurnBoard = board.withSideToMove(ourColor)
        val legalMove = findLegalMove(ourTurnBoard, requestedMove, exactPromotion = false) ?: return false

        clearInternalLocked()
        generation++
        phase = PremovePhase.SITE_QUEUED
        mode = PremoveMode.MANUAL
        rootFen = board.toFen()
        queuedMoveUci = legalMove.toUci()
        queuedFromTo = legalMove.from.index to legalMove.to.index
        this.ourSideIsWhite = ourSideIsWhite
        expectedPieceType = ourTurnBoard.pieceAt(legalMove.from)?.type
        armedAtMs = nowMs
        deadlineMs = nowMs + nativeSafetyTtlMs
        siteCancelRequested = false
        return true
    }

    @Synchronized
    fun confirmSiteCancelCompleted() {
        clearInternalLocked()
    }

    /** When the site API cannot cancel immediately, hide arrow but guard bot auto-play until turn sync. */
    @Synchronized
    fun requestSiteCancelGuard() {
        if (phase == PremovePhase.SITE_QUEUED) {
            siteCancelRequested = true
        } else {
            clearInternalLocked()
        }
    }

    private fun isOurQueuedMoveOnBoard(board: ChessBoard): Boolean {
        val uci = queuedMoveUci ?: return false
        val mv = Move.fromUci(uci) ?: return false
        val piece = board.pieceAt(mv.to) ?: return false
        val expectedColor = if (ourSideIsWhite) Color.WHITE else Color.BLACK
        if (piece.color != expectedColor) return false
        val promoType = mv.promotion
        return if (promoType != null) piece.type == promoType else piece.type == expectedPieceType
    }

    @Synchronized
    fun onPositionChanged(
        board: ChessBoard,
        transitionUci: String?,
        nowMs: Long,
        active: Boolean
    ): PremoveEvent = when (phase) {
        PremovePhase.PREPARING -> {
            if (!active || positionKey(board.toFen()) != positionKey(rootFen)) {
                clearInternalLocked()
                PremoveEvent(PremoveEventType.CANCELLED_SESSION, message = "Position changed before premove armed")
            } else {
                PremoveEvent.NONE
            }
        }

        PremovePhase.ARMED_SMART -> {
            if (!active) {
                clearInternalLocked()
                PremoveEvent(PremoveEventType.CANCELLED_SESSION, message = "Smart premove cancelled (bot inactive)")
            } else if (positionKey(board.toFen()) == positionKey(rootFen)) {
                PremoveEvent.NONE
            } else {
                val matchedByFen = plans.firstOrNull { positionKey(it.resultingFen) == positionKey(board.toFen()) }
                val matched = if (matchedByFen != null) {
                    matchedByFen
                } else if (transitionUci != null) {
                    plans.firstOrNull { opt ->
                        val om = Move.fromUci(opt.opponentUci)
                        sameSquareMove(om, Move.fromUci(transitionUci)) && positionKey(opt.resultingFen) == positionKey(board.toFen())
                    }
                } else {
                    null
                }

                if (matched != null) {
                    val response = findLegalMove(board, Move.fromUci(matched.responseUci), exactPromotion = false)
                    if (response != null) {
                        clearInternalLocked()
                        PremoveEvent(
                            type = PremoveEventType.FIRE_SMART,
                            moveUci = response.toUci(),
                            message = "Trigger ${matched.opponentUci} matched"
                        )
                    } else {
                        clearInternalLocked()
                        PremoveEvent(PremoveEventType.CANCELLED_SURPRISE, message = "Planned response no longer legal — premove cancelled")
                    }
                } else {
                    val label = transitionUci ?: "unexpected board change"
                    clearInternalLocked()
                    PremoveEvent(PremoveEventType.CANCELLED_SURPRISE, message = "Premove cancelled — opponent played $label")
                }
            }
        }

        PremovePhase.SITE_QUEUED -> {
            if (!active) {
                clearInternalLocked()
                PremoveEvent(PremoveEventType.CANCELLED_SESSION, message = "Manual premove tracking stopped (bot paused)")
            } else {
                val ourColor = if (ourSideIsWhite) Color.WHITE else Color.BLACK
                if (board.sideToMove != ourColor) {
                    // Our turn has already passed: either our premove or another user move was played.
                    val ourTransition = transitionUci != null &&
                        findSquaresMatch(queuedMoveUci, transitionUci)
                    val confirmed = (ourTransition || isOurQueuedMoveOnBoard(board))
                    val uci = queuedMoveUci
                    clearInternalLocked()
                    if (confirmed) {
                        PremoveEvent(PremoveEventType.NATIVE_CONFIRMED, moveUci = uci, message = "Manual premove played: $uci")
                    } else {
                        PremoveEvent(PremoveEventType.CANCELLED_SESSION, message = "Turn moved before queued premove — premove state cleared")
                    }
                } else if (positionKey(board.toFen()) != positionKey(rootFen) && opponentSeenAtMs == null) {
                    opponentSeenAtMs = nowMs
                    PremoveEvent.NONE
                } else {
                    PremoveEvent.NONE
                }
            }
        }

        PremovePhase.IDLE -> PremoveEvent.NONE
    }

    @Synchronized
    fun onTick(board: ChessBoard?, nowMs: Long, active: Boolean, nativeGraceMs: Long = 900L): PremoveEvent {
        return when (phase) {
            PremovePhase.PREPARING -> {
                if (!active || nowMs > deadlineMs) {
                    clearInternalLocked()
                    PremoveEvent(PremoveEventType.CANCELLED_TIMEOUT, message = "Smart premove preparation timed out")
                } else PremoveEvent.NONE
            }

            PremovePhase.ARMED_SMART -> {
                if (!active) {
                    clearInternalLocked()
                    PremoveEvent(PremoveEventType.CANCELLED_SESSION, message = "Smart premove cancelled")
                } else if (nowMs > deadlineMs) {
                    clearInternalLocked()
                    PremoveEvent(PremoveEventType.CANCELLED_TIMEOUT, message = "Smart premove expired without trigger")
                } else if (board != null && positionKey(board.toFen()) != positionKey(rootFen)) {
                    clearInternalLocked()
                    PremoveEvent(PremoveEventType.CANCELLED_SURPRISE, message = "Board changed — stale premove cleared")
                } else PremoveEvent.NONE
            }

            PremovePhase.SITE_QUEUED -> {
                if (!active) {
                    clearInternalLocked()
                    PremoveEvent(PremoveEventType.CANCELLED_SESSION, message = "Manual premove guard released")
                } else {
                    val seenAt = opponentSeenAtMs
                    val ourColor = if (ourSideIsWhite) Color.WHITE else Color.BLACK
                    if (seenAt != null && nowMs - seenAt >= nativeGraceMs && board != null && board.sideToMove == ourColor) {
                        clearInternalLocked()
                        PremoveEvent(
                            PremoveEventType.NATIVE_EXPIRED_RESUME_BOT,
                            message = "Site premove did not fire — normal bot turn resumes"
                        )
                    } else if (nowMs > deadlineMs && seenAt == null) {
                        clearInternalLocked()
                        PremoveEvent(PremoveEventType.CANCELLED_TIMEOUT, message = "Site premove safety timer expired")
                    } else PremoveEvent.NONE
                }
            }

            PremovePhase.IDLE -> PremoveEvent.NONE
        }
    }

    private fun findSquaresMatch(expectedUci: String?, actualUci: String?): Boolean {
        if (expectedUci == null || actualUci == null) return false
        val e = Move.fromUci(expectedUci)
        val a = Move.fromUci(actualUci)
        return sameSquareMove(e, a, exactPromotion = false) ||
            (expectedUci.equals(actualUci, ignoreCase = true))
    }
}
