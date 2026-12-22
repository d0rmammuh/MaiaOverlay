package com.maiaoverlay.chess

import kotlin.math.abs

enum class MoveClassification(val label: String) {
    BEST("Best"),
    GOOD("Good"),
    INACCURACY("Inaccuracy"),
    MISTAKE("Mistake"),
    BLUNDER("Blunder")
}

data class GameReviewSummary(
    val moveCount: Int,
    val best: Int,
    val good: Int,
    val inaccuracy: Int,
    val mistake: Int,
    val blunder: Int,
    val estimatedAccuracyPct: Int,
    val lastClassification: MoveClassification?,
    val lastDeltaPawns: Float?
)

/**
 * Tracks UCI moves, detects blunders from evaluation swings, computes estimated Accuracy %,
 * and exports a clean PGN string for Lichess/Chess.com review.
 */
class GameReviewTracker {
    private val uciMoves = ArrayList<String>()
    private var lastEvalWhiteCp: Int? = null
    private val classifications = ArrayList<MoveClassification>()

    var lastClassification: MoveClassification? = null
        private set
    var lastDeltaPawns: Float? = null
        private set

    fun reset() {
        uciMoves.clear()
        classifications.clear()
        lastEvalWhiteCp = null
        lastClassification = null
        lastDeltaPawns = null
    }

    fun recordMove(uci: String) {
        uciMoves.add(uci)
    }

    fun getUciMoves(): List<String> = uciMoves.toList()

    /**
     * Evaluates the swing caused by the move just played.
     * Returns true if the swing qualifies as a BLUNDER (>= [blunderThresholdCp]).
     */
    fun recordEvalAfterMove(
        newEvalWhiteCp: Int,
        movedBy: Color,
        blunderThresholdCp: Int = 200
    ): Boolean {
        val prev = lastEvalWhiteCp
        lastEvalWhiteCp = newEvalWhiteCp
        if (prev == null) return false

        // Positive loss means the side that just moved worsened their position
        val lossCp = if (movedBy == Color.WHITE) (prev - newEvalWhiteCp) else (newEvalWhiteCp - prev)
        lastDeltaPawns = -lossCp / 100f

        val cls = when {
            lossCp <= 25 -> MoveClassification.BEST
            lossCp <= 65 -> MoveClassification.GOOD
            lossCp <= 120 -> MoveClassification.INACCURACY
            lossCp < blunderThresholdCp -> MoveClassification.MISTAKE
            else -> MoveClassification.BLUNDER
        }
        classifications.add(cls)
        lastClassification = cls
        return cls == MoveClassification.BLUNDER
    }

    fun summary(): GameReviewSummary {
        var best = 0; var good = 0; var inacc = 0; var mist = 0; var blun = 0
        for (c in classifications) {
            when (c) {
                MoveClassification.BEST -> best++
                MoveClassification.GOOD -> good++
                MoveClassification.INACCURACY -> inacc++
                MoveClassification.MISTAKE -> mist++
                MoveClassification.BLUNDER -> blun++
            }
        }
        val total = classifications.size
        val accuracy = if (total == 0) {
            100
        } else {
            val weighted = (best * 100 + good * 86 + inacc * 65 + mist * 38 + blun * 10).toFloat() / total
            weighted.toInt().coerceIn(0, 100)
        }
        return GameReviewSummary(
            moveCount = uciMoves.size,
            best = best,
            good = good,
            inaccuracy = inacc,
            mistake = mist,
            blunder = blun,
            estimatedAccuracyPct = accuracy,
            lastClassification = lastClassification,
            lastDeltaPawns = lastDeltaPawns
        )
    }

    fun exportPgn(): String {
        val opening = OpeningBook.lookup(uciMoves) ?: "Unknown"
        val sb = StringBuilder()
        sb.appendLine("[Event \"MaiaOverlay Live Game\"]")
        sb.appendLine("[Opening \"$opening\"]")
        sb.appendLine("[Result \"*\"]")
        sb.appendLine()
        for (i in uciMoves.indices) {
            if (i % 2 == 0) sb.append("${i / 2 + 1}. ")
            sb.append(uciMoves[i]).append(' ')
        }
        sb.append('*')
        return sb.toString()
    }
}
