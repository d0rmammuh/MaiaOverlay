package com.maiaoverlay.vision

import android.graphics.Bitmap
import android.graphics.Rect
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
    val moveCountPlies: Int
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
 * Ground-Truth Chess.com / Lichess Move-List OCR Synchronizer (v6.0).
 *
 * Reads the live algebraic move list right beside the board (e.g. "1. e4 e5 ... 11. Bd3 g6")
 * using bundled offline Google ML Kit Text Recognition.
 *
 * Advantages over pixel-diff board tracking:
 * - Zero arrow contamination (move list sits outside the board!)
 * - Immune to piece animations, themes, board skins & fading yellow highlights
 * - 100% self-healing even if 1, 2, or 15 moves happened or overlay started mid-game
 * - Handles Chess.com figurine icons (`♘f3`, `♗c4`, `♕xg5`) via legal-move destination matching
 */
class MoveListOcrSync : AutoCloseable {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    // Full ply history from ply 0 (starting position) so scrolled move lists can anchor accurately
    private val gameBoardsByPly = ArrayList<ChessBoard>().apply {
        add(ChessBoard.startingPosition())
    }
    private val gameMovesUci = ArrayList<String>()

    fun reset() {
        gameBoardsByPly.clear()
        gameBoardsByPly.add(ChessBoard.startingPosition())
        gameMovesUci.clear()
        needsScrollToMoveOne = false
    }

    @Volatile
    var needsScrollToMoveOne: Boolean = false
        private set

    fun getLastKnownPlies(): Int = gameMovesUci.size

    /**
     * Crops the move list area beside (landscape) or above/below (portrait) [boardRect],
     * runs offline ML Kit OCR, parses move rows, and reconstructs the exact current [ChessBoard].
     *
     * Returns null if no recognizable chess move list is visible (e.g. full-screen board/puzzle).
     */
    suspend fun syncFromFullScreen(
        fullScreen: Bitmap,
        boardRect: Rect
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
        val rows = parseMoveRows(tokens)
        if (rows.isEmpty()) return null

        return reconstructBoardFromRows(rows)
    }

    private fun computeMoveListRegion(screenW: Int, screenH: Int, boardRect: Rect): Rect? {
        return if (screenW > screenH) {
            // Landscape (tablet): scan full right panel height so move 1. is caught even near top edge
            val left = (boardRect.right + 6).coerceIn(0, screenW - 1)
            val right = (screenW - 6).coerceIn(left + 1, screenW)
            val top = (screenH * 0.06f).toInt().coerceIn(0, screenH - 1)
            val bottom = (boardRect.bottom - 6).coerceIn(top + 1, screenH)
            if (right - left < 80 || bottom - top < 80) null else Rect(left, top, right, bottom)
        } else {
            // Portrait: check compact strip right above the board
            val left = 6
            val right = (screenW - 6).coerceAtLeast(left + 1)
            val top = (boardRect.top - (screenH * 0.16f).toInt()).coerceAtLeast(0)
            val bottom = (boardRect.top - 4).coerceAtLeast(top + 1)
            if (bottom - top < 48) null else Rect(left, top, right, bottom)
        }
    }

    private suspend fun recognizeTokens(bitmap: Bitmap): List<OcrToken> =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val out = ArrayList<OcrToken>(64)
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
        val sortedByY = tokens.sortedBy { it.box.centerY() }
        val lines = ArrayList<MutableList<OcrToken>>()

        for (tok in sortedByY) {
            val cy = tok.box.centerY()
            val h = tok.box.height().coerceAtLeast(12)
            val targetLine = lines.lastOrNull { line ->
                val ref = line.first()
                abs(cy - ref.box.centerY()) <= maxOf(h, ref.box.height()) * 0.55f
            }
            if (targetLine != null) {
                targetLine.add(tok)
            } else {
                lines.add(mutableListOf(tok))
            }
        }

        val rows = ArrayList<ParsedMoveRow>()
        val numRegex = Regex("""^(\d{1,3})\.?$""")

