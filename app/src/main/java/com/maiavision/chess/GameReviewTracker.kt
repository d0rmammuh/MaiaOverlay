package com.maiavision.chess

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

enum class MoveClassification(
    val label: String,
    val symbol: String,
    val colorHex: String
) {
    BRILLIANT("Brilliant", "!!", "#26C2A3"),
    GREAT("Great", "!", "#749BBF"),
    BEST("Best", "★", "#5BA829"),
    EXCELLENT("Excellent", "✓✓", "#6EAF20"),
    GOOD("Good", "✓", "#73A45A"),
    BOOK("Book", "📖", "#C49A2A"),
    INACCURACY("Inaccuracy", "?!", "#E8BA02"),
    MISTAKE("Mistake", "?", "#E5820D"),
    MISS("Miss", "×", "#D45959"),
    BLUNDER("Blunder", "??", "#CF3120")
}

data class KeyMoment(
    val moveNumber: Int,
    val movedByWhite: Boolean,
    val playedUci: String,
    val bestUci: String?,
    val classification: MoveClassification,
    val plyIndex: Int = 0,
    val evalBeforeCp: Int = 0,
    val evalAfterCp: Int = 0
)

data class ReviewedMove(
    val plyIndex: Int,
    val moveNumber: Int,
    val movedByWhite: Boolean,
    val playedUci: String,
    val bestUci: String?,
    val classification: MoveClassification,
    val evalBeforeCp: Int,
    val evalAfterCp: Int,
    val accuracyPct: Int
)

data class SideClassificationCounts(
    val brilliant: Int = 0,
    val great: Int = 0,
    val best: Int = 0,
    val excellent: Int = 0,
    val good: Int = 0,
    val book: Int = 0,
    val inaccuracy: Int = 0,
    val mistake: Int = 0,
    val miss: Int = 0,
    val blunder: Int = 0
)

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
    val whiteEstElo: Int = 1200,
    val blackEstElo: Int = 1200,
    val whiteCounts: SideClassificationCounts = SideClassificationCounts(),
    val blackCounts: SideClassificationCounts = SideClassificationCounts(),
    val evalHistoryWhiteCp: List<Int> = emptyList(),
    val keyMoments: List<KeyMoment> = emptyList(),
    val reviewedMoves: List<ReviewedMove> = emptyList(),
    val uciMoves: List<String> = emptyList(),
    val openingAccuracyPct: Int? = null,
    val middlegameAccuracyPct: Int? = null,
    val endgameAccuracyPct: Int? = null
)

/**
 * Chess.com / Lichess Expected-Points (Win%) 10-tier move classifier & Game Review engine.
 *
 * Uses Win% logistic curve instead of raw centipawn deltas so winning positions
 * (+8.0 -> +5.5) are NEVER falsely flagged as Blunders, detects genuine Missed Wins (MISS),
 * and requires a real sacrifice for Brilliant moves.
 */
class GameReviewTracker {
    private val uciMoves = ArrayList<String>()
    private var lastEvalWhiteCp: Int? = null
    private val classifications = ArrayList<MoveClassification>()
    private val whiteMoveAccuracies = ArrayList<Float>()
    private val blackMoveAccuracies = ArrayList<Float>()
    private val whiteClassifications = ArrayList<MoveClassification>()
    private val blackClassifications = ArrayList<MoveClassification>()
    private val evalHistoryWhiteCp = ArrayList<Int>()
    private val keyMoments = ArrayList<KeyMoment>()
    private val reviewedMoves = ArrayList<ReviewedMove>()

    var lastClassification: MoveClassification? = null
        private set
    var lastDeltaPawns: Float? = null
        private set

    fun reset() {
        uciMoves.clear()
        classifications.clear()
        whiteMoveAccuracies.clear()
        blackMoveAccuracies.clear()
        whiteClassifications.clear()
        blackClassifications.clear()
        evalHistoryWhiteCp.clear()
        keyMoments.clear()
        reviewedMoves.clear()
        lastEvalWhiteCp = null
        lastClassification = null
        lastDeltaPawns = null
    }

    fun recordMove(uci: String) {
        uciMoves.add(uci)
    }

    fun getUciMoves(): List<String> = uciMoves.toList()

