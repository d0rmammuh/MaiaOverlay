package com.maiavision.engine

import com.maiavision.chess.Move
import com.maiavision.chess.WdlProbs

enum class EngineSource {
    MAIA_ELO_1,
    MAIA_ELO_2
}

data class EngineMoveRecommendation(
    val source: EngineSource,
    val move: Move,
    val tagText: String,
    val probability: Float? = null,
    // Mover-perspective expected centipawns derived from Maia's Value head.
    val centipawns: Int? = null,
    val mateIn: Int? = null,
    val elo: Int? = null
)

data class AnalysisResult(
    val fen: String = "",
    val maia1: EngineMoveRecommendation? = null,
    val maia2: EngineMoveRecommendation? = null,
    val maiaTopMoves: List<EngineMoveRecommendation> = emptyList(),
    val threatMove: Move? = null,
    val pvLine: List<String> = emptyList(),
    val isAnalyzing: Boolean = false,
    val blunderShieldTriggered: Boolean = false,
    val shieldedMaiaMove: Move? = null,
    val shieldReason: String? = null,
    val blunderMoves: Map<Move, String> = emptyMap(),
    val dualEloAgreedOnTop: Boolean = false,
    val maiaWdl: WdlProbs? = null,
    val maiaEvalWhiteCp: Int? = null,
    val maiaEvalWhiteMate: Int? = null,
    val maiaContinuationLine: String? = null,
    // Maia Value-head expected score (for our side) after playing each candidate move.
    val maiaMoveWinProbs: Map<Move, Float> = emptyMap(),
    val maiaMoveEvalWhiteCp: Map<Move, Int> = emptyMap(),
    val maiaOpponentReplies: Map<Move, Move> = emptyMap(),
    val stageOneReady: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val evalWhiteCp: Int? get() = maiaEvalWhiteCp
    val evalWhiteMate: Int? get() = maiaEvalWhiteMate

    fun activeRecommendations(
        showMaia1: Boolean,
        showMaia2: Boolean
    ): List<EngineMoveRecommendation> = buildList(3) {
        if (maiaTopMoves.isNotEmpty()) {
            maiaTopMoves.forEach { rec ->
                val visible = if (rec.source == EngineSource.MAIA_ELO_2) showMaia2 else showMaia1
                if (visible) add(rec)
            }
        } else {
            if (showMaia1 && maia1 != null) add(maia1)
            if (showMaia2 && maia2 != null && maia2 != maia1) add(maia2)
        }
    }
}
