package dev.sidewall.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import dev.sidewall.app.data.TrainingSampleExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Decodes a local image file off the Main thread with bounded power-of-2 [inSampleSize]
 * downsampling so Compose thumbnails and photo strips never block UI rendering or OOM.
 */
@Composable
fun rememberDecodedFileBitmap(file: File?, maxEdgePx: Int = 512): Bitmap? {
    val bmp by produceState<Bitmap?>(initialValue = null, key1 = file?.absolutePath, key2 = maxEdgePx) {
        value = if (file == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { decodeSampledFile(file, maxEdgePx) }.getOrNull()
            }
        }
    }
    return bmp
}

/**
 * Decodes a bundled asset image off the Main thread with bounded [inSampleSize] downsampling.
 */
@Composable
fun rememberDecodedAssetBitmap(assetPath: String, maxEdgePx: Int = 640): Bitmap? {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(initialValue = null, key1 = assetPath, key2 = maxEdgePx) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = TrainingSampleExporter.computeInSampleSize(
                        bounds.outWidth,
                        bounds.outHeight,
                        maxEdgePx
                    )
                }
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()
        }
    }
    return bmp
}

private fun decodeSampledFile(file: File, maxEdgePx: Int): Bitmap? {
    if (!file.isFile) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = TrainingSampleExporter.computeInSampleSize(
            bounds.outWidth,
            bounds.outHeight,
            maxEdgePx
        )
    }
    return BitmapFactory.decodeFile(file.absolutePath, opts)
}
