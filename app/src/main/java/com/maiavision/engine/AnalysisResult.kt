package com.maiavision.engine

import com.maiavision.chess.Move
import com.maiavision.chess.WdlProbs

enum class EngineSource {
    MAIA_ELO_1,
    MAIA_ELO_2,
    STOCKFISH
}

data class EngineMoveRecommendation(
    val source: EngineSource,
    val move: Move,
    val tagText: String,
    val probability: Float? = null,
    val centipawns: Int? = null,
    val mateIn: Int? = null,
    val elo: Int? = null
)

data class AnalysisResult(
    val fen: String = "",
    val maia1: EngineMoveRecommendation? = null,
    val maia2: EngineMoveRecommendation? = null,
    val maiaTopMoves: List<EngineMoveRecommendation> = emptyList(),
    val stockfish: EngineMoveRecommendation? = null,
    val altStockfishMoves: List<EngineMoveRecommendation> = emptyList(),
    val threatMove: Move? = null,
    val pvLine: List<String> = emptyList(),
    val usedCloud: Boolean = false,
    val isAnalyzing: Boolean = false,
    val blunderShieldTriggered: Boolean = false,
    val shieldedMaiaMove: Move? = null,
    val shieldReason: String? = null,
    val blunderMoves: Map<Move, String> = emptyMap(),
    val dualEloAgreedOnTop: Boolean = false,
    val maiaWdl: WdlProbs? = null,
    val maiaEvalWhiteCp: Int? = null,
    val maiaContinuationLine: String? = null,
    // Maia Value-head win probability (for our side) after playing each candidate move.
    val maiaMoveWinProbs: Map<Move, Float> = emptyMap(),
    // True once Maia Stage-1 candidates are ready (bot Bullet fast-path can play without waiting for Stockfish).
    val stageOneReady: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val evalWhiteCp: Int? get() = stockfish?.centipawns ?: maiaEvalWhiteCp
    val evalWhiteMate: Int? get() = stockfish?.mateIn

    fun activeRecommendations(
        showMaia1: Boolean,
        showMaia2: Boolean,
        showStockfish: Boolean
    ): List<EngineMoveRecommendation> = buildList(3) {
        if (showMaia1 && maia1 != null) add(maia1)
        if (showMaia2 && maia2 != null) add(maia2)
        if (showStockfish && stockfish != null) add(stockfish)
    }
}
