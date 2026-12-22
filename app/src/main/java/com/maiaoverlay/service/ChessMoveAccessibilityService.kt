package com.maiaoverlay.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.PieceType
import com.maiaoverlay.chess.Square
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class AccessibilityMoveSnapshot(
    val board: ChessBoard,
    val allBoardsFromStart: List<ChessBoard>,
    val allMovesUci: List<String>,
    val lastMoveSan: String,
    val plyCount: Int,
    val timestampMs: Long
)

private data class A11yNodeToken(
    val rawText: String,
    val contentDesc: String?,
    val box: Rect
)

private data class A11yMoveRow(
    val moveNumber: Int,
    val whiteToken: String?,
    val blackToken: String?
)

/**
 * MaiaOverlay v11.0 — Direct Accessibility Move-List Reader.
 *
 * Uses standard Android AccessibilityService APIs (scoped strictly to Chess.com & Lichess)
 * to read the live move-list TextView / contentDescription nodes directly as exact text
 * (< 10ms, zero OCR errors, zero figurine-icon confusion).
 */
class ChessMoveAccessibilityService : AccessibilityService() {

    private var lastScanMs: Long = 0L
    private val gameBoardsByPly = ArrayList<ChessBoard>().apply {
        add(ChessBoard.startingPosition())
    }
    private val gameMovesUci = ArrayList<String>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
        Log.i(TAG, "ChessMoveAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg !in SUPPORTED_PACKAGES) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastScanMs < MIN_SCAN_INTERVAL_MS) return
        lastScanMs = now

        val root = rootInActiveWindow ?: return
        try {
            val tokens = ArrayList<A11yNodeToken>(128)
            collectTokens(root, tokens, depth = 0)
            if (tokens.isEmpty()) return

            val rows = parseRowsFromNodes(tokens)
            if (rows.isEmpty()) return

            val snapshot = reconstructSnapshot(rows, now)
            if (snapshot != null) {
                _latestSnapshot.value = snapshot
            }
        } catch (e: Exception) {
            Log.d(TAG, "A11y scan skipped: ${e.message}")
        } finally {
            try {
                @Suppress("DEPRECATION")
                root.recycle()
            } catch (_: Exception) {
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        _isConnected.value = false
        super.onDestroy()
    }

    private fun collectTokens(node: AccessibilityNodeInfo, out: MutableList<A11yNodeToken>, depth: Int) {
        if (depth > 24 || out.size >= 300) return

        val txt = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }

        if (txt.isNotEmpty() || desc != null) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.width() > 4 && rect.height() > 4) {
                out.add(A11yNodeToken(txt, desc, rect))
            }
        }

        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            try {
                collectTokens(child, out, depth + 1)
            } finally {
                try {
                    @Suppress("DEPRECATION")
                    child.recycle()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun parseRowsFromNodes(nodes: List<A11yNodeToken>): List<A11yMoveRow> {
        // Flatten nodes that contain whole lines (e.g. "1. e4 e5") OR individual cells ("1.", "e4", "Nf6")
        val expanded = ArrayList<Pair<String, Rect>>(nodes.size)
        for (n in nodes) {
            val bestStr = chooseBestSanString(n.rawText, n.contentDesc)
            if (bestStr.isEmpty()) continue
            val parts = bestStr.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (parts.size == 1) {
                expanded.add(parts[0] to n.box)
            } else {
                // Spread tokens horizontally inside node box preserving order
                val step = (n.box.width() / parts.size.coerceAtLeast(1)).coerceAtLeast(1)
                parts.forEachIndexed { idx, p ->
                    val sub = Rect(
                        n.box.left + idx * step,
                        n.box.top,
                        n.box.left + (idx + 1) * step,
                        n.box.bottom
                    )
                    expanded.add(p to sub)
                }
            }
        }

        val sortedByY = expanded.sortedBy { it.second.centerY() }
        val lines = ArrayList<MutableList<Pair<String, Rect>>>()
        for (item in sortedByY) {
            val cy = item.second.centerY()
            val h = item.second.height().coerceAtLeast(14)
            val target = lines.lastOrNull { line ->
                val ref = line.first().second
                val avgH = maxOf(h, ref.height())
                abs(cy - ref.centerY()) <= avgH * 0.72f
            }
            if (target != null) target.add(item) else lines.add(mutableListOf(item))
        }

        val numOnlyRegex = Regex("""^(\d{1,3})\.?$""")
        val mergedRegex = Regex("""^(\d{1,3})\.([^\s]+)$""")
        val dedup = LinkedHashMap<Int, A11yMoveRow>()

        for (line in lines) {
            line.sortBy { it.second.left }
            if (line.isEmpty()) continue

            // A horizontal single-line move strip (Portrait mode: "1. e4 e5 2. Nf3 Nc6")
            var idx = 0
            while (idx < line.size) {
                val t = line[idx].first.trim()
                val onlyM = numOnlyRegex.matchEntire(t)
                val mergedM = mergedRegex.matchEntire(t)

                var moveNum = -1
                var wTok: String? = null
                var bTok: String? = null

                if (onlyM != null) {
                    moveNum = onlyM.groupValues[1].toIntOrNull() ?: -1
                    idx++
                    if (idx < line.size && isPotentialSan(line[idx].first)) {
                        wTok = line[idx].first
                        idx++
                    }
                    if (idx < line.size && !numOnlyRegex.matches(line[idx].first) &&
                        !mergedRegex.matches(line[idx].first) && isPotentialSan(line[idx].first)
                    ) {
                        bTok = line[idx].first
                        idx++
                    }
                } else if (mergedM != null) {
                    moveNum = mergedM.groupValues[1].toIntOrNull() ?: -1
                    val firstMove = mergedM.groupValues[2]
                    if (isPotentialSan(firstMove)) wTok = firstMove
                    idx++
                    if (idx < line.size && !numOnlyRegex.matches(line[idx].first) &&
                        !mergedRegex.matches(line[idx].first) && isPotentialSan(line[idx].first)
                    ) {
                        bTok = line[idx].first
                        idx++
                    }
                } else {
                    idx++
                    continue
                }

                if (moveNum in 1..250 && wTok != null) {
                    val existing = dedup[moveNum]
                    if (existing == null || (existing.blackToken == null && bTok != null)) {
                        dedup[moveNum] = A11yMoveRow(moveNum, wTok, bTok)
                    }
                }
            }
        }

        return dedup.values.sortedBy { it.moveNumber }
    }

    /**
     * Converts Chess.com / Lichess Unicode figurines (♘/♗/♖/♕/♔) and TalkBack contentDescriptions
     * (e.g. "Bishop f5", "Knight captures e4", "Castles kingside") into clean standard SAN.
     */
    private fun chooseBestSanString(rawText: String, contentDesc: String?): String {
        val textNorm = normalizeFigurineText(rawText)
        val descNorm = contentDesc?.let { normalizeSpokenMove(it) }.orEmpty()

        // Prefer spoken contentDescription when rawText dropped the piece icon (e.g. rawText="f5", desc="Bf5")
        if (descNorm.isNotEmpty() && isPotentialSan(descNorm)) {
            if (textNorm.isEmpty() || !isPotentialSan(textNorm)) return descNorm
            val textHasPiece = textNorm.firstOrNull() in setOf('N', 'B', 'R', 'Q', 'K')
            val descHasPiece = descNorm.firstOrNull() in setOf('N', 'B', 'R', 'Q', 'K')
            if (!textHasPiece && descHasPiece) return descNorm
        }
        return textNorm
    }

    private fun normalizeFigurineText(s: String): String {
        return s.trim()
            .replace("♘", "N").replace("♞", "N")
            .replace("♗", "B").replace("♝", "B")
            .replace("♖", "R").replace("♜", "R")
            .replace("♕", "Q").replace("♛", "Q")
            .replace("♔", "K").replace("♚", "K")
            .replace("×", "x")
            .replace("0-0-0", "O-O-O")
            .replace("0-0", "O-O")
    }

    private fun normalizeSpokenMove(desc: String): String {
        val lower = desc.trim().lowercase()
        if (lower.contains("castle") && (lower.contains("queen") || lower.contains("long"))) return "O-O-O"
        if (lower.contains("castle") && (lower.contains("king") || lower.contains("short"))) return "O-O"

        val piecePrefix = when {
            lower.contains("knight") -> "N"
            lower.contains("bishop") -> "B"
            lower.contains("rook") -> "R"
            lower.contains("queen") -> "Q"
            lower.contains("king") -> "K"
            else -> ""
        }
        val capture = if (lower.contains("capture") || lower.contains("takes") || lower.contains(" x ")) "x" else ""
        val sqMatch = Regex("""\b([a-h][1-8])\b""").findAll(lower).lastOrNull()?.groupValues?.get(1)
            ?: return normalizeFigurineText(desc)
        return "$piecePrefix$capture$sqMatch"
    }

    private fun isPotentialSan(token: String): Boolean {
        val c = normalizeFigurineText(token).replace(Regex("[+#!?]"), "")
        if (c == "O-O" || c == "O-O-O") return true
        return Regex("""[a-h][1-8]""").containsMatchIn(c)
    }

    private fun reconstructSnapshot(rows: List<A11yMoveRow>, nowMs: Long): AccessibilityMoveSnapshot? {
        val anchorRow = rows.firstOrNull { it.moveNumber == 1 }
            ?: rows.firstOrNull { ((it.moveNumber - 1) * 2) < gameBoardsByPly.size }
            ?: return null

        val anchorPly = (anchorRow.moveNumber - 1) * 2
        val baseBoards = ArrayList<ChessBoard>()
        val baseMoves = ArrayList<String>()

        if (anchorRow.moveNumber == 1) {
            baseBoards.add(ChessBoard.startingPosition())
        } else {
            baseBoards.addAll(gameBoardsByPly.subList(0, anchorPly + 1))
            baseMoves.addAll(gameMovesUci.subList(0, anchorPly.coerceAtMost(gameMovesUci.size)))
        }

        var board = baseBoards.last()
        var lastSan = ""

        for (row in rows) {
            if (row.moveNumber < anchorRow.moveNumber) continue
            val expectedWhitePly = (row.moveNumber - 1) * 2
            if (baseBoards.size - 1 != expectedWhitePly) break

            val wTok = row.whiteToken ?: break
            val wMove = matchSanToLegal(wTok, board) ?: break
            board = board.applyMove(wMove)
            baseBoards.add(board)
            baseMoves.add(wMove.toUci())
            lastSan = "${row.moveNumber}. $wTok"

            val bTok = row.blackToken
            if (bTok != null) {
                val bMove = matchSanToLegal(bTok, board) ?: break
                board = board.applyMove(bMove)
                baseBoards.add(board)
                baseMoves.add(bMove.toUci())
                lastSan = "${row.moveNumber}... $bTok"
            }
        }

        if (baseMoves.isEmpty()) return null

        gameBoardsByPly.clear()
        gameBoardsByPly.addAll(baseBoards)
        gameMovesUci.clear()
        gameMovesUci.addAll(baseMoves)

        return AccessibilityMoveSnapshot(
            board = board,
            allBoardsFromStart = baseBoards.toList(),
            allMovesUci = baseMoves.toList(),
            lastMoveSan = lastSan,
            plyCount = baseMoves.size,
            timestampMs = nowMs
        )
    }

    private fun matchSanToLegal(rawToken: String, board: ChessBoard): Move? {
        val cleaned = normalizeFigurineText(rawToken).replace(Regex("[+#!?]"), "")
        val legal = MoveGenerator.generateLegalMoves(board)
        if (legal.isEmpty()) return null

        if (cleaned == "O-O") {
            return legal.firstOrNull {
                board.pieceAt(it.from)?.type == PieceType.KING && it.to.file - it.from.file == 2
            }
        }
        if (cleaned == "O-O-O") {
            return legal.firstOrNull {
                board.pieceAt(it.from)?.type == PieceType.KING && it.from.file - it.to.file == 2
            }
        }

        val promoChar = Regex("""=?([QRBN])$""").find(cleaned)?.groupValues?.get(1)?.firstOrNull()
        val promoType = promoChar?.let { PieceType.fromChar(it) }
        val withoutPromo = cleaned.replace(Regex("""=?[QRBN]$"""), "")

        val destMatch = Regex("""[a-h][1-8]""").findAll(withoutPromo).lastOrNull() ?: return null
        val destSq = Square.fromAlgebraic(destMatch.value) ?: return null
        val prefix = withoutPromo.substring(0, destMatch.range.first)
        val isCapture = prefix.contains('x') || prefix.contains('X')
        val prefixNoX = prefix.replace("x", "").replace("X", "")

        val pieceHint: PieceType? = when (prefixNoX.firstOrNull()) {
            'N' -> PieceType.KNIGHT
            'B' -> PieceType.BISHOP
            'R' -> PieceType.ROOK
            'Q' -> PieceType.QUEEN
            'K' -> PieceType.KING
            else -> null
        }

        val candidates = legal.filter { mv ->
            mv.to == destSq && (if (promoType != null) mv.promotion == promoType else mv.promotion == null || mv.promotion == PieceType.QUEEN)
        }
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates.first()

        if (pieceHint != null) {
            val byPiece = candidates.filter { board.pieceAt(it.from)?.type == pieceHint }
            if (byPiece.size == 1) return byPiece.first()
            val dis = prefixNoX.drop(1)
            val dFile = dis.firstOrNull { it in 'a'..'h' }?.let { it - 'a' }
            val dRank = dis.firstOrNull { it in '1'..'8' }?.let { it - '1' }
            val narrowed = byPiece.filter {
                (dFile == null || it.from.file == dFile) && (dRank == null || it.from.rank == dRank)
            }
            if (narrowed.isNotEmpty()) return narrowed.first()
        }

        if (isCapture && prefixNoX.length == 1 && prefixNoX[0] in 'a'..'h') {
            val fileIdx = prefixNoX[0] - 'a'
            val pawnCap = candidates.filter {
                board.pieceAt(it.from)?.type == PieceType.PAWN && it.from.file == fileIdx
            }
            if (pawnCap.isNotEmpty()) return pawnCap.first()
        }

        if (prefixNoX.isEmpty() && !isCapture) {
            val pawnPush = candidates.filter { board.pieceAt(it.from)?.type == PieceType.PAWN }
            if (pawnPush.size == 1) return pawnPush.first()
        }

        return candidates.first()
    }

    companion object {
        private const val TAG = "ChessMoveA11y"
        private const val MIN_SCAN_INTERVAL_MS = 100L
        private val SUPPORTED_PACKAGES = setOf(
            "com.chess",
            "org.lichess.mobileapp",
            "org.lichess.mobileV2"
        )

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _latestSnapshot = MutableStateFlow<AccessibilityMoveSnapshot?>(null)
        val latestSnapshot: StateFlow<AccessibilityMoveSnapshot?> = _latestSnapshot.asStateFlow()

        fun clearSnapshot() {
            _latestSnapshot.value = null
        }
    }
}
