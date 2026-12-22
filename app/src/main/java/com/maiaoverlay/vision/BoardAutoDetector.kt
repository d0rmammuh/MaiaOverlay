package com.maiaoverlay.vision

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin high-precision automatic chessboard detector.
 * Stage 1: Coarse 8x8 checkerboard edge-periodicity + parity search (420px scale).
 * Stage 2: Fine 1-pixel outer-border snapping (720px scale) so the detected Rect
 *          aligns tightly with Chess.com / Lichess board edges without vertical drift.
 */
object BoardAutoDetector {

    fun detectBoardRect(fullScreen: Bitmap): Rect? {
        if (fullScreen.width < 200 || fullScreen.height < 200) return null

        // Stage 1: Coarse search at 420px max dim
        val coarseMax = 420
        val coarseScale = coarseMax.toFloat() / maxOf(fullScreen.width, fullScreen.height).toFloat()
        val cw = (fullScreen.width * coarseScale).roundToInt().coerceAtLeast(80)
        val ch = (fullScreen.height * coarseScale).roundToInt().coerceAtLeast(80)

        val coarseBmp = Bitmap.createScaledBitmap(fullScreen, cw, ch, true)
        val coarseRect = try {
            findCoarseBoardRect(coarseBmp, cw, ch)
        } finally {
            coarseBmp.recycle()
        } ?: return null

        // Map coarse box back to full screen coordinates
        val inv = 1.0f / coarseScale
        var left = (coarseRect.left * inv).roundToInt()
        var top = (coarseRect.top * inv).roundToInt()
        var right = (coarseRect.right * inv).roundToInt()
        var bottom = (coarseRect.bottom * inv).roundToInt()

        // Stage 2: Fine 1-px internal grid & outer-border alignment at 720px max dim
        val fineMax = 720
        val fineScale = min(1.0f, fineMax.toFloat() / maxOf(fullScreen.width, fullScreen.height).toFloat())
        val fw = (fullScreen.width * fineScale).roundToInt()
        val fh = (fullScreen.height * fineScale).roundToInt()

        val fineBmp = Bitmap.createScaledBitmap(fullScreen, fw, fh, true)
        try {
            val snapped = snapBordersFine(
                bmp = fineBmp,
                fw = fw,
                fh = fh,
                initLeft = (left * fineScale).roundToInt(),
                initTop = (top * fineScale).roundToInt(),
                initSize = ((right - left) * fineScale).roundToInt()
            )
            val invFine = 1.0f / fineScale
            left = (snapped.left * invFine).roundToInt()
            top = (snapped.top * invFine).roundToInt()
            val size = (snapped.width() * invFine).roundToInt()
                .coerceAtMost(min(fullScreen.width - left, fullScreen.height - top))
            left = left.coerceIn(0, (fullScreen.width - size).coerceAtLeast(0))
            top = top.coerceIn(0, (fullScreen.height - size).coerceAtLeast(0))
            return Rect(left, top, left + size, top + size)
        } finally {
            fineBmp.recycle()
        }
    }

