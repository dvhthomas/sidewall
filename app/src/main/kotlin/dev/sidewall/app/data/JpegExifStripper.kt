package dev.sidewall.app.data

import dev.sidewall.core.JpegExifStripper as CoreJpegExifStripper

/**
 * Compatibility delegate to the pure-Kotlin KMP [dev.sidewall.core.JpegExifStripper].
 */
object JpegExifStripper {
    fun isJpeg(bytes: ByteArray): Boolean = CoreJpegExifStripper.isJpeg(bytes)
    fun stripMetadata(jpegBytes: ByteArray): ByteArray = CoreJpegExifStripper.stripMetadata(jpegBytes)
}
