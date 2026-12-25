package com.maiavision

import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Move
import com.maiavision.chess.PieceType
import com.maiavision.chess.Square
import com.maiavision.engine.AnalysisResult
import kotlin.random.Random

/** Position-sensitive, human-like pacing without changing engine move quality. */
internal object BotHumanTiming {
    data class Decision(val delayMs: Long, val label: String)

    fun compute(
        baseDelayMs: Int,
        clockMs: Long,
        fastBullet: Boolean,
        humanVariation: Boolean,
        smartTiming: Boolean,
        board: ChessBoard,
        move: Move,
        analysis: AnalysisResult,
        legalMoveCount: Int,
        opponentLastTo: Square?,
        random: Random = Random.Default
    ): Decision {
        val base = baseDelayMs.coerceIn(50, 5000).toDouble()

        // OFF means the configured Base Delay is respected directly; Smart Timing must not still scale it.
        if (!smartTiming) {
            val minJ = if (fastBullet) 0.92 else 0.85
            val maxJ = if (fastBullet) 1.08 else 1.15
            val jitter = if (humanVariation) minJ + random.nextDouble() * (maxJ - minJ) else 1.0
            val floor = if (clockMs in 1 until 3000L) 10L else 20L
            return Decision((base * jitter).toLong().coerceIn(floor, 5000L), "fixed-delay")
        }

        val clockFactor = when {
            clockMs <= 0L -> 1.0
            clockMs < 4000L -> 0.08
            clockMs < 10000L -> 0.18
            clockMs < 20000L -> 0.35
            clockMs < 45000L -> 0.60
            else -> 1.0
        }
        val scaled = base * clockFactor

        val top = analysis.maiaTopMoves.firstOrNull()
        val second = analysis.maiaTopMoves.getOrNull(1)
        val topProb = top?.probability ?: 0f
        val gap = if (topProb > 0f && second?.probability != null) {
            (topProb - second.probability).coerceAtLeast(0f)
        } else 1f
        val topFlagged = top != null && top.move in analysis.blunderMoves
        val uncertain = analysis.blunderShieldTriggered || topFlagged || (topProb > 0f && gap < 0.12f)
        val mover = board.pieceAt(move.from)
        val captured = board.pieceAt(move.to)
        val isCapture = captured != null || (mover?.type == PieceType.PAWN && move.to == board.enPassantSquare)
        val isRecapture = isCapture && opponentLastTo != null && move.to == opponentLastTo
        val singlePlan = legalMoveCount == 1 || (topProb >= 0.68f && gap >= 0.24f)
        val quickMove = !uncertain && (isRecapture || singlePlan)

        if (clockMs in 1 until 5000L) {
            val floor = if (clockMs < 2000L) 8L else 15L
            val factor = when { quickMove -> 0.7; uncertain -> 1.35; else -> 1.0 }
            return Decision((scaled * factor).toLong().coerceAtLeast(floor), if (quickMove) "scramble-quick" else "scramble")
        }

        if (quickMove) {
            val d = (scaled * 0.52).toLong()
            return if (fastBullet) {
                Decision(d.coerceIn(30L, 60L), "quick-recapture")
            } else {
                Decision(d.coerceIn(60L, 420L), "clear-plan")
            }
        }

        if (uncertain) {
            val extra = if (fastBullet) {
                (90L + random.nextInt(0, 71)).toLong()
            } else {
                (150L + random.nextInt(0, 151)).toLong()
            }
            return if (fastBullet) {
                Decision((scaled.coerceAtMost(100.0).toLong() + extra).coerceIn(150L, 300L), "complex-guard")
            } else {
                Decision((scaled.toLong() + extra).coerceIn(220L, 2400L), "complex-think")
            }
        }

        val minJ = if (fastBullet) 0.85 else 0.82
        val maxJ = if (fastBullet) 1.15 else 1.24
        val jitter = if (humanVariation) minJ + random.nextDouble() * (maxJ - minJ) else 1.0
        return Decision((scaled * jitter).toLong().coerceAtLeast(25L), "normal")
    }
}
