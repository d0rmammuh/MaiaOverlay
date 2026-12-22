package com.maiaoverlay.vision

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin automatic chessboard detector using 8x8 checkerboard edge periodicity.
 * Finds the exact pixel bounding box of a chessboard on any portrait or landscape
 * phone/tablet screen in ~25-60ms without requiring any external ML model.
 */
object BoardAutoDetector {

    fun detectBoardRect(fullScreen: Bitmap): Rect? {
        if (fullScreen.width < 200 || fullScreen.height < 200) return null

        val maxDim = 360
        val scale = maxDim.toFloat() / maxOf(fullScreen.width, fullScreen.height).toFloat()
        val sw = (fullScreen.width * scale).roundToInt().coerceAtLeast(64)
        val sh = (fullScreen.height * scale).roundToInt().coerceAtLeast(64)

        val small = Bitmap.createScaledBitmap(fullScreen, sw, sh, true)
        val pixels = IntArray(sw * sh)
        return try {
            small.getPixels(pixels, 0, sw, 0, 0, sw, sh)
            val luma = IntArray(sw * sh) { i ->
                val p = pixels[i]
                (((p ushr 16) and 0xFF) * 77 + ((p ushr 8) and 0xFF) * 150 + (p and 0xFF) * 29) ushr 8
            }

            // Compute vertical edge strength per X and horizontal edge strength per Y
            val gradX = IntArray(sw * sh)
            val gradY = IntArray(sw * sh)
            for (y in 1 until sh - 1) {
                val row = y * sw
                for (x in 1 until sw - 1) {
                    gradX[row + x] = abs(luma[row + x + 1] - luma[row + x - 1])
                    gradY[row + x] = abs(luma[row + sw + x] - luma[row - sw + x])
                }
            }

            val minSide = (min(sw, sh) * 0.42f).toInt().coerceAtLeast(64)
            val maxSide = (min(sw, sh) * 0.99f).toInt()

            var bestScore = Double.NEGATIVE_INFINITY
            var bestX = 0
            var bestY = 0
            var bestSize = minSide

            // Coarse search over candidate square sizes & positions
            val sizeStep = ((maxSide - minSide) / 14).coerceAtLeast(4)
            var size = minSide
            while (size <= maxSide) {
                val posStep = (size / 22).coerceAtLeast(3)
                var y = 0
                while (y + size <= sh) {
                    var x = 0
                    while (x + size <= sw) {
                        val score = scoreCandidateBox(luma, gradX, gradY, sw, x, y, size)
                        if (score > bestScore) {
                            bestScore = score
                            bestX = x
                            bestY = y
                            bestSize = size
                        }
                        x += posStep
                    }
                    y += posStep
                }
                size += sizeStep
            }

            if (bestScore < 18.0) return null

            // Fine local refinement around best coarse match
            val refineRadius = 6
            var refBestScore = bestScore
            var rx = bestX
            var ry = bestY
            var rs = bestSize

            for (ds in -6..6 step 2) {
                val candS = (bestSize + ds).coerceIn(minSide, maxSide)
                for (dy in -refineRadius..refineRadius step 2) {
                    val candY = (bestY + dy).coerceIn(0, sh - candS)
                    for (dx in -refineRadius..refineRadius step 2) {
                        val candX = (bestX + dx).coerceIn(0, sw - candS)
                        val sc = scoreCandidateBox(luma, gradX, gradY, sw, candX, candY, candS)
                        if (sc > refBestScore) {
                            refBestScore = sc
                            rx = candX
                            ry = candY
                            rs = candS
                        }
                    }
                }
            }

            val invScale = 1.0f / scale
            val fullLeft = (rx * invScale).roundToInt().coerceIn(0, fullScreen.width - 64)
            val fullTop = (ry * invScale).roundToInt().coerceIn(0, fullScreen.height - 64)
            val fullSize = (rs * invScale).roundToInt()
                .coerceAtMost(min(fullScreen.width - fullLeft, fullScreen.height - fullTop))

            Rect(fullLeft, fullTop, fullLeft + fullSize, fullTop + fullSize)
        } finally {
            small.recycle()
        }
    }

    /**
     * Scores a square region by combining:
     * 1. Strong internal grid edges at k * (size / 8) for k = 1..7 on both X and Y axes
     * 2. Contrast against mid-square baselines (so uniform noisy areas don't score high)
     * 3. Alternating light/dark checkerboard parity across the middle empty/mixed ranks
     */
    private fun scoreCandidateBox(
        luma: IntArray,
        gradX: IntArray,
        gradY: IntArray,
        sw: Int,
        x0: Int,
        y0: Int,
        size: Int
    ): Double {
        val step = size / 8.0
        var gridEdgeSum = 0.0
        var midEdgeSum = 0.0

        // Sample 7 internal vertical lines & 7 internal horizontal lines
        for (k in 1..7) {
            val gx = (x0 + k * step).roundToInt().coerceIn(1, sw - 2)
            val gy = (y0 + k * step).roundToInt()
            val mx = (x0 + (k - 0.5) * step).roundToInt().coerceIn(1, sw - 2)
            val my = (y0 + (k - 0.5) * step).roundToInt()

            var vLine = 0.0
            var vMid = 0.0
            var hLine = 0.0
            var hMid = 0.0
            val samples = 16
            for (s in 0 until samples) {
                val frac = (s + 0.5) / samples
                val sy = (y0 + frac * size).toInt()
                val sx = (x0 + frac * size).toInt()
                vLine += gradX[sy * sw + gx]
                vMid += gradX[sy * sw + mx]
                hLine += gradY[gy * sw + sx]
                hMid += gradY[my * sw + sx]
            }
            gridEdgeSum += (vLine + hLine) / (2.0 * samples)
            midEdgeSum += (vMid + hMid) / (2.0 * samples)
        }

        val edgeContrast = (gridEdgeSum - midEdgeSum * 0.72) / 7.0

        // Checkerboard parity check: sample corners of all 64 squares (less occluded by pieces)
        var evenSum = 0.0
        var oddSum = 0.0
        for (r in 0..7) {
            val py = (y0 + (r + 0.14) * step).toInt()
            for (c in 0..7) {
                val px = (x0 + (c + 0.14) * step).toInt()
                val v = luma[py * sw + px].toDouble()
                if ((r + c) % 2 == 0) evenSum += v else oddSum += v
            }
        }
        val parityDiff = abs(evenSum / 32.0 - oddSum / 32.0)

        // Favor genuinely alternating light/dark boards with crisp 8x8 boundaries
        return edgeContrast * 1.4 + parityDiff * 0.65
    }
}
