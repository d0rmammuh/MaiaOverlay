package com.maiavision

import com.maiavision.chess.ChessBoard
import com.maiavision.chess.Move
import com.maiavision.chess.MoveGenerator
import com.maiavision.chess.PieceType
import com.maiavision.chess.TacticalScanner
import com.maiavision.data.BotEngineStyle
import com.maiavision.data.BotPlayMode
import com.maiavision.engine.AnalysisResult
import kotlin.math.exp
import kotlin.random.Random

/** Maia-only bot move selector. Never invents a non-Maia fallback move. */
internal object BotMoveSelector {
    fun isBotTurn(board: ChessBoard, mode: BotPlayMode, playerIsWhite: Boolean): Boolean {
        return when (mode) {
            BotPlayMode.MY_SIDE -> board.sideToMove == if (playerIsWhite) {
                com.maiavision.chess.Color.WHITE
            } else {
                com.maiavision.chess.Color.BLACK
            }
            BotPlayMode.WHITE -> board.sideToMove == com.maiavision.chess.Color.WHITE
            BotPlayMode.BLACK -> board.sideToMove == com.maiavision.chess.Color.BLACK
            BotPlayMode.BOTH -> true
        }
    }

    fun selectMove(
        board: ChessBoard,
        analysis: AnalysisResult,
        style: BotEngineStyle,
        blunderGuard: Boolean,
        humanVariation: Boolean,
        random: Random = Random.Default,
        humanEnhance: Boolean = true
    ): Move? {
        val legalMoves = MoveGenerator.generateLegalMoves(board)
        if (legalMoves.isEmpty()) return null

        fun matchLegal(candidate: Move?): Move? {
            if (candidate == null) return null
            return legalMoves.firstOrNull { it == candidate }
                ?: legalMoves.firstOrNull { it.from == candidate.from && it.to == candidate.to }
        }

        // Maia candidates only. If Maia has not emitted a candidate yet, return null and let caller wait.
        val pool = buildList {
            analysis.maiaTopMoves.forEach { add(it) }
            analysis.maia1?.let { add(it) }
            analysis.maia2?.let { add(it) }
        }.mapNotNull { rec ->
            val legal = matchLegal(rec.move) ?: return@mapNotNull null
            rec.copy(move = legal)
        }.distinctBy { it.move.toUci() }.take(5)

        if (pool.isEmpty()) return null

        val maxPol = pool.maxOf { (it.probability ?: 0.01f).coerceAtLeast(0.01f) }.coerceAtLeast(0.01f)
        val policyWeight = when {
            !humanEnhance -> 1.0f
            style == BotEngineStyle.MAIA_HUMAN -> 0.68f
            style == BotEngineStyle.MAIA_VALUE -> 0.30f
            else -> 0.50f
        }
        val valueWeight = 1f - policyWeight

        val scored = pool.mapIndexed { idx, rec ->
            val polNorm = ((rec.probability ?: 0.01f).coerceAtLeast(0.01f) / maxPol).coerceIn(0f, 1f)
            val vWin = analysis.maiaMoveWinProbs[rec.move]
            val score = if (humanEnhance && vWin != null) {
                policyWeight * polNorm + valueWeight * vWin.coerceIn(0f, 1f)
            } else {
                polNorm
            }
            // Tiny deterministic tie-break preserves lookahead ordering on exact score ties.
            (score - idx * 0.00001f) to rec.move
        }.sortedByDescending { it.first }

        val unsafeCache = HashMap<Move, Boolean>()
        fun isHardUnsafe(mv: Move): Boolean {
            unsafeCache[mv]?.let { return it }
            val res = runCatching {
                val after = board.applyMove(mv)
                val rawSee = if (after.isInCheck(after.sideToMove)) 0 else {
                    TacticalScanner.computeStaticExchangeGain(after, mv.to, after.sideToMove)
                }
                val cap = board.pieceAt(mv.to)
                val capVal = when {
                    cap != null -> pieceValuePawns(cap.type)
                    board.pieceAt(mv.from)?.type == PieceType.PAWN && mv.to == board.enPassantSquare -> 1
                    else -> 0
                }
                val netLoss = (rawSee - capVal).coerceAtLeast(0)
                if (netLoss >= 3) return@runCatching true

                val oppMoves = MoveGenerator.generateLegalMoves(after)
                for (om in oppMoves) {
                    val ao = after.applyMove(om)
                    if (ao.isInCheck(board.sideToMove) && MoveGenerator.generateLegalMoves(ao).isEmpty()) {
                        return@runCatching true
                    }
                }
                false
            }.getOrDefault(true)
            unsafeCache[mv] = res
            return res
        }

        val guardPool = if (blunderGuard) {
            val safe = scored.filter { (score, mv) ->
                mv !in analysis.blunderMoves && !isHardUnsafe(mv)
            }
            if (safe.isNotEmpty()) safe else scored
        } else {
            scored
        }

        val pickPool = guardPool.take(3)
        if (!humanVariation || pickPool.size == 1) return pickPool.first().second

        // Softmax-like closeness weights keep variation within plausible Maia moves.
        val bestScore = pickPool.first().first
        val weights = pickPool.mapIndexed { idx, (score, _) ->
            val prior = (pool.firstOrNull { it.move == pickPool[idx].second }?.probability ?: 0.1f)
                .coerceAtLeast(0.03f)
            (exp(((score - bestScore) * 10.0)).toFloat() * prior).coerceAtLeast(0.001f)
        }
        val total = weights.sum().coerceAtLeast(0.0001f)
        var ticket = random.nextFloat() * total
        for (i in weights.indices) {
            ticket -= weights[i]
            if (ticket <= 0f) return pickPool[i].second
        }
        return pickPool.last().second
    }

    private fun pieceValuePawns(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT, PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 100
    }
}
