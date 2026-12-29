package dev.sidewall.app.vision

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Image preprocessing tailored for low-contrast embossed black-on-black bicycle tire rubber.
 *
 * Embossed lettering has almost zero color contrast — only subtle local luminance gradients
 * cast by raking light. Local adaptive contrast (tiled CLAHE) + unsharp masking amplifies
 * those micro-shadows before OCR or on-device VLM inference.
 */
object ImageEnhancer {

    /** Power-of-two decode sample size so the longest edge stays at or above [maxEdgePx]. */
    internal fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / 2 >= maxEdgePx) {
            sample *= 2
            longest /= 2
        }
        return sample
    }


    private const val MAX_ANALYSIS_EDGE_PX = 1440

    fun scaleDownForAnalysis(source: Bitmap, maxEdge: Int = MAX_ANALYSIS_EDGE_PX): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxEdge) return source
        val scale = maxEdge.toFloat() / longest.toFloat()
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        return source.scale(w, h)
    }

    /**
     * Crops the central horizontal sidewall strip matching the camera viewfinder guide.
     */
    fun cropSidewallStrip(source: Bitmap, heightFraction: Float = 0.42f): Bitmap {
        val stripHeight = (source.height * heightFraction).roundToInt().coerceIn(64, source.height)
        val top = ((source.height - stripHeight) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, 0, top, source.width, stripHeight)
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
        val scaled = scaleDownForAnalysis(source, maxEdge = 1280)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        // 1. Convert to luminance [0..255]
        val luma = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            luma[i] = ((299 * r + 587 * g + 114 * b) / 1000).coerceIn(0, 255)
        }

        // 2. Build clipped CDF lookup table for each tile
        val gx = tilesX.coerceIn(2, 12)
        val gy = tilesY.coerceIn(2, 12)
        val tileW = max(1, (w + gx - 1) / gx)
        val tileH = max(1, (h + gy - 1) / gy)
        val luts = Array(gy) { Array(gx) { IntArray(256) } }

        for (ty in 0 until gy) {
            val y0 = ty * tileH
            val y1 = min(h, y0 + tileH)
            for (tx in 0 until gx) {
                val x0 = tx * tileW
                val x1 = min(w, x0 + tileW)
                val hist = IntArray(256)
                var count = 0
                for (y in y0 until y1) {
                    val row = y * w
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
        val clahe = IntArray(w * h)
        for (y in 0 until h) {
            val fy = (y.toFloat() / tileH) - 0.5f
            val ty0 = fy.toInt().coerceIn(0, gy - 1)
            val ty1 = (ty0 + 1).coerceIn(0, gy - 1)
            val wy = (fy - ty0).coerceIn(0f, 1f)
            val row = y * w

            for (x in 0 until w) {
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

        // 4. Unsharp mask (boosts raised letter edges)
        val outPixels = IntArray(w * h)
        val amount = 0.85f
        for (y in 0 until h) {
            val row = y * w
            val yUp = max(0, y - 1) * w
            val yDn = min(h - 1, y + 1) * w
            for (x in 0 until w) {
                val xL = max(0, x - 1)
                val xR = min(w - 1, x + 1)
                val center = clahe[row + x]
                val blur = (
                    clahe[yUp + xL] + clahe[yUp + x] + clahe[yUp + xR] +
                        clahe[row + xL] + center + clahe[row + xR] +
                        clahe[yDn + xL] + clahe[yDn + x] + clahe[yDn + xR]
                    ) / 9
                val sharpened = (center + amount * (center - blur)).roundToInt().coerceIn(0, 255)
                outPixels[row + x] = Color.rgb(sharpened, sharpened, sharpened)
            }
        }

        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