    /**
     * Converts White-perspective centipawns to White Expected Win % (0.0..100.0)
     * using the standard Lichess / Chess.com logistic curve.
     */
    fun whiteWinProbability(whiteCp: Int): Float {
        val clamped = whiteCp.coerceIn(-1500, 1500)
        val winPct = 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * clamped)) - 1.0)
        return winPct.toFloat().coerceIn(0f, 100f)
    }

    private fun moveAccuracyFromWinLoss(winProbLoss: Float): Float {
        val loss = winProbLoss.coerceAtLeast(0f)
        if (loss <= 0.5f) return 100f
        val acc = 103.1668 * exp(-0.04354 * loss) - 3.1669
        return acc.toFloat().coerceIn(0f, 100f)
    }

    /**
     * Classifies the move just played using Win% loss + exact engine best-move check.
     * Returns the assigned [MoveClassification].
     */
    fun classifyAndRecordMove(
        newEvalWhiteCp: Int,
        movedBy: Color,
        isBookMove: Boolean = false,
        matchedEngineBest: Boolean = false,
        wasMaterialSacrifice: Boolean = false,
        secondBestWinGapPct: Float = 0f,
        playedUci: String? = null,
        bestUci: String? = null
    ): MoveClassification {
        val prevCp = lastEvalWhiteCp
        lastEvalWhiteCp = newEvalWhiteCp
        evalHistoryWhiteCp.add(newEvalWhiteCp.coerceIn(-1000, 1000))
        if (evalHistoryWhiteCp.size > 160) evalHistoryWhiteCp.removeAt(0)

        val plyIdx = (uciMoves.size - 1).coerceAtLeast(0)
        val moveNumNow = (plyIdx / 2) + 1
        val playedNow = playedUci ?: uciMoves.lastOrNull() ?: ""

        if (isBookMove) {
            lastDeltaPawns = 0f
            recordSide(movedBy, MoveClassification.BOOK, 100f)
            if (playedNow.isNotEmpty()) {
                reviewedMoves.add(
                    ReviewedMove(plyIdx, moveNumNow, movedBy == Color.WHITE, playedNow, bestUci, MoveClassification.BOOK, prevCp ?: newEvalWhiteCp, newEvalWhiteCp, 100)
                )
            }
            return MoveClassification.BOOK
        }

        if (prevCp == null) {
            lastDeltaPawns = 0f
            recordSide(movedBy, MoveClassification.BEST, 100f)
            if (playedNow.isNotEmpty()) {
                reviewedMoves.add(
                    ReviewedMove(plyIdx, moveNumNow, movedBy == Color.WHITE, playedNow, bestUci, MoveClassification.BEST, newEvalWhiteCp, newEvalWhiteCp, 100)
                )
            }
            return MoveClassification.BEST
        }

        val prevWinWhite = whiteWinProbability(prevCp)
        val newWinWhite = whiteWinProbability(newEvalWhiteCp)
        val prevMoverWin = if (movedBy == Color.WHITE) prevWinWhite else (100f - prevWinWhite)
        val newMoverWin = if (movedBy == Color.WHITE) newWinWhite else (100f - newWinWhite)

        // Win% lost by the mover (positive = worse, negative = position improved)
        val winLoss = (prevMoverWin - newMoverWin).coerceAtLeast(0f)
        val cpDeltaMover = if (movedBy == Color.WHITE) (newEvalWhiteCp - prevCp) else (prevCp - newEvalWhiteCp)
        lastDeltaPawns = cpDeltaMover / 100f

        val cls = when {
            // Genuine Brilliant: real sacrifice in a non-trivial position
            wasMaterialSacrifice && prevMoverWin in 22f..88f && newMoverWin >= 45f && winLoss <= 2.0f ->
                MoveClassification.BRILLIANT

            // Great Move: exact/near-best move that was the ONLY good move
            (matchedEngineBest || winLoss <= 1.2f) && secondBestWinGapPct >= 11f && prevMoverWin in 18f..88f ->
                MoveClassification.GREAT

            // Best Move: matches engine #1 or negligible win% loss
            matchedEngineBest || winLoss <= 1.8f ->
                MoveClassification.BEST

            // Excellent Move
            winLoss <= 4.5f ->
                MoveClassification.EXCELLENT

            // Good Move
            winLoss <= 9.0f ->
                MoveClassification.GOOD

            // Inaccuracy
            winLoss <= 15.0f ->
                MoveClassification.INACCURACY

            // Miss: had a clear winning advantage (>= 68% win prob) and missed the win,
            // dropping back to roughly equal/slightly better (>= 44% win prob) without losing outright
            prevMoverWin >= 68f && newMoverWin >= 44f && winLoss >= 18f ->
                MoveClassification.MISS

            // Mistake
            winLoss <= 23.0f ->
                MoveClassification.MISTAKE

            // Blunder: genuine >23% expected win probability drop
            else ->
                MoveClassification.BLUNDER
        }

        val acc = if (matchedEngineBest) 100f else moveAccuracyFromWinLoss(winLoss)
        recordSide(movedBy, cls, acc)
        if (playedNow.isNotEmpty()) {
            reviewedMoves.add(
                ReviewedMove(
                    plyIndex = plyIdx,
                    moveNumber = moveNumNow,
                    movedByWhite = movedBy == Color.WHITE,
                    playedUci = playedNow,
                    bestUci = bestUci,
                    classification = cls,
                    evalBeforeCp = prevCp,
                    evalAfterCp = newEvalWhiteCp,
                    accuracyPct = acc.roundToInt().coerceIn(0, 100)
                )
            )
        }
        if (cls == MoveClassification.BLUNDER || cls == MoveClassification.MISS || cls == MoveClassification.MISTAKE || cls == MoveClassification.BRILLIANT) {
            if (playedNow.isNotEmpty()) {
                keyMoments.add(
                    KeyMoment(
                        moveNumber = moveNumNow,
                        movedByWhite = movedBy == Color.WHITE,
                        playedUci = playedNow,
                        bestUci = bestUci,
                        classification = cls,
                        plyIndex = plyIdx,
                        evalBeforeCp = prevCp,
                        evalAfterCp = newEvalWhiteCp
                    )
                )
            }
        }
        return cls
    }

    /** Backward-compatible overload */
    fun recordEvalAfterMove(
        newEvalWhiteCp: Int,
        movedBy: Color,
        blunderThresholdCp: Int = 200
    ): Boolean {
        val cls = classifyAndRecordMove(newEvalWhiteCp, movedBy)
        return cls == MoveClassification.BLUNDER
    }

    private fun recordSide(movedBy: Color, cls: MoveClassification, accuracy: Float) {
        classifications.add(cls)
        lastClassification = cls
        if (movedBy == Color.WHITE) {
            whiteClassifications.add(cls)
            whiteMoveAccuracies.add(accuracy)
        } else {
            blackClassifications.add(cls)
            blackMoveAccuracies.add(accuracy)
        }
    }

    private fun countSide(list: List<MoveClassification>): SideClassificationCounts {
        var br = 0; var gr = 0; var be = 0; var ex = 0; var go = 0; var bk = 0; var inacc = 0; var mi = 0; var ms = 0; var bl = 0
        for (c in list) {
            when (c) {
                MoveClassification.BRILLIANT -> br++
                MoveClassification.GREAT -> gr++
                MoveClassification.BEST -> be++
                MoveClassification.EXCELLENT -> ex++
                MoveClassification.GOOD -> go++
                MoveClassification.BOOK -> bk++
                MoveClassification.INACCURACY -> inacc++
                MoveClassification.MISTAKE -> mi++
                MoveClassification.MISS -> ms++
                MoveClassification.BLUNDER -> bl++
            }
        }
        return SideClassificationCounts(br, gr, be, ex, go, bk, inacc, mi, ms, bl)
    }

    private fun avgAccuracy(accs: List<Float>): Int {
        if (accs.isEmpty()) return 100
        return (accs.sum() / accs.size).roundToInt().coerceIn(0, 100)
    }

    private fun estimateRatingFromAccuracy(accPct: Int): Int {
        val est = when {
            accPct >= 95 -> 2200 + (accPct - 95) * 80
            accPct >= 88 -> 1750 + (accPct - 88) * 64
            accPct >= 78 -> 1300 + (accPct - 78) * 45
            accPct >= 65 -> 850 + (accPct - 65) * 34
            else -> 400 + (accPct * 7)
        }
        return ((est / 50) * 50).coerceIn(400, 2800)
    }

    fun summary(): GameReviewSummary {
        val wc = countSide(whiteClassifications)
        val bc = countSide(blackClassifications)
        val allAcc = avgAccuracy(whiteMoveAccuracies + blackMoveAccuracies)
        val wAcc = avgAccuracy(whiteMoveAccuracies)
        val bAcc = avgAccuracy(blackMoveAccuracies)
        return GameReviewSummary(
            moveCount = uciMoves.size,
            best = wc.brilliant + wc.great + wc.best + bc.brilliant + bc.great + bc.best,
            good = wc.excellent + wc.good + wc.book + bc.excellent + bc.good + bc.book,
            inaccuracy = wc.inaccuracy + bc.inaccuracy,
            mistake = wc.mistake + bc.mistake + wc.miss + bc.miss,
            blunder = wc.blunder + bc.blunder,
            estimatedAccuracyPct = allAcc,
            lastClassification = lastClassification,
            lastDeltaPawns = lastDeltaPawns,
            whiteAccuracyPct = wAcc,
            blackAccuracyPct = bAcc,
            whiteEstElo = estimateRatingFromAccuracy(wAcc),
            blackEstElo = estimateRatingFromAccuracy(bAcc),
            whiteCounts = wc,
            blackCounts = bc,
            evalHistoryWhiteCp = evalHistoryWhiteCp.toList(),
            keyMoments = keyMoments.toList(),
            reviewedMoves = reviewedMoves.toList(),
            uciMoves = uciMoves.toList(),
            openingAccuracyPct = reviewedMoves.filter { it.plyIndex < 16 }.takeIf { it.isNotEmpty() }?.map { it.accuracyPct }?.average()?.roundToInt(),
            middlegameAccuracyPct = reviewedMoves.filter { it.plyIndex in 16..49 }.takeIf { it.isNotEmpty() }?.map { it.accuracyPct }?.average()?.roundToInt(),
            endgameAccuracyPct = reviewedMoves.filter { it.plyIndex >= 50 }.takeIf { it.isNotEmpty() }?.map { it.accuracyPct }?.average()?.roundToInt()
        )
    }

    fun exportPgn(): String {
        val opening = OpeningBook.lookup(uciMoves) ?: "Unknown"
        val sb = StringBuilder()
        sb.appendLine("[Event \"Maia Vision Live Game\"]")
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
