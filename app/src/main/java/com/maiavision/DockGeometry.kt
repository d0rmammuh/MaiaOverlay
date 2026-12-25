package com.maiavision

/** Pure geometry helper for keeping at least half of the floating dock reachable. */
internal object DockGeometry {
    fun clampOffset(
        dx: Float,
        dy: Float,
        containerWidthPx: Int,
        containerHeightPx: Int,
        dockWidthPx: Int,
        dockHeightPx: Int
    ): Pair<Float, Float> {
        if (containerWidthPx <= 0 || containerHeightPx <= 0 || dockWidthPx <= 0 || dockHeightPx <= 0) {
            return dx to dy
        }
        val minVisibleX = dockWidthPx * 0.5f
        val minVisibleY = minOf(dockHeightPx * 0.5f, containerHeightPx * 0.35f)
        val rawMinX = minVisibleX - containerWidthPx
        val rawMaxX = dockWidthPx - minVisibleX
        val rawMinY = minVisibleY - containerHeightPx
        val rawMaxY = dockHeightPx - minVisibleY
        val minX = minOf(rawMinX, rawMaxX)
        val maxX = maxOf(rawMinX, rawMaxX)
        val minY = minOf(rawMinY, rawMaxY)
        val maxY = maxOf(rawMinY, rawMaxY)
        return dx.coerceIn(minX, maxX) to dy.coerceIn(minY, maxY)
    }
}
