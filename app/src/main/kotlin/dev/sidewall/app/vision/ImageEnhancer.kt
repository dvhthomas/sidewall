package dev.sidewall.app.vision

import android.graphics.Bitmap
import androidx.core.graphics.scale
import dev.sidewall.core.SidewallImageProcessor

/**
 * Thin Android [Bitmap] adapter over the pure-Kotlin KMP [SidewallImageProcessor].
 * All tiled CLAHE, unsharp-mask, scaling, and strip-crop math lives in `:core-tire`
 * so Android and iPhone run identical preprocessing.
 */
object ImageEnhancer {

    /** Power-of-two decode sample size so the longest edge stays at or above [maxEdgePx]. */
    internal fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int =
        SidewallImageProcessor.computeInSampleSize(width, height, maxEdgePx)

    fun scaleDownForAnalysis(
        source: Bitmap,
        maxEdge: Int = SidewallImageProcessor.MAX_ANALYSIS_EDGE_PX
    ): Bitmap {
        val target = SidewallImageProcessor.computeScaledDimensions(source.width, source.height, maxEdge)
        if (target.width == source.width && target.height == source.height) return source
        return source.scale(target.width, target.height)
    }

    /**
     * Crops the central horizontal sidewall strip matching the camera viewfinder guide.
     */
    fun cropSidewallStrip(source: Bitmap, heightFraction: Float = 0.42f): Bitmap {
        val rect = SidewallImageProcessor.computeSidewallStripBounds(
            width = source.width,
            height = source.height,
            heightFraction = heightFraction
        )
        return Bitmap.createBitmap(source, rect.x, rect.y, rect.width, rect.height)
    }

    /**
     * Produces a high-contrast grayscale bitmap using tiled CLAHE (Contrast Limited Adaptive
     * Histogram Equalization) followed by a 3x3 unsharp mask to pop raised rubber letters.
     */
    fun enhanceEmbossedSidewall(
        source: Bitmap,
        tilesX: Int = 8,
        tilesY: Int = 6,
        clipLimit: Float = 3.0f
    ): Bitmap {
        val scaled = scaleDownForAnalysis(source, maxEdge = SidewallImageProcessor.MAX_ENHANCE_EDGE_PX)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val outPixels = SidewallImageProcessor.enhanceEmbossedArgb(
            argbPixels = pixels,
            width = w,
            height = h,
            tilesX = tilesX,
            tilesY = tilesY,
            clipLimit = clipLimit
        )
        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
