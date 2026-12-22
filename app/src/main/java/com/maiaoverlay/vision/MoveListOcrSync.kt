package com.maiaoverlay.vision

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.PieceType
import com.maiaoverlay.chess.Square
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs

data class OcrSyncResult(
    val board: ChessBoard,
    val appliedMoves: List<Move>,
    val allBoardsFromStart: List<ChessBoard>,
    val allMovesUci: List<String>,
    val moveCountPlies: Int,
    val lastMoveSanHint: String,
    val matchedMoveNumbers: Int
)

private data class ParsedMoveRow(
    val moveNumber: Int,
    val whiteToken: String?,
    val blackToken: String?
)

private data class OcrToken(
    val text: String,
    val box: Rect
)

/**
 * MaiaOverlay v7.0 Ground-Truth Move-List OCR Synchronizer.
 *
 * Key fixes over v6.x:
 * 1. **Figurine-Proof Fuzzy SAN Matching:** Chess.com renders ♘/♗/♕/♖/♔ as tiny icons
 *    that ML Kit misreads as random prefixes (`2f3`, `dc4`, `§c5`, `Ac4`, `bc4`).
 *    v7.0 NEVER treats noisy figurine prefixes as strict rank/file disambiguation,
 *    and always falls back to destination-square legal matching so row 3/4/10 NEVER abort!
 * 2. **Overlay Panel Exclusion:** Masks out tokens overlapping the expanded floating
 *    control panel so panel text (`MaiaOverlay`, `C20`, `1800`) never pollutes OCR.
 * 3. **Merged Move-Number Support:** Parses `"1."`, `"1"`, AND merged `"1.e4"` tokens cleanly.
 * 4. **Anti-Rollback Guard:** Tracks last committed ply count and exposes clear status
 *    (`lastStatusText`) so the HUD always shows exact sync state.
 */
class MoveListOcrSync : AutoCloseable {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val gameBoardsByPly = ArrayList<ChessBoard>().apply {
        add(ChessBoard.startingPosition())
    }
    private val gameMovesUci = ArrayList<String>()

    @Volatile
    var needsScrollToMoveOne: Boolean = false
        private set

    @Volatile
    var hasDetectedMoveList: Boolean = false
        private set

    @Volatile
    var lastStatusText: String = "OCR: Scanning..."
        private set

    @Volatile
    var lastHealthyOcrMs: Long = 0L
        private set

    fun isHealthy(maxAgeMs: Long = 1800L): Boolean {
        val last = lastHealthyOcrMs
        return last > 0L && (SystemClock.elapsedRealtime() - last) <= maxAgeMs && !needsScrollToMoveOne
    }

    fun reset() {
        gameBoardsByPly.clear()
        gameBoardsByPly.add(ChessBoard.startingPosition())
        gameMovesUci.clear()
        needsScrollToMoveOne = false
        hasDetectedMoveList = false
        lastHealthyOcrMs = 0L
        lastStatusText = "OCR: Waiting for move 1."
    }

    fun getLastKnownPlies(): Int = gameMovesUci.size

    /**
     * Scans the move list panel beside the board (Landscape) or above the board (Portrait),
     * excluding [panelExcludeRect] if the floating control panel is open.
     */
    suspend fun syncFromFullScreen(
        fullScreen: Bitmap,
        boardRect: Rect,
        panelExcludeRect: Rect? = null
    ): OcrSyncResult? {
        val region = computeMoveListRegion(fullScreen.width, fullScreen.height, boardRect) ?: return null
        val crop = try {
            Bitmap.createBitmap(
                fullScreen,
                region.left,
                region.top,
                region.width(),
                region.height()
            )
        } catch (_: Exception) {
            return null
        }

        val tokens = try {
            recognizeTokens(crop)
        } finally {
            if (!crop.isRecycled) crop.recycle()
        }

        if (tokens.isEmpty()) return null

        // Shift boxes to full-screen coords & exclude anything inside the open floating panel
        val filtered = tokens.mapNotNull { tok ->
            val screenBox = Rect(
                tok.box.left + region.left,
                tok.box.top + region.top,
                tok.box.right + region.left,
                tok.box.bottom + region.top
            )
            if (panelExcludeRect != null && panelExcludeRect.contains(screenBox.centerX(), screenBox.centerY())) {
                null
            } else {
                OcrToken(tok.text, screenBox)
            }
        }

        if (filtered.isEmpty()) return null
        val rows = parseMoveRows(filtered)
        if (rows.isEmpty()) return null

        hasDetectedMoveList = true
        return reconstructBoardFromRows(rows)
    }