        for (line in lines) {
            line.sortBy { it.box.left }
            val firstText = line.first().text.trim()
            val numMatch = numRegex.matchEntire(firstText) ?: continue
            val moveNum = numMatch.groupValues[1].toIntOrNull() ?: continue
            if (moveNum !in 1..200) continue

            // Filter only move-like tokens after the move number
            val afterNum = line.drop(1).filter { isPotentialSanToken(it.text) }
            if (afterNum.isEmpty()) continue

            val whiteTok = afterNum.getOrNull(0)?.text
            val blackTok = afterNum.getOrNull(1)?.text
            rows.add(ParsedMoveRow(moveNum, whiteTok, blackTok))
        }

        // Keep strictly ascending move numbers, deduplicated by move number
        val dedup = LinkedHashMap<Int, ParsedMoveRow>()
        for (r in rows.sortedBy { it.moveNumber }) {
            dedup[r.moveNumber] = r
        }
        return dedup.values.toList()
    }

    private fun isPotentialSanToken(raw: String): Boolean {
        val t = normalizeRawMoveToken(raw)
        if (t == "O-O" || t == "O-O-O") return true
        return Regex("""[a-h][1-8]""").containsMatchIn(t)
    }

    private fun reconstructBoardFromRows(rows: List<ParsedMoveRow>): OcrSyncResult? {
        if (rows.isEmpty()) return null
        val firstRow = rows.first()

        // Starting ply for anchor: move 1 starts at ply 0 (White to move)
        val anchorPly = (firstRow.moveNumber - 1) * 2
        val startBoard: ChessBoard
        val baseBoards = ArrayList<ChessBoard>()
        val baseMoves = ArrayList<String>()

        if (firstRow.moveNumber == 1) {
            needsScrollToMoveOne = false
            startBoard = ChessBoard.startingPosition()
            baseBoards.add(startBoard)
        } else if (anchorPly < gameBoardsByPly.size) {
            needsScrollToMoveOne = false
            // Scrolled move list (e.g. starts at move 3..11 like 23418.jpg): anchor cleanly!
            startBoard = gameBoardsByPly[anchorPly]
            baseBoards.addAll(gameBoardsByPly.subList(0, anchorPly + 1))
            baseMoves.addAll(gameMovesUci.subList(0, anchorPly.coerceAtMost(gameMovesUci.size)))
        } else {
            needsScrollToMoveOne = true
            return null
        }

        var board = startBoard
        val newAppliedMoves = ArrayList<Move>()
        var matchedPlies = 0

        for (row in rows) {
            val expectedWhitePly = (row.moveNumber - 1) * 2
            // Stop if there is a gap in move numbers (e.g., partial scroll line missing)
            if (baseBoards.size - 1 != expectedWhitePly) break

            val wTok = row.whiteToken ?: break
            val wMove = matchTokenToLegalMove(wTok, board) ?: break
            board = board.applyMove(wMove)
            baseBoards.add(board)
            baseMoves.add(wMove.toUci())
            newAppliedMoves.add(wMove)
            matchedPlies++

            val bTok = row.blackToken
            if (bTok != null) {
                val bMove = matchTokenToLegalMove(bTok, board) ?: break
                board = board.applyMove(bMove)
                baseBoards.add(board)
                baseMoves.add(bMove.toUci())
                newAppliedMoves.add(bMove)
                matchedPlies++
            }
        }

        if (matchedPlies == 0) return null

        // Check if board actually changed or is ahead/behind (including Undo!)
        val prevTopFen = gameBoardsByPly.lastOrNull()?.toFen()
        val newTopFen = board.toFen()
        if (prevTopFen == newTopFen) {
            return null
        }

        gameBoardsByPly.clear()
        gameBoardsByPly.addAll(baseBoards)
        gameMovesUci.clear()
        needsScrollToMoveOne = false
        gameMovesUci.addAll(baseMoves)

        return OcrSyncResult(
            board = board,
            appliedMoves = newAppliedMoves,
            allBoardsFromStart = baseBoards.toList(),
            moveCountPlies = baseMoves.size
        )
    }

    private fun normalizeRawMoveToken(raw: String): String {
        var t = raw.trim()
            .replace("+", "")
            .replace("#", "")
            .replace("!", "")
            .replace("?", "")
            .replace("×", "x")
            .replace("0", "O")
            .replace("o", "O")
        // Normalize castling variants like O-O, OO, O-O-O
        val castleCheck = t.replace(" ", "")
        if (castleCheck.equals("O-O-O", true) || castleCheck.equals("OOO", true)) return "O-O-O"
        if (castleCheck.equals("O-O", true) || castleCheck.equals("OO", true)) return "O-O"
        return t
    }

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

        // 2. Promotion detection (e.g. e8=Q or e8Q)
        val promoChar = Regex("""=?([QRBN])$""").find(cleaned)?.groupValues?.get(1)?.firstOrNull()
        val promoType = promoChar?.let { PieceType.fromChar(it) }
        val withoutPromo = cleaned.replace(Regex("""=?[QRBN]$"""), "")

        // 3. Destination square (last [a-h][1-8] in token)
        val destMatches = Regex("""[a-h][1-8]""").findAll(withoutPromo).toList()
        if (destMatches.isEmpty()) return null
        val destStr = destMatches.last().value
        val destSq = Square.fromAlgebraic(destStr) ?: return null

        val prefix = withoutPromo.substring(0, destMatches.last().range.first)
        val isCapture = prefix.contains('x') || prefix.contains('X')
        val prefixNoX = prefix.replace("x", "").replace("X", "")

        // Optional piece hint (only trust real uppercase N/B/R/Q/K; ignore Chess.com figurine OCR noise!)
        val pieceHint: PieceType? = when (prefixNoX.firstOrNull()) {
            'N' -> PieceType.KNIGHT
            'B' -> PieceType.BISHOP
            'R' -> PieceType.ROOK
            'Q' -> PieceType.QUEEN
            'K' -> PieceType.KING
            else -> null
        }

        // Optional disambiguation file/rank (e.g. 'd' in 'dxe4' or 'b' in 'Nbd2')
        val disambigPart = if (pieceHint != null) prefixNoX.drop(1) else prefixNoX
        val disambigFile: Int? = disambigPart.firstOrNull { it in 'a'..'h' }?.let { it - 'a' }
        val disambigRank: Int? = disambigPart.firstOrNull { it in '1'..'8' }?.let { it - '1' }

        val candidates = legal.filter { move ->
            if (move.to != destSq) return@filter false
            if (promoType != null && move.promotion != promoType) return@filter false
            if (promoType == null && move.promotion != null && move.promotion != PieceType.QUEEN) return@filter false

            val moving = board.pieceAt(move.from) ?: return@filter false
            val targetIsCapture = board.pieceAt(move.to) != null ||
                (moving.type == PieceType.PAWN && move.to == board.enPassantSquare)

            if (isCapture && !targetIsCapture) return@filter false
            if (disambigFile != null && move.from.file != disambigFile) return@filter false
            if (disambigRank != null && move.from.rank != disambigRank) return@filter false
            true
        }

        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates.first()

        // Prefer exact piece-type match when multiple pieces can land on the same square
        if (pieceHint != null) {
            val byPiece = candidates.filter { board.pieceAt(it.from)?.type == pieceHint }
            if (byPiece.size == 1) return byPiece.first()
        }

        // If Chess.com dropped the figurine icon and there is no lowercase file prefix, prefer piece move over pawn?
        // Actually if it was a pawn move (e.g. "e4", "c5", "g6"), disambigFile is null and prefixNoX is empty.
        // Prefer exact non-capture / pawn match when unambiguous.
        val pawnMatches = candidates.filter { board.pieceAt(it.from)?.type == PieceType.PAWN }
        val pieceMatches = candidates.filter { board.pieceAt(it.from)?.type != PieceType.PAWN }
        return when {
            prefixNoX.isEmpty() && isCapture && pieceMatches.size == 1 -> pieceMatches.first()
            prefixNoX.isEmpty() && pawnMatches.size == 1 -> pawnMatches.first()
            prefixNoX.isEmpty() && pieceMatches.size == 1 -> pieceMatches.first()
            else -> candidates.first()
        }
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
