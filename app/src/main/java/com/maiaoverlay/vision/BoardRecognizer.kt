package com.maiaoverlay.vision

import android.graphics.Bitmap
import com.maiaoverlay.chess.Piece

/**
 * Vision interface that converts a cropped chessboard Bitmap into an 8x8 visual piece matrix.
 * Row 0 = top visual row on screen, Col 0 = leftmost visual column on screen.
 */
interface BoardRecognizer : AutoCloseable {
    val isReady: Boolean
    suspend fun recognizeBoard(boardBitmap: Bitmap): Array<Array<Piece?>>?
}
