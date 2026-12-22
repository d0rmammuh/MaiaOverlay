package com.maiaoverlay.vision

import com.maiaoverlay.chess.CastlingRights
import com.maiaoverlay.chess.ChessBoard
import com.maiaoverlay.chess.Color
import com.maiaoverlay.chess.Move
import com.maiaoverlay.chess.MoveGenerator
import com.maiaoverlay.chess.Piece
import com.maiaoverlay.chess.PieceType

sealed class BoardUpdateResult {
    data object Unchanged : BoardUpdateResult()
    data class Transitioned(
        val board: ChessBoard,
        val appliedMoves: List<Move>,
        val history: List<ChessBoard>
    ) : BoardUpdateResult()

    data class ResetToStart(
        val board: ChessBoard,
        val history: List<ChessBoard>
    ) : BoardUpdateResult()

    data class ForceSynced(
        val board: ChessBoard,
        val history: List<ChessBoard>
    ) : BoardUpdateResult()

    data class RejectedNoise(val reason: String) : BoardUpdateResult()
}

/**
 * Stateful chess tracker that validates recognized 8x8 visual piece matrices
 * against legal chess transitions to reject mid-drag frames, animations, and popups.
 */
class BoardStateTracker(
    initialBoard: ChessBoard = ChessBoard.startingPosition()
) {
    private val lock = Any()
    private var currentBoard: ChessBoard = initialBoard
    private val historyBuffer: ArrayDeque<ChessBoard> = ArrayDeque<ChessBoard>().apply {
        addLast(initialBoard)
    }

    /** Most recent recognized visual matrix, kept for manual "Force Sync FEN". */
    @Volatile
    private var lastVisualMatrix: Array<Array<Piece?>>? = null

    fun getCurrentBoard(): ChessBoard = synchronized(lock) { currentBoard }

    /** Returns up to the last 8 board states (oldest -> newest) for Maia-3 history encoding. */
    fun getRecentHistory(maxFrames: Int = 8): List<ChessBoard> = synchronized(lock) {
        historyBuffer.takeLast(maxFrames)
    }

    fun reset(): BoardUpdateResult.ResetToStart = synchronized(lock) {
        currentBoard = ChessBoard.startingPosition()
        historyBuffer.clear()
        historyBuffer.addLast(currentBoard)
        BoardUpdateResult.ResetToStart(currentBoard, historyBuffer.toList())
    }

    fun switchActiveTurn(): BoardUpdateResult.ForceSynced = synchronized(lock) {
        currentBoard = currentBoard.withSideToMove(currentBoard.sideToMove.opposite())
        if (historyBuffer.isNotEmpty()) {
            historyBuffer.removeLast()
        }
        historyBuffer.addLast(currentBoard)
        BoardUpdateResult.ForceSynced(currentBoard, historyBuffer.toList())
    }

    /**
     * Evaluates a newly classified 8x8 visual piece grid against the current valid chess state.
     */
    fun processDetectedMatrix(
        visualMatrix: Array<Array<Piece?>>,
        isFlipped: Boolean
    ): BoardUpdateResult = synchronized(lock) {
        lastVisualMatrix = visualMatrix
        val detectedSquares = ChessBoard.visualGridToSquares(visualMatrix, isFlipped)

        // 1. Unchanged position
        if (currentBoard.matchesPiecePlacement(detectedSquares)) {
            return@synchronized BoardUpdateResult.Unchanged
        }

        // 2. New game detected (standard starting position)
        val startBoard = ChessBoard.startingPosition()
        if (startBoard.matchesPiecePlacement(detectedSquares)) {
            currentBoard = startBoard
            historyBuffer.clear()
            historyBuffer.addLast(currentBoard)
            return@synchronized BoardUpdateResult.ResetToStart(currentBoard, historyBuffer.toList())
        }

        // 3. Single legal move transition (most common case)
        val legalMoves = MoveGenerator.generateLegalMoves(currentBoard)
        for (move in legalMoves) {
            val candidate = currentBoard.applyMove(move)
            if (candidate.matchesPiecePlacement(detectedSquares)) {
                commitBoard(candidate)
                return@synchronized BoardUpdateResult.Transitioned(
                    board = candidate,
                    appliedMoves = listOf(move),
                    history = historyBuffer.toList()
                )
            }
        }

        // 4. Two-ply legal transition (handles fast premove / bullet move pair within one polling interval)
        // Quick heuristic: a 2-ply change modifies at most 8 squares.
        val diffCount = countSquareDifferences(currentBoard, detectedSquares)
        if (diffCount in 2..8) {
            for (move1 in legalMoves) {
                val after1 = currentBoard.applyMove(move1)
                val replies = MoveGenerator.generateLegalMoves(after1)
                for (move2 in replies) {
                    val after2 = after1.applyMove(move2)
                    if (after2.matchesPiecePlacement(detectedSquares)) {
                        commitBoard(after1)
                        commitBoard(after2)
                        return@synchronized BoardUpdateResult.Transitioned(
                            board = after2,
                            appliedMoves = listOf(move1, move2),
                            history = historyBuffer.toList()
                        )
                    }
                }
            }
        }

        BoardUpdateResult.RejectedNoise("Board diff ($diffCount squares) does not match a legal 1- or 2-ply transition")
    }

    /**
     * Manual fallback ("Force Sync FEN"): accepts the latest recognized visual matrix
     * directly if the board has valid kings, inferring plausible castling rights.
     */
    fun forceSyncFromLastMatrix(
        isFlipped: Boolean,
        sideToMove: Color = currentBoard.sideToMove
    ): BoardUpdateResult = synchronized(lock) {
        val matrix = lastVisualMatrix
            ?: return@synchronized BoardUpdateResult.RejectedNoise("No captured board frame available yet")
        forceSyncFromMatrix(matrix, isFlipped, sideToMove)
    }

    fun forceSyncFromMatrix(
        visualMatrix: Array<Array<Piece?>>,
        isFlipped: Boolean,
        sideToMove: Color = currentBoard.sideToMove
    ): BoardUpdateResult = synchronized(lock) {
        val squares = ChessBoard.visualGridToSquares(visualMatrix, isFlipped)

        // Basic sanity check: must have exactly 1 white king and 1 black king
        val whiteKings = squares.count { it?.color == Color.WHITE && it.type == PieceType.KING }
        val blackKings = squares.count { it?.color == Color.BLACK && it.type == PieceType.KING }
        if (whiteKings != 1 || blackKings != 1) {
            return@synchronized BoardUpdateResult.RejectedNoise(
                "Invalid king count (W=$whiteKings, B=$blackKings) for Force Sync"
            )
        }

        val inferredCastling = CastlingRights(
            whiteKingSide = squares[4] == Piece(Color.WHITE, PieceType.KING) &&
                squares[7] == Piece(Color.WHITE, PieceType.ROOK),
            whiteQueenSide = squares[4] == Piece(Color.WHITE, PieceType.KING) &&
                squares[0] == Piece(Color.WHITE, PieceType.ROOK),
            blackKingSide = squares[60] == Piece(Color.BLACK, PieceType.KING) &&
                squares[63] == Piece(Color.BLACK, PieceType.ROOK),
            blackQueenSide = squares[60] == Piece(Color.BLACK, PieceType.KING) &&
                squares[56] == Piece(Color.BLACK, PieceType.ROOK)
        )

        val synced = ChessBoard(
            squares = squares,
            sideToMove = sideToMove,
            castlingRights = inferredCastling,
            enPassantSquare = null,
            halfMoveClock = 0,
            fullMoveNumber = currentBoard.fullMoveNumber
        )
        currentBoard = synced
        historyBuffer.clear()
        historyBuffer.addLast(synced)
        BoardUpdateResult.ForceSynced(synced, historyBuffer.toList())
    }

    private fun commitBoard(next: ChessBoard) {
        currentBoard = next
        historyBuffer.addLast(next)
        while (historyBuffer.size > MAX_HISTORY) {
            historyBuffer.removeFirst()
        }
    }

    private fun countSquareDifferences(board: ChessBoard, other: Array<Piece?>): Int {
        var diffs = 0
        for (i in 0 until 64) {
            if (board.pieceAtIndex(i) != other[i]) diffs++
        }
        return diffs
    }

    companion object {
        private const val MAX_HISTORY = 16
    }
}
