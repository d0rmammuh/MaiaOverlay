package com.maiavision.chess

/**
 * Reconciles a DOM-observed piece placement with the last trusted position.
 *
 * Applying the detected legal transition to the previous trusted board preserves exact
 * castling rights, en-passant target squares and move counters even when a site's DOM
 * fallback FEN omits them. Multi-move jumps fall back to the supplied FEN metadata.
 */
object TrackedBoardResolver {

    data class Resolution(
        val board: ChessBoard,
        val transitionMove: Move?
    )

    fun samePiecePlacement(a: ChessBoard, b: ChessBoard): Boolean {
        for (i in 0 until 64) {
            if (a.pieceAtIndex(i) != b.pieceAtIndex(i)) return false
        }
        return true
    }

    fun detectTransitionMove(prev: ChessBoard?, currPlacement: ChessBoard): Move? {
        if (prev == null) return null
        for (candidate in MoveGenerator.generateLegalMoves(prev)) {
            val after = try {
                prev.applyMove(candidate)
            } catch (_: Exception) {
                continue
            }
            if (samePiecePlacement(after, currPlacement)) return candidate
        }
        return null
    }

    fun resolve(
        prev: ChessBoard?,
        observed: ChessBoard,
        manualTurnOverride: Color? = null
    ): Resolution {
        if (prev == null) {
            val board = manualTurnOverride?.let { observed.withSideToMove(it) } ?: observed
            return Resolution(board, null)
        }

        val placementUnchanged = samePiecePlacement(prev, observed)
        val base: ChessBoard
        var transition: Move? = null
        if (placementUnchanged) {
            // Clock-only updates must not reset halfmove/fullmove clocks or castling/EP state.
            base = if (prev.sideToMove == observed.sideToMove) {
                prev
            } else {
                prev.withSideToMove(observed.sideToMove)
            }
        } else {
            val moved = detectTransitionMove(prev, observed)
            if (moved != null) {
                transition = moved
                base = prev.applyMove(moved)
            } else {
                base = observed
            }
        }

        val resolved = manualTurnOverride?.let { override ->
            transition = null
            base.withSideToMove(override)
        } ?: base
        return Resolution(resolved, transition)
    }
}
