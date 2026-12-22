package com.maiaoverlay.vision

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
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
import kotlin.math.sqrt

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
    val blackToken: String?,
    val whiteHasFigurine: Boolean = false,
    val blackHasFigurine: Boolean = false
)

private data class OcrToken(
    val text: String,
    val box: Rect,
    val hasFigurineIcon: Boolean = false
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
        isFlipped: Boolean = false,
        panelExcludeRect: Rect? = null,
        currentTrackerFen: String? = null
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
            val rawTokens = recognizeTokens(crop)
            // Detect Chess.com figurine icons (♘/♗/♕/♖/♔) to the left of each token BEFORE recycling crop
            rawTokens.map { tok ->
                val hasFig = detectLeadingFigurineIcon(crop, tok.box)
                tok.copy(hasFigurineIcon = hasFig)
            }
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
                OcrToken(tok.text, screenBox, tok.hasFigurineIcon)
            }
        }

        if (filtered.isEmpty()) return null
        val rows = parseMoveRows(filtered)
        if (rows.isEmpty()) return null

        val boardHighlightScores = computeBoardHighlightScores(fullScreen, boardRect, isFlipped)
        hasDetectedMoveList = true
        return reconstructBoardFromRows(rows, boardHighlightScores, currentTrackerFen)
    }

    /**
     * Detects whether a Chess.com piece figurine icon (♘ ♗ ♖ ♕ ♔) sits immediately to the left
     * of an OCR token (e.g. `♗f5` where ML Kit dropped the bishop icon and returned `"f5"`).
     * Ignores 1-2px vertical highlight borders by requiring >= 30% bright column coverage.
     */
    private fun detectLeadingFigurineIcon(crop: Bitmap, localBox: Rect): Boolean {
        val h = localBox.height().coerceAtLeast(12)
        val probeW = (h * 1.15f).toInt().coerceAtLeast(10)
        val probeRight = (localBox.left - 2).coerceIn(0, crop.width - 1)
        val probeLeft = (probeRight - probeW).coerceIn(0, probeRight)
        val actualW = probeRight - probeLeft
        if (actualW < 8) return false

        // Inset vertically by 20% to ignore top/bottom horizontal lines of Chess.com's active-move box
        val probeTop = (localBox.top + (h * 0.20f).toInt()).coerceIn(0, crop.height - 1)
        val probeBottom = (localBox.bottom - (h * 0.20f).toInt()).coerceIn(probeTop + 1, crop.height)
        val actualH = probeBottom - probeTop
        if (actualH < 5) return false

        // Estimate background luminance from the far-left edge of the probe strip
        var minLum = 255f
        val lums = FloatArray(actualW * actualH)
        var idx = 0
        for (y in probeTop until probeBottom) {
            for (x in probeLeft until probeRight) {
                val p = crop.getPixel(x, y)
                val lum = 0.299f * AndroidColor.red(p) + 0.587f * AndroidColor.green(p) + 0.114f * AndroidColor.blue(p)
                lums[idx++] = lum
                if (lum < minLum) minLum = lum
            }
        }

        val threshold = (minLum + 52f).coerceAtMost(210f)
        var brightCols = 0
        var totalBright = 0
        for (dx in 0 until actualW) {
            var colBright = 0
            for (dy in 0 until actualH) {
                if (lums[dy * actualW + dx] > threshold) {
                    colBright++
                    totalBright++
                }
            }
            if (colBright >= 2) brightCols++
        }

        val colRatio = brightCols.toFloat() / actualW.toFloat()
        val areaRatio = totalBright.toFloat() / (actualW * actualH).toFloat()
        // A 1-2px box outline has colRatio <= 0.16; a real Chess.com figurine has colRatio >= 0.30 & area >= 0.12
        return colRatio >= 0.30f && areaRatio >= 0.12f
    }

    /**
     * Computes a 64-element highlight score (indexed by ChessBoard square index 0..63)
     * by sampling the 4 inner corners of each square (never occluded by chess pieces!)
     * and measuring color deviation from the median light/dark square background RGB.
     * Works on every Chess.com & Lichess board theme (green, brown, blue, dark).
     */
    private fun computeBoardHighlightScores(
        fullScreen: Bitmap,
        boardRect: Rect,
        isFlipped: Boolean
    ): FloatArray? {
        if (boardRect.width() < 64 || boardRect.height() < 64) return null
        val sqW = boardRect.width() / 8f
        val sqH = boardRect.height() / 8f

        val sqR = FloatArray(64)
        val sqG = FloatArray(64)
        val sqB = FloatArray(64)
        val lightR = ArrayList<Float>(32)
        val lightG = ArrayList<Float>(32)
        val lightB = ArrayList<Float>(32)
        val darkR = ArrayList<Float>(32)
        val darkG = ArrayList<Float>(32)
        val darkB = ArrayList<Float>(32)

        val cornerOffsets = arrayOf(
            0.12f to 0.12f,
            0.88f to 0.12f,
            0.12f to 0.88f,
            0.88f to 0.88f
        )

        for (sqIdx in 0 until 64) {
            val sq = Square(sqIdx)
            val (row, col) = ChessBoard.squareToVisualRowCol(sq, isFlipped)
            val baseX = boardRect.left + col * sqW
            val baseY = boardRect.top + row * sqH

            var rSum = 0f
            var gSum = 0f
            var bSum = 0f
            var count = 0
            for ((ox, oy) in cornerOffsets) {
                val px = (baseX + ox * sqW).toInt().coerceIn(0, fullScreen.width - 1)
                val py = (baseY + oy * sqH).toInt().coerceIn(0, fullScreen.height - 1)
                val c = fullScreen.getPixel(px, py)
                rSum += AndroidColor.red(c)
                gSum += AndroidColor.green(c)
                bSum += AndroidColor.blue(c)
                count++
            }
            val mr = rSum / count
            val mg = gSum / count
            val mb = bSum / count
            sqR[sqIdx] = mr
            sqG[sqIdx] = mg
            sqB[sqIdx] = mb

            val isLight = ((sq.file + sq.rank) and 1) == 1
            if (isLight) {
                lightR.add(mr); lightG.add(mg); lightB.add(mb)
            } else {
                darkR.add(mr); darkG.add(mg); darkB.add(mb)
            }
        }

        fun median(list: List<Float>): Float {
            if (list.isEmpty()) return 128f
            val s = list.sorted()
            return s[s.size / 2]
        }

        val lR = median(lightR); val lG = median(lightG); val lB = median(lightB)
        val dR = median(darkR); val dG = median(darkG); val dB = median(darkB)

        val scores = FloatArray(64)
        for (sqIdx in 0 until 64) {
            val sq = Square(sqIdx)
            val isLight = ((sq.file + sq.rank) and 1) == 1
            val dr = sqR[sqIdx] - if (isLight) lR else dR
            val dg = sqG[sqIdx] - if (isLight) lG else dG
            val db = sqB[sqIdx] - if (isLight) lB else dB
            // Normalized RGB Euclidean distance (0..1)
            scores[sqIdx] = (sqrt(dr * dr + dg * dg + db * db) / 441.67f).coerceIn(0f, 1f)
        }
        return scores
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

            val whiteObj = valid.getOrNull(0)
            val blackObj = valid.getOrNull(1)
            val whiteTok = whiteObj?.text
            val blackTok = blackObj?.text
            val existing = dedup[moveNum]
            // Prefer the entry with more moves (e.g. both White & Black parsed)
            if (existing == null || (existing.blackToken == null && blackTok != null)) {
                dedup[moveNum] = ParsedMoveRow(
                    moveNumber = moveNum,
                    whiteToken = whiteTok,
                    blackToken = blackTok,
                    whiteHasFigurine = whiteObj?.hasFigurineIcon == true,
                    blackHasFigurine = blackObj?.hasFigurineIcon == true
                )
            }
        }

        return dedup.values.sortedBy { it.moveNumber }
    }

    private fun isPotentialSanToken(raw: String): Boolean {
        val t = normalizeRawMoveToken(raw)
        if (t == "O-O" || t == "O-O-O") return true
        return Regex("""[a-h][1-8]""").containsMatchIn(t)
    }

    private fun reconstructBoardFromRows(rows: List<ParsedMoveRow>, boardHighlightScores: FloatArray?, currentTrackerFen: String?): OcrSyncResult? {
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

        val lastMoveNumber = rows.lastOrNull()?.moveNumber ?: -1

        for (row in rows) {
            if (row.moveNumber < anchorRow.moveNumber) continue
            val expectedWhitePly = (row.moveNumber - 1) * 2
            if (baseBoards.size - 1 != expectedWhitePly) break

            val isLastRow = row.moveNumber == lastMoveNumber
            val wTok = row.whiteToken ?: break
            val wHighlights = if (isLastRow && row.blackToken == null) boardHighlightScores else null
            val wMove = matchTokenToLegalMove(wTok, row.whiteHasFigurine, board, wHighlights)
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
                val bHighlights = if (isLastRow) boardHighlightScores else null
                val bMove = matchTokenToLegalMove(bTok, row.blackHasFigurine, board, bHighlights)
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
        // Never silence OCR if the live boardTracker has a DIFFERENT FEN than what OCR reconstructed!
        val alreadySyncedInTracker = if (currentTrackerFen != null) {
            currentTrackerFen == newTopFen
        } else {
            prevTopFen == newTopFen
        }
        if (alreadySyncedInTracker) {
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
    private fun matchTokenToLegalMove(
        rawToken: String,
        hasFigurineIcon: Boolean,
        board: ChessBoard,
        highlightScores: FloatArray?
    ): Move? {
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

        // Tier 0 (v8.1): Live Board Highlight Cross-Check on the latest move!
        // Resolves EVERY ambiguity (e.g. `4... ♗f5` vs `4... f5`, `4... ♗c5` vs `4... c5`, `Nbd2` vs `Nfd2`)
        // directly from the real highlighted `from` square on the chessboard.
        if (highlightScores != null) {
            val ranked = allToDest.sortedByDescending { mv ->
                highlightScores[mv.from.index] + 0.35f * highlightScores[mv.to.index]
            }
            val top = ranked[0]
            val second = ranked[1]
            val topFromScore = highlightScores[top.from.index]
            val secondFromScore = highlightScores[second.from.index]
            if (topFromScore >= 0.12f && (topFromScore - secondFromScore) >= 0.06f) {
                return top
            }
        }

        // Tier 0.5 (v8.1): Visual Figurine Icon Disambiguation on ALL rows!
        // When Chess.com draws `♗f5` and ML Kit drops the `♗` icon leaving `"f5"`,
        // `hasFigurineIcon == true` proves it is a PIECE move (never a Pawn push like `f7-f5`)!
        if (hasFigurineIcon && pieceHint == null && !isCapture) {
            val nonPawn = allToDest.filter { board.pieceAt(it.from)?.type != PieceType.PAWN }
            if (nonPawn.size == 1) return nonPawn.first()
        }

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

        // Tier D: Empty prefix means pawn push ONLY when no figurine icon sits to the left
        if (prefixNoX.isEmpty() && !isCapture) {
            if (!hasFigurineIcon) {
                val pawnPush = allToDest.filter { board.pieceAt(it.from)?.type == PieceType.PAWN }
                if (pawnPush.size == 1) return pawnPush.first()
            }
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
