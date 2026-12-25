package com.maiavision.chess

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

enum class KingSafetyLevel(val label: String, val emoji: String, val colorHex: String) {
    SAFE("Safe", "🟢", "#10B981"),
    EXPOSED("Exposed", "🟡", "#F59E0B"),
    DANGER("Risk", "🔴", "#EF4444")
}

data class PassedPawnInfo(
    val square: Square,
    val isWhite: Boolean
)

data class WdlProbs(
    val whitePct: Int = 34,
    val drawPct: Int = 32,
    val blackPct: Int = 34
)

data class MaterialSnapshot(
    val whiteAdvPawns: Int = 0,
    val whiteCaptured: List<PieceType> = emptyList(),
    val blackCaptured: List<PieceType> = emptyList()
)

data class BoardInsights(
    val material: MaterialSnapshot = MaterialSnapshot(),
    val whiteKingSafety: KingSafetyLevel = KingSafetyLevel.SAFE,
    val blackKingSafety: KingSafetyLevel = KingSafetyLevel.SAFE,
    val passedPawns: List<PassedPawnInfo> = emptyList()
)

/**
 * Pure-Kotlin, sub-millisecond live board insights analyzer for Maia Vision v18.5:
 * - Material balance & captured piece lists
 * - King safety assessment (pawn shield + king-ring attacker pressure + check status)
 * - Passed pawn detection
 * - Win / Draw / Loss (WDL %) logistic model
 */
object BoardInsightsAnalyzer {

    private val STARTING_COUNTS = mapOf(
        PieceType.QUEEN to 1,
        PieceType.ROOK to 2,
        PieceType.BISHOP to 2,
        PieceType.KNIGHT to 2,
        PieceType.PAWN to 8
    )

    private val DISPLAY_ORDER = listOf(
        PieceType.QUEEN,
        PieceType.ROOK,
        PieceType.BISHOP,
        PieceType.KNIGHT,
        PieceType.PAWN
    )

    fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT -> 3
        PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 0
    }

    fun pieceGlyph(type: PieceType, isWhite: Boolean): String = when (type) {
        PieceType.QUEEN -> if (isWhite) "♕" else "♛"
        PieceType.ROOK -> if (isWhite) "♖" else "♜"
        PieceType.BISHOP -> if (isWhite) "♗" else "♝"
        PieceType.KNIGHT -> if (isWhite) "♘" else "♞"
        PieceType.PAWN -> if (isWhite) "♙" else "♟"
        PieceType.KING -> if (isWhite) "♔" else "♚"
    }

    fun analyze(board: ChessBoard): BoardInsights {
        return BoardInsights(
            material = computeMaterial(board),
            whiteKingSafety = computeKingSafety(board, Color.WHITE),
            blackKingSafety = computeKingSafety(board, Color.BLACK),
            passedPawns = findPassedPawns(board)
        )
    }

    fun computeMaterial(board: ChessBoard): MaterialSnapshot {
        val whiteCounts = mutableMapOf<PieceType, Int>()
        val blackCounts = mutableMapOf<PieceType, Int>()
        var whiteScore = 0
        var blackScore = 0

        for (i in 0 until 64) {
            val p = board.pieceAtIndex(i) ?: continue
            if (p.type == PieceType.KING) continue
            if (p.color == Color.WHITE) {
                whiteCounts[p.type] = (whiteCounts[p.type] ?: 0) + 1
                whiteScore += pieceValue(p.type)
            } else {
                blackCounts[p.type] = (blackCounts[p.type] ?: 0) + 1
                blackScore += pieceValue(p.type)
            }
        }

        // Pieces captured BY White = missing Black starting pieces
        val whiteCaptured = ArrayList<PieceType>()
        val blackCaptured = ArrayList<PieceType>()
        for (type in DISPLAY_ORDER) {
            val start = STARTING_COUNTS[type] ?: 0
            val missingBlack = (start - (blackCounts[type] ?: 0)).coerceAtLeast(0)
            repeat(missingBlack) { whiteCaptured.add(type) }
            val missingWhite = (start - (whiteCounts[type] ?: 0)).coerceAtLeast(0)
            repeat(missingWhite) { blackCaptured.add(type) }
        }

        return MaterialSnapshot(
            whiteAdvPawns = whiteScore - blackScore,
            whiteCaptured = whiteCaptured,
            blackCaptured = blackCaptured
        )
    }

    fun computeKingSafety(board: ChessBoard, color: Color): KingSafetyLevel {
        val kingSq = board.findKing(color) ?: return KingSafetyLevel.SAFE
        val enemy = color.opposite()

        // Count enemy non-pawn material; in pure endgames king exposure is less dangerous
        var enemyHeavyMaterial = 0
        for (i in 0 until 64) {
            val p = board.pieceAtIndex(i) ?: continue
            if (p.color == enemy && p.type != PieceType.PAWN && p.type != PieceType.KING) {
                enemyHeavyMaterial += pieceValue(p.type)
            }
        }
        if (enemyHeavyMaterial <= 5) {
            return if (board.isInCheck(color)) KingSafetyLevel.EXPOSED else KingSafetyLevel.SAFE
        }

        var dangerScore = 0
        if (board.isInCheck(color)) dangerScore += 3

        val kf = kingSq.file
        val kr = kingSq.rank

        // Check attacked squares in the 8-square king ring
        var attackedRingSquares = 0
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val nf = kf + df
                val nr = kr + dr
                if (nf in 0..7 && nr in 0..7) {
                    if (board.isSquareAttacked(Square.of(nf, nr), enemy)) {
                        attackedRingSquares++
                    }
                }
            }
        }
        if (attackedRingSquares >= 4) dangerScore += 3
        else if (attackedRingSquares >= 2) dangerScore += 2
        else if (attackedRingSquares == 1) dangerScore += 1

        // Check pawn shield in front of king
        val shieldRank = if (color == Color.WHITE) kr + 1 else kr - 1
        var shieldPawns = 0
        if (shieldRank in 0..7) {
            for (df in -1..1) {
                val shieldFile = kf + df
                if (shieldFile in 0..7) {
                    val p = board.pieceAt(shieldFile, shieldRank)
                    if (p != null && p.color == color && p.type == PieceType.PAWN) {
                        shieldPawns++
                    }
                }
            }
        }
        // Uncastled or advanced king in middlegame
        val isHomeBackRank = (color == Color.WHITE && kr <= 1) || (color == Color.BLACK && kr >= 6)
        if (!isHomeBackRank && enemyHeavyMaterial >= 12) dangerScore += 2
        if (shieldPawns == 0 && enemyHeavyMaterial >= 10) dangerScore += 2
        else if (shieldPawns == 1 && enemyHeavyMaterial >= 14) dangerScore += 1

        return when {
            dangerScore >= 5 -> KingSafetyLevel.DANGER
            dangerScore >= 3 -> KingSafetyLevel.EXPOSED
            else -> KingSafetyLevel.SAFE
        }
    }

    fun findPassedPawns(board: ChessBoard): List<PassedPawnInfo> {
        val result = ArrayList<PassedPawnInfo>()
        for (i in 0 until 64) {
            val p = board.pieceAtIndex(i) ?: continue
            if (p.type != PieceType.PAWN) continue
            val f = i and 7
            val r = i ushr 3
            val isWhite = p.color == Color.WHITE
            // Only highlight meaningful passed pawns (past the 3rd rank for White, 6th for Black)
            if (isWhite && r < 3) continue
            if (!isWhite && r > 4) continue

            var blockedByEnemyPawn = false
            val rankRange = if (isWhite) (r + 1)..6 else 1..(r - 1)
            for (checkRank in rankRange) {
                for (df in -1..1) {
                    val cf = f + df
                    if (cf !in 0..7) continue
                    val other = board.pieceAt(cf, checkRank)
                    if (other != null && other.type == PieceType.PAWN && other.color != p.color) {
                        blockedByEnemyPawn = true
                        break
                    }
                }
                if (blockedByEnemyPawn) break
            }
            if (!blockedByEnemyPawn) {
                result.add(PassedPawnInfo(Square(i), isWhite))
            }
        }
        return result
    }

    /**
     * Converts White-perspective centipawns / mate into realistic Win / Draw / Loss percentages.
     */
    fun computeWdl(evalWhiteCp: Int?, evalWhiteMate: Int?): WdlProbs {
        if (evalWhiteMate != null) {
            return if (evalWhiteMate > 0) WdlProbs(99, 1, 0) else WdlProbs(0, 1, 99)
        }
        if (evalWhiteCp == null) return WdlProbs(34, 32, 34)

        val clamped = evalWhiteCp.coerceIn(-1200, 1200).toDouble()
        val expectedWhite = 1.0 / (1.0 + exp(-0.00368208 * clamped))
        // Draw probability peaks around ~36% at 0.00 and decays smoothly as advantage grows
        val drawFactor = exp(-(abs(clamped) / 260.0) * (abs(clamped) / 260.0))
        val drawProb = (0.36 * drawFactor).coerceIn(0.02, 0.38)
        val decisivePool = 1.0 - drawProb
        val whiteWin = (expectedWhite * decisivePool).coerceIn(0.0, 1.0)
        val blackWin = ((1.0 - expectedWhite) * decisivePool).coerceIn(0.0, 1.0)

        val wPct = (whiteWin * 100.0).roundToInt().coerceIn(0, 99)
        val bPct = (blackWin * 100.0).roundToInt().coerceIn(0, 99)
        val dPct = (100 - wPct - bPct).coerceIn(0, 100)
        return WdlProbs(whitePct = wPct, drawPct = dPct, blackPct = bPct)
    }

    /**
     * Converts a legal Move into crisp Standard Algebraic Notation (e.g. Qxf4, Be6, O-O, exd5, e8=Q+).
     */
    fun moveToSan(board: ChessBoard, move: Move): String {
        val piece = board.pieceAt(move.from) ?: return move.toUci()
        val target = board.pieceAt(move.to)
        val isCapture = target != null || (piece.type == PieceType.PAWN && move.from.file != move.to.file)
        val sb = StringBuilder(8)

        if (piece.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
            sb.append(if (move.to.file > move.from.file) "O-O" else "O-O-O")
        } else {
            val pieceLetter = when (piece.type) {
                PieceType.KNIGHT -> "N"
                PieceType.BISHOP -> "B"
                PieceType.ROOK -> "R"
                PieceType.QUEEN -> "Q"
                PieceType.KING -> "K"
                PieceType.PAWN -> ""
            }
            sb.append(pieceLetter)

            if (piece.type == PieceType.PAWN) {
                if (isCapture) sb.append(('a' + move.from.file))
            } else {
                // Disambiguate if another same-type friendly piece can also legally reach move.to
                val peers = MoveGenerator.generateLegalMoves(board).filter { m ->
                    m.to == move.to && m.from != move.from && board.pieceAt(m.from)?.type == piece.type
                }
                if (peers.isNotEmpty()) {
                    val sameFile = peers.any { it.from.file == move.from.file }
                    val sameRank = peers.any { it.from.rank == move.from.rank }
                    if (!sameFile) {
                        sb.append(('a' + move.from.file))
                    } else if (!sameRank) {
                        sb.append(('1' + move.from.rank))
                    } else {
                        sb.append(('a' + move.from.file))
                        sb.append(('1' + move.from.rank))
                    }
                }
            }

            if (isCapture) sb.append('x')
            sb.append(('a' + move.to.file))
            sb.append(('1' + move.to.rank))

            move.promotion?.let { promo ->
                val pChar = when (promo) {
                    PieceType.QUEEN -> 'Q'
                    PieceType.ROOK -> 'R'
                    PieceType.BISHOP -> 'B'
                    PieceType.KNIGHT -> 'N'
                    else -> 'Q'
                }
                sb.append('=').append(pChar)
            }
        }

        try {
            val after = board.applyMove(move)
            if (after.isInCheck(after.sideToMove)) {
                val hasReplies = MoveGenerator.generateLegalMoves(after).isNotEmpty()
                sb.append(if (hasReplies) '+' else '#')
            }
        } catch (_: Exception) {
        }
        return sb.toString()
    }
}