    private fun computeMoveListRegion(screenW: Int, screenH: Int, boardRect: Rect): Rect? {
        return if (screenW > screenH) {
            val left = (boardRect.right + 4).coerceIn(0, screenW - 1)
            val right = (screenW - 4).coerceIn(left + 1, screenW)
            val top = (screenH * 0.05f).toInt().coerceIn(0, screenH - 1)
            val bottom = (boardRect.bottom - 4).coerceIn(top + 1, screenH)
            if (right - left < 80 || bottom - top < 80) null else Rect(left, top, right, bottom)
        } else {
            val left = 4
            val right = (screenW - 4).coerceAtLeast(left + 1)
            val top = (boardRect.top - (screenH * 0.18f).toInt()).coerceAtLeast(0)
            val bottom = (boardRect.top - 2).coerceAtLeast(top + 1)
            if (bottom - top < 48) null else Rect(left, top, right, bottom)
        }
    }

    private suspend fun recognizeTokens(bitmap: Bitmap): List<OcrToken> =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val out = ArrayList<OcrToken>(96)
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            for (el in line.elements) {
                                val box = el.boundingBox ?: continue
                                val txt = el.text.trim()
                                if (txt.isNotEmpty()) {
                                    out.add(OcrToken(txt, box))
                                }
                            }
                        }
                    }
                    if (cont.isActive) cont.resume(out)
                }
                .addOnFailureListener { e ->
                    Log.d(TAG, "OCR failed: ${e.message}")
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    private fun parseMoveRows(tokens: List<OcrToken>): List<ParsedMoveRow> {
        // Group into horizontal rows by centerY proximity
        val sortedByY = tokens.sortedBy { it.box.centerY() }
        val lines = ArrayList<MutableList<OcrToken>>()

        for (tok in sortedByY) {
            val cy = tok.box.centerY()
            val h = tok.box.height().coerceAtLeast(14)
            val targetLine = lines.lastOrNull { line ->
                val ref = line.first()
                val avgH = maxOf(h, ref.box.height())
                abs(cy - ref.box.centerY()) <= avgH * 0.70f
            }
            if (targetLine != null) {
                targetLine.add(tok)
            } else {
                lines.add(mutableListOf(tok))
            }
        }

        val numOnlyRegex = Regex("""^([\dlI]{1,3})[.,):;]?$""")
        val mergedNumMoveRegex = Regex("""^([\dlI]{1,3})[.,):;]([A-Za-z0-9=+#x×-]+)$""")
        val dedup = LinkedHashMap<Int, ParsedMoveRow>()

        for (line in lines) {
            line.sortBy { it.box.left }
            if (line.isEmpty()) continue

            val firstText = line.first().text.trim()
            val moveNum: Int
            val moveTokensRaw: List<OcrToken>

            val onlyMatch = numOnlyRegex.matchEntire(firstText)
            val mergedMatch = mergedNumMoveRegex.matchEntire(firstText)

            when {
                onlyMatch != null -> {
                    moveNum = onlyMatch.groupValues[1].replace("l", "1").replace("I", "1").toIntOrNull() ?: continue
                    moveTokensRaw = line.drop(1)
                }
                mergedMatch != null -> {
                    moveNum = mergedMatch.groupValues[1].replace("l", "1").replace("I", "1").toIntOrNull() ?: continue
                    val wTok = OcrToken(mergedMatch.groupValues[2], line.first().box)
                    moveTokensRaw = listOf(wTok) + line.drop(1)
                }
                else -> continue
            }

            if (moveNum !in 1..200) continue
            val valid = moveTokensRaw.filter { isPotentialSanToken(it.text) }
            if (valid.isEmpty()) continue

            val whiteTok = valid.getOrNull(0)?.text
            val blackTok = valid.getOrNull(1)?.text
            val existing = dedup[moveNum]
            // Prefer the entry with more moves (e.g. both White & Black parsed)
            if (existing == null || (existing.blackToken == null && blackTok != null)) {
                dedup[moveNum] = ParsedMoveRow(moveNum, whiteTok, blackTok)
            }
        }

        return dedup.values.sortedBy { it.moveNumber }
    }

    private fun isPotentialSanToken(raw: String): Boolean {
        val t = normalizeRawMoveToken(raw)
        if (t == "O-O" || t == "O-O-O") return true
        return Regex("""[a-h][1-8]""").containsMatchIn(t)
    }

    private fun reconstructBoardFromRows(rows: List<ParsedMoveRow>): OcrSyncResult? {
        if (rows.isEmpty()) return null

        // Always prefer anchoring from move 1 if present; otherwise anchor from earliest known ply
        val anchorRow = rows.firstOrNull { it.moveNumber == 1 }
            ?: rows.firstOrNull { ((it.moveNumber - 1) * 2) < gameBoardsByPly.size }

        if (anchorRow == null) {
            needsScrollToMoveOne = true
            lastStatusText = "OCR: Scroll move list to 1. once"
            return null
        }

        needsScrollToMoveOne = false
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
        val appliedMoves = ArrayList<Move>()
        var lastSan = ""
        var matchedRows = 0

        for (row in rows) {
            if (row.moveNumber < anchorRow.moveNumber) continue
            val expectedWhitePly = (row.moveNumber - 1) * 2
            if (baseBoards.size - 1 != expectedWhitePly) break

            val wTok = row.whiteToken ?: break
            val wMove = matchTokenToLegalMove(wTok, board)
            if (wMove == null) {
                Log.d(TAG, "OCR stopped at ${row.moveNumber}. '$wTok' (fen=${board.toFen()})")
                break
            }
            board = board.applyMove(wMove)
            baseBoards.add(board)
            baseMoves.add(wMove.toUci())
            appliedMoves.add(wMove)
            lastSan = "${row.moveNumber}. $wTok"
            matchedRows++

            val bTok = row.blackToken
            if (bTok != null) {
                val bMove = matchTokenToLegalMove(bTok, board)
                if (bMove == null) {
                    Log.d(TAG, "OCR stopped at ${row.moveNumber}... '$bTok' (fen=${board.toFen()})")
                    break
                }
                board = board.applyMove(bMove)
                baseBoards.add(board)
                baseMoves.add(bMove.toUci())
                appliedMoves.add(bMove)
                lastSan = "${row.moveNumber}... $bTok"
            }
        }

        if (appliedMoves.isEmpty()) {
            lastStatusText = "OCR: Parsing..."
            return null
        }

        val newPlyCount = baseMoves.size
        val prevPlyCount = gameMovesUci.size
        val prevTopFen = gameBoardsByPly.lastOrNull()?.toFen()
        val newTopFen = board.toFen()

        // Guard against partial OCR flickers accidentally rolling the board backwards!
        if (newPlyCount < prevPlyCount) {
            val highestVisibleMove = rows.lastOrNull()?.moveNumber ?: 0
            val highestVisiblePly = highestVisibleMove * 2
            // Only allow rollback if OCR clearly sees past the end (e.g. genuine Undo/New Game)
            if (highestVisiblePly >= prevPlyCount) {
                return null
            }
        }

        lastHealthyOcrMs = SystemClock.elapsedRealtime()
        if (prevTopFen == newTopFen) {
            lastStatusText = "OCR ✓ $lastSan"
            return null
        }

        gameBoardsByPly.clear()
        gameBoardsByPly.addAll(baseBoards)
        gameMovesUci.clear()
        gameMovesUci.addAll(baseMoves)
        lastStatusText = "OCR ✓ $lastSan"

        return OcrSyncResult(
            board = board,
            appliedMoves = appliedMoves,
            allBoardsFromStart = baseBoards.toList(),
            allMovesUci = baseMoves.toList(),
            moveCountPlies = newPlyCount,
            lastMoveSanHint = lastSan,
            matchedMoveNumbers = matchedRows
        )
    }

    private fun normalizeRawMoveToken(raw: String): String {
        var t = raw.trim()
            .replace("+", "")
            .replace("#", "")
            .replace("!", "")
            .replace("?", "")
            .replace("×", "x")
            .replace("—", "-")
            .replace("–", "-")
            .replace("0", "O")
            .replace("o", "O")
        val c = t.replace(" ", "")
        if (c.equals("O-O-O", true) || c.equals("OOO", true) || c.equals("0-0-0", true)) return "O-O-O"
        if (c.equals("O-O", true) || c.equals("OO", true) || c.equals("0-0", true)) return "O-O"
        return t
    }

    /**
     * Figurine-proof legal move matcher:
     * 1. Castling (`O-O`, `O-O-O`)
     * 2. Strict match (piece hint + capture + clean disambiguation + destSq)
     * 3. Capture + destSq match (ignores corrupted figurine prefix chars)
     * 4. Pure destination-square match (handles any Chess.com figurine OCR artifact like `2f3`, `dc4`, `§c5`)
     */
    private fun matchTokenToLegalMove(rawToken: String, board: ChessBoard): Move? {
        val cleaned = normalizeRawMoveToken(rawToken)
        val legal = MoveGenerator.generateLegalMoves(board)
        if (legal.isEmpty()) return null

        // 1. Castling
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

        // 2. Promotion
        val promoChar = Regex("""=?([QRBN])$""").find(cleaned)?.groupValues?.get(1)?.firstOrNull()
        val promoType = promoChar?.let { PieceType.fromChar(it) }
        val withoutPromo = cleaned.replace(Regex("""=?[QRBN]$"""), "")

        // 3. Destination square (last [a-h][1-8] in token)
        val destMatches = Regex("""[a-h][1-8]""").findAll(withoutPromo).toList()
        if (destMatches.isEmpty()) return null
        val destSq = Square.fromAlgebraic(destMatches.last().value) ?: return null

        val prefix = withoutPromo.substring(0, destMatches.last().range.first)
        val isCapture = prefix.contains('x') || prefix.contains('X')
        val prefixNoX = prefix.replace("x", "").replace("X", "")

        // Only trust standard chess uppercase piece letters
        val pieceHint: PieceType? = when (prefixNoX.firstOrNull()) {
            'N' -> PieceType.KNIGHT
            'B' -> PieceType.BISHOP
            'R' -> PieceType.ROOK
            'Q' -> PieceType.QUEEN
            'K' -> PieceType.KING
            else -> null
        }

        val allToDest = legal.filter { move ->
            move.to == destSq &&
                (if (promoType != null) move.promotion == promoType
                else move.promotion == null || move.promotion == PieceType.QUEEN)
        }
        if (allToDest.isEmpty()) return null
        if (allToDest.size == 1) return allToDest.first()

        // Tier A: Exact pawn capture (e.g. "exd4", "dxe5")
        if (pieceHint == null && isCapture && prefixNoX.length == 1 && prefixNoX[0] in 'a'..'h') {
            val fileIdx = prefixNoX[0] - 'a'
            val pawnCap = allToDest.filter { move ->
                val p = board.pieceAt(move.from)
                p?.type == PieceType.PAWN && move.from.file == fileIdx &&
                    (board.pieceAt(move.to) != null || move.to == board.enPassantSquare)
            }
            if (pawnCap.size == 1) return pawnCap.first()
        }

        // Tier B: Uppercase piece hint + optional file/rank disambiguation (e.g. "Bc4", "Nbd2")
        if (pieceHint != null) {
            val byPiece = allToDest.filter { board.pieceAt(it.from)?.type == pieceHint }
            if (byPiece.size == 1) return byPiece.first()
            val disambig = prefixNoX.drop(1)
            val dFile = disambig.firstOrNull { it in 'a'..'h' }?.let { it - 'a' }
            val dRank = disambig.firstOrNull { it in '1'..'8' }?.let { it - '1' }
            val narrowed = byPiece.filter {
                (dFile == null || it.from.file == dFile) &&
                    (dRank == null || it.from.rank == dRank)
            }
            if (narrowed.size == 1) return narrowed.first()
        }

        // Tier C: Capture filter (ignores corrupted figurine prefix chars like "§xg5" or "£xg5")
        if (isCapture) {
            val caps = allToDest.filter {
                board.pieceAt(it.to) != null ||
                    (board.pieceAt(it.from)?.type == PieceType.PAWN && it.to == board.enPassantSquare)
            }
            if (caps.size == 1) return caps.first()
            // Prefer piece capture over pawn if no lowercase pawn file was specified
            val pieceCaps = caps.filter { board.pieceAt(it.from)?.type != PieceType.PAWN }
            if (pieceCaps.size == 1) return pieceCaps.first()
        }

        // Tier D: Empty prefix usually means pawn push (e.g. "e4", "d4", "c5")
        if (prefixNoX.isEmpty() && !isCapture) {
            val pawnPush = allToDest.filter { board.pieceAt(it.from)?.type == PieceType.PAWN }
            if (pawnPush.size == 1) return pawnPush.first()
            val pieceMove = allToDest.filter { board.pieceAt(it.from)?.type != PieceType.PAWN }
            if (pieceMove.size == 1) return pieceMove.first()
        }

        // Tier E: Non-empty garbage figurine prefix (e.g. "2f3", "dc4", "Ac4") -> prefer non-pawn piece move!
        if (prefixNoX.isNotEmpty()) {
            val pieceMoves = allToDest.filter { board.pieceAt(it.from)?.type != PieceType.PAWN }
            if (pieceMoves.size == 1) return pieceMoves.first()
        }

        return allToDest.first()
    }

    override fun close() {
        try {
            recognizer.close()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "MoveListOcrSync"
    }
}
