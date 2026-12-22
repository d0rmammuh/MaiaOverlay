package com.maiaoverlay.chess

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
    val lastDeltaPawns: Float?,
    val whiteAccuracyPct: Int = estimatedAccuracyPct,
    val blackAccuracyPct: Int = estimatedAccuracyPct,
    val evalHistoryWhiteCp: List<Int> = emptyList()
)

/**
 * Tracks UCI moves, detects blunders from evaluation swings, computes separate White & Black
 * Accuracy %, records the full centipawn eval curve for the Mini Review Graph, and exports PGN.
 */
class GameReviewTracker {
    private val uciMoves = ArrayList<String>()
    private var lastEvalWhiteCp: Int? = null
    private val classifications = ArrayList<MoveClassification>()
    private val whiteClassifications = ArrayList<MoveClassification>()
    private val blackClassifications = ArrayList<MoveClassification>()
    private val evalHistoryWhiteCp = ArrayList<Int>()

    var lastClassification: MoveClassification? = null
        private set
    var lastDeltaPawns: Float? = null
        private set

    fun reset() {
        uciMoves.clear()
        classifications.clear()
        whiteClassifications.clear()
        blackClassifications.clear()
        evalHistoryWhiteCp.clear()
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
        evalHistoryWhiteCp.add(newEvalWhiteCp.coerceIn(-1000, 1000))
        if (evalHistoryWhiteCp.size > 160) evalHistoryWhiteCp.removeAt(0)
        if (prev == null) return false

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
        if (movedBy == Color.WHITE) whiteClassifications.add(cls) else blackClassifications.add(cls)
        lastClassification = cls
        return cls == MoveClassification.BLUNDER
    }

    private fun computeAccuracy(list: List<MoveClassification>): Int {
        if (list.isEmpty()) return 100
        var sum = 0f
        for (c in list) {
            sum += when (c) {
                MoveClassification.BEST -> 100f
                MoveClassification.GOOD -> 86f
                MoveClassification.INACCURACY -> 65f
                MoveClassification.MISTAKE -> 38f
                MoveClassification.BLUNDER -> 10f
            }
        }
        return (sum / list.size).toInt().coerceIn(0, 100)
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
        val overallAcc = computeAccuracy(classifications)
        return GameReviewSummary(
            moveCount = uciMoves.size,
            best = best,
            good = good,
            inaccuracy = inacc,
            mistake = mist,
            blunder = blun,
            estimatedAccuracyPct = overallAcc,
            lastClassification = lastClassification,
            lastDeltaPawns = lastDeltaPawns,
            whiteAccuracyPct = computeAccuracy(whiteClassifications),
            blackAccuracyPct = computeAccuracy(blackClassifications),
            evalHistoryWhiteCp = evalHistoryWhiteCp.toList()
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
