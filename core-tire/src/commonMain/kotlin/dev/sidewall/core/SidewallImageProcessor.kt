package dev.sidewall.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ImageDimensions(
    val width: Int,
    val height: Int
)

data class CropRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)

/**
 * Pure-Kotlin (KMP) image preprocessing tailored for low-contrast embossed black-on-black
 * bicycle tire rubber.
 *
 * Shared between Android (`Bitmap` wrapper) and iOS (`CGImage` / `CVPixelBuffer` wrapper)
 * so both platforms run identical tiled CLAHE + unsharp masking before OCR or VLM inference.
 */
object SidewallImageProcessor {

    const val MAX_ANALYSIS_EDGE_PX: Int = 1440
    const val MAX_ENHANCE_EDGE_PX: Int = 1280
    const val MAX_EXPORT_EDGE_PX: Int = 1600

    /** Power-of-two decode sample size so the longest edge stays at or above [maxEdgePx]. */
    fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        if (width <= 0 || height <= 0 || maxEdgePx <= 0) return 1
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxEdgePx) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    /** Target dimensions preserving aspect ratio so the longest edge is at most [maxEdgePx]. */
    fun computeScaledDimensions(
        width: Int,
        height: Int,
        maxEdgePx: Int = MAX_ANALYSIS_EDGE_PX
    ): ImageDimensions {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        require(maxEdgePx > 0) { "maxEdgePx must be positive" }
        val longest = max(width, height)
        if (longest <= maxEdgePx) return ImageDimensions(width, height)
        val scale = maxEdgePx.toFloat() / longest.toFloat()
        val w = (width * scale).roundToInt().coerceAtLeast(1)
        val h = (height * scale).roundToInt().coerceAtLeast(1)
        return ImageDimensions(w, h)
    }

    /** Central horizontal sidewall strip matching the camera viewfinder guide. */
    fun computeSidewallStripBounds(
        width: Int,
        height: Int,
        heightFraction: Float = 0.42f,
        minHeightPx: Int = 64
    ): CropRect {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        val floor = min(minHeightPx.coerceAtLeast(1), height)
        val stripHeight = (height * heightFraction).roundToInt().coerceIn(floor, height)
        val top = ((height - stripHeight) / 2).coerceAtLeast(0)
        return CropRect(x = 0, y = top, width = width, height = stripHeight)
    }

    /**
     * Produces high-contrast grayscale ARGB_8888 pixels (`0xFFRRGGBB`) using tiled CLAHE
     * (Contrast Limited Adaptive Histogram Equalization) followed by a 3×3 unsharp mask to pop
     * raised rubber letters.
     */
    fun enhanceEmbossedArgb(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        tilesX: Int = 8,
        tilesY: Int = 6,
        clipLimit: Float = 3.0f,
        unsharpAmount: Float = 0.85f
    ): IntArray {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        require(argbPixels.size == width * height) {
            "Expected ${width * height} pixels, got ${argbPixels.size}"
        }

        // 1. Convert ARGB to luminance [0..255]
        val luma = IntArray(width * height)
        for (i in argbPixels.indices) {
            val c = argbPixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            luma[i] = ((299 * r + 587 * g + 114 * b) / 1000).coerceIn(0, 255)
        }

        // 2. Build clipped CDF lookup table for each tile
        val gx = tilesX.coerceIn(2, 12)
        val gy = tilesY.coerceIn(2, 12)
        val tileW = max(1, (width + gx - 1) / gx)
        val tileH = max(1, (height + gy - 1) / gy)
        val luts = Array(gy) { Array(gx) { IntArray(256) } }

        for (ty in 0 until gy) {
            val y0 = ty * tileH
            val y1 = min(height, y0 + tileH)
            for (tx in 0 until gx) {
                val x0 = tx * tileW
                val x1 = min(width, x0 + tileW)
                val hist = IntArray(256)
                var count = 0
                for (y in y0 until y1) {
                    val row = y * width
                    for (x in x0 until x1) {
                        hist[luma[row + x]]++
                        count++
                    }
                }
                if (count == 0) continue

                val maxBin = max(1, (clipLimit * count / 256f).roundToInt())
                var excess = 0
                for (bin in 0..255) {
                    if (hist[bin] > maxBin) {
                        excess += hist[bin] - maxBin
                        hist[bin] = maxBin
                    }
                }
                val redist = excess / 256
                val rem = excess % 256
                for (bin in 0..255) {
                    hist[bin] += redist + if (bin < rem) 1 else 0
                }

                var cdf = 0
                var firstNonZero = -1
                val lut = luts[ty][tx]
                for (bin in 0..255) {
                    cdf += hist[bin]
                    if (cdf > 0 && firstNonZero == -1) firstNonZero = cdf
                    val denom = max(1, count - max(0, firstNonZero))
                    lut[bin] = (((cdf - max(0, firstNonZero)).coerceAtLeast(0) * 255f) / denom)
                        .roundToInt()
                        .coerceIn(0, 255)
                }
            }
        }

        // 3. Bilinear interpolation across neighboring tile LUTs
        val clahe = IntArray(width * height)
        for (y in 0 until height) {
            val fy = (y.toFloat() / tileH) - 0.5f
            val ty0 = fy.toInt().coerceIn(0, gy - 1)
            val ty1 = (ty0 + 1).coerceIn(0, gy - 1)
            val wy = (fy - ty0).coerceIn(0f, 1f)
            val row = y * width

            for (x in 0 until width) {
                val fx = (x.toFloat() / tileW) - 0.5f
                val tx0 = fx.toInt().coerceIn(0, gx - 1)
                val tx1 = (tx0 + 1).coerceIn(0, gx - 1)
                val wx = (fx - tx0).coerceIn(0f, 1f)

                val v = luma[row + x]
                val c00 = luts[ty0][tx0][v]
                val c10 = luts[ty0][tx1][v]
                val c01 = luts[ty1][tx0][v]
                val c11 = luts[ty1][tx1][v]

                val top = c00 + (c10 - c00) * wx
                val bot = c01 + (c11 - c01) * wx
                clahe[row + x] = (top + (bot - top) * wy).roundToInt().coerceIn(0, 255)
            }
        }

        // 4. 3x3 unsharp mask (boosts raised letter edges)
        val outPixels = IntArray(width * height)
        for (y in 0 until height) {
            val row = y * width
            val yUp = max(0, y - 1) * width
            val yDn = min(height - 1, y + 1) * width
            for (x in 0 until width) {
                val xL = max(0, x - 1)
                val xR = min(width - 1, x + 1)
                val center = clahe[row + x]
                val blur = (
                    clahe[yUp + xL] + clahe[yUp + x] + clahe[yUp + xR] +
                        clahe[row + xL] + center + clahe[row + xR] +
                        clahe[yDn + xL] + clahe[yDn + x] + clahe[yDn + xR]
                    ) / 9
                val sharpened = (center + unsharpAmount * (center - blur)).roundToInt().coerceIn(0, 255)
                outPixels[row + x] = (0xFF shl 24) or (sharpened shl 16) or (sharpened shl 8) or sharpened
            }
        }

        return outPixels
    }
}