    private fun findCoarseBoardRect(bmp: Bitmap, sw: Int, sh: Int): Rect? {
        val pixels = IntArray(sw * sh)
        bmp.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        val luma = IntArray(sw * sh) { i ->
            val p = pixels[i]
            (((p ushr 16) and 0xFF) * 77 + ((p ushr 8) and 0xFF) * 150 + (p and 0xFF) * 29) ushr 8
        }

        val gradX = IntArray(sw * sh)
        val gradY = IntArray(sw * sh)
        for (y in 1 until sh - 1) {
            val row = y * sw
            for (x in 1 until sw - 1) {
                gradX[row + x] = abs(luma[row + x + 1] - luma[row + x - 1])
                gradY[row + x] = abs(luma[row + sw + x] - luma[row - sw + x])
            }
        }

        val minSide = (min(sw, sh) * 0.45f).toInt().coerceAtLeast(64)
        val maxSide = (min(sw, sh) * 0.99f).toInt()

        var bestScore = Double.NEGATIVE_INFINITY
        var bestX = 0
        var bestY = 0
        var bestSize = minSide

        val sizeStep = ((maxSide - minSide) / 18).coerceAtLeast(3)
        var size = minSide
        while (size <= maxSide) {
            val posStep = (size / 26).coerceAtLeast(2)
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

        if (bestScore < 16.0) return null

        // Medium local refinement inside coarse resolution
        var refScore = bestScore
        var rx = bestX
        var ry = bestY
        var rs = bestSize
        for (ds in -6..6 step 1) {
            val cs = (bestSize + ds).coerceIn(minSide, maxSide)
            for (dy in -8..8 step 2) {
                val cy = (bestY + dy).coerceIn(0, sh - cs)
                for (dx in -8..8 step 2) {
                    val cx = (bestX + dx).coerceIn(0, sw - cs)
                    val sc = scoreCandidateBox(luma, gradX, gradY, sw, cx, cy, cs)
                    if (sc > refScore) {
                        refScore = sc
                        rx = cx
                        ry = cy
                        rs = cs
                    }
                }
            }
        }
        return Rect(rx, ry, rx + rs, ry + rs)
    }

    /**
     * Searches a tight window around the coarse box using actual 1px periodic grid edge peaks
     * on BOTH horizontal and vertical axes independently, eliminating vertical/horizontal drift.
     */
    private fun snapBordersFine(
        bmp: Bitmap,
        fw: Int,
        fh: Int,
        initLeft: Int,
        initTop: Int,
        initSize: Int
    ): Rect {
        val pixels = IntArray(fw * fh)
        bmp.getPixels(pixels, 0, fw, 0, 0, fw, fh)
        val luma = IntArray(fw * fh) { i ->
            val p = pixels[i]
            (((p ushr 16) and 0xFF) * 77 + ((p ushr 8) and 0xFF) * 150 + (p and 0xFF) * 29) ushr 8
        }

        val gradX = IntArray(fw * fh)
        val gradY = IntArray(fw * fh)
        for (y in 1 until fh - 1) {
            val row = y * fw
            for (x in 1 until fw - 1) {
                gradX[row + x] = abs(luma[row + x + 1] - luma[row + x - 1])
                gradY[row + x] = abs(luma[row + fw + x] - luma[row - fw + x])
            }
        }

        val minSize = (min(fw, fh) * 0.42f).toInt()
        val maxSize = min(fw, fh)
        var bestScore = Double.NEGATIVE_INFINITY
        var bestL = initLeft.coerceIn(0, fw - initSize.coerceAtLeast(1))
        var bestT = initTop.coerceIn(0, fh - initSize.coerceAtLeast(1))
        var bestS = initSize.coerceIn(minSize, maxSize)

        val searchPos = 14
        val searchSize = 14

        for (ds in -searchSize..searchSize step 2) {
            val s = (initSize + ds).coerceIn(minSize, maxSize)
            val lStart = (initLeft - searchPos).coerceAtLeast(0)
            val lEnd = (initLeft + searchPos).coerceAtMost(fw - s)
            val tStart = (initTop - searchPos).coerceAtLeast(0)
            val tEnd = (initTop + searchPos).coerceAtMost(fh - s)

            // Optimize X and Y independently for speed & precision
            var localBestL = bestL
            var localBestXScore = Double.NEGATIVE_INFINITY
            val sampleTop = initTop.coerceIn(0, fh - s)
            for (l in lStart..lEnd) {
                val xScore = scoreVerticalLines(gradX, fw, l, sampleTop, s)
                if (xScore > localBestXScore) {
                    localBestXScore = xScore
                    localBestL = l
                }
            }

            var localBestT = bestT
            var localBestYScore = Double.NEGATIVE_INFINITY
            for (t in tStart..tEnd) {
                val yScore = scoreHorizontalLines(gradY, fw, localBestL, t, s)
                if (yScore > localBestYScore) {
                    localBestYScore = yScore
                    localBestT = t
                }
            }

            val combined = localBestXScore + localBestYScore
            if (combined > bestScore) {
                bestScore = combined
                bestL = localBestL
                bestT = localBestT
                bestS = s
            }
        }

        return Rect(bestL, bestT, bestL + bestS, bestT + bestS)
    }

    private fun scoreVerticalLines(gradX: IntArray, fw: Int, x0: Int, y0: Int, size: Int): Double {
        val step = size / 8.0
        var sum = 0.0
        val samples = 24
        for (k in 0..8) {
            val gx = (x0 + k * step).roundToInt().coerceIn(1, fw - 2)
            val weight = if (k == 0 || k == 8) 0.7 else 1.0
            var colSum = 0.0
            for (s in 0 until samples) {
                val sy = (y0 + ((s + 0.5) / samples) * size).toInt()
                colSum += gradX[sy * fw + gx]
            }
            sum += (colSum / samples) * weight
        }
        return sum
    }

    private fun scoreHorizontalLines(gradY: IntArray, fw: Int, x0: Int, y0: Int, size: Int): Double {
        val step = size / 8.0
        var sum = 0.0
        val samples = 24
        for (k in 0..8) {
            val gy = (y0 + k * step).roundToInt().coerceIn(1, gradY.size / fw - 2)
            val weight = if (k == 0 || k == 8) 0.7 else 1.0
            var rowSum = 0.0
            for (s in 0 until samples) {
                val sx = (x0 + ((s + 0.5) / samples) * size).toInt()
                rowSum += gradY[gy * fw + sx]
            }
            sum += (rowSum / samples) * weight
        }
        return sum
    }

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

        for (k in 1..7) {
            val gx = (x0 + k * step).roundToInt().coerceIn(1, sw - 2)
            val gy = (y0 + k * step).roundToInt()
            val mx = (x0 + (k - 0.5) * step).roundToInt().coerceIn(1, sw - 2)
            val my = (y0 + (k - 0.5) * step).roundToInt()

            var vLine = 0.0
            var vMid = 0.0
            var hLine = 0.0
            var hMid = 0.0
            val samples = 14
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

        // Checkerboard parity from square corners (avoids piece occlusion)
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

        return edgeContrast * 1.4 + parityDiff * 0.65
    }
}
