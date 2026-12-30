package dev.sidewall.core

/**
 * Pure-Kotlin state for interactive pinch-to-zoom, pan, and double-tap zoom
 * on saved sidewall / rim / valve photos. Shared across Android and iOS.
 */
data class PhotoZoomState(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val isZoomed: Boolean get() = scale > 1.05f
}

/**
 * Platform-agnostic zoom/pan math for saved-photo inspection dialogs.
 */
object PhotoZoomTransform {
    const val MIN_SCALE = 1f
    const val MAX_SCALE = 5f
    const val DOUBLE_TAP_SCALE = 2.5f

    /**
     * Applies a pinch/pan gesture around [centroidX], [centroidY] within a viewport of
     * [viewportWidth] × [viewportHeight] pixels, clamping scale to [MIN_SCALE]..[MAX_SCALE]
     * and keeping the image edges within the viewport.
     */
    fun applyTransform(
        current: PhotoZoomState,
        zoomChange: Float,
        panX: Float,
        panY: Float,
        centroidX: Float,
        centroidY: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): PhotoZoomState {
        val safeZoom = if (zoomChange.isFinite() && zoomChange > 0f) zoomChange else 1f
        val newScale = (current.scale * safeZoom).coerceIn(MIN_SCALE, MAX_SCALE)
        if (newScale <= MIN_SCALE + 0.01f) {
            return PhotoZoomState()
        }
        val scaleFactor = newScale / current.scale
        val centerX = viewportWidth / 2f
        val centerY = viewportHeight / 2f
        val rawX = (current.offsetX - (centroidX - centerX)) * scaleFactor + (centroidX - centerX) + panX
        val rawY = (current.offsetY - (centroidY - centerY)) * scaleFactor + (centroidY - centerY) + panY
        return clampOffset(newScale, rawX, rawY, viewportWidth, viewportHeight)
    }

    /**
     * Toggles between 1× and [DOUBLE_TAP_SCALE] centered around the tapped point.
     */
    fun toggleDoubleTap(
        current: PhotoZoomState,
        tapX: Float,
        tapY: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): PhotoZoomState {
        if (current.isZoomed) return PhotoZoomState()
        val centerX = viewportWidth / 2f
        val centerY = viewportHeight / 2f
        val rawX = (centerX - tapX) * (DOUBLE_TAP_SCALE - 1f)
        val rawY = (centerY - tapY) * (DOUBLE_TAP_SCALE - 1f)
        return clampOffset(DOUBLE_TAP_SCALE, rawX, rawY, viewportWidth, viewportHeight)
    }

    fun clampOffset(
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): PhotoZoomState {
        val clampedScale = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        if (clampedScale <= MIN_SCALE + 0.01f || viewportWidth <= 0f || viewportHeight <= 0f) {
            return PhotoZoomState(scale = clampedScale)
        }
        val maxOffsetX = ((viewportWidth * (clampedScale - 1f)) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((viewportHeight * (clampedScale - 1f)) / 2f).coerceAtLeast(0f)
        return PhotoZoomState(
            scale = clampedScale,
            offsetX = offsetX.coerceIn(-maxOffsetX, maxOffsetX),
            offsetY = offsetY.coerceIn(-maxOffsetY, maxOffsetY)
        )
    }
}
