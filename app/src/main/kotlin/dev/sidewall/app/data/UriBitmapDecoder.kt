package dev.sidewall.app.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import dev.sidewall.app.vision.ImageEnhancer

/** Safe readers for untrusted content URIs (gallery photos, imported files). */
object UriBitmapDecoder {
    private const val MAX_EDGE_PX = 1600

    /**
     * Two-pass bounded decode: reads EXIF orientation, then computes a power-of-2 sample size before
     * allocating pixel memory, preventing OOM / decompression-bomb crashes on crafted images.
     */
    fun decodeOriented(resolver: ContentResolver, uri: Uri): Bitmap? {
        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = ImageEnhancer.computeInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                maxEdgePx = MAX_EDGE_PX
            )
        }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return raw
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }

    fun declaredSizeBytes(resolver: ContentResolver, uri: Uri): Long? =
        runCatching {
            val cursor = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null) ?: return@runCatching null
            try {
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
            } finally {
                cursor.close()
            }
        }.getOrNull()
}
