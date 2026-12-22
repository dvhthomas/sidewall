package dev.sidewall.app.data

import java.io.ByteArrayOutputStream

/**
 * Pure-JVM JPEG metadata stripper that removes EXIF/GPS/XMP (APP1), APP2–APP15, and COM
 * segments while preserving JFIF (APP0), quantization/Huffman tables, SOF, and scan image data.
 *
 * Used alongside Android Bitmap re-encoding in [TrainingSampleExporter] as defense-in-depth and
 * directly verified in JVM unit tests.
 */
object JpegExifStripper {

    fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()

    fun stripMetadata(jpegBytes: ByteArray): ByteArray {
        if (!isJpeg(jpegBytes)) return jpegBytes

        val out = ByteArrayOutputStream(jpegBytes.size)
        out.write(0xFF)
        out.write(0xD8) // SOI

        var i = 2
        while (i < jpegBytes.size) {
            if (jpegBytes[i] != 0xFF.toByte()) break // garbage between segments: drop it
            var markerIdx = i + 1
            while (markerIdx < jpegBytes.size && jpegBytes[markerIdx] == 0xFF.toByte()) markerIdx++
            if (markerIdx >= jpegBytes.size) break
            val marker = jpegBytes[markerIdx].toInt() and 0xFF

            // EOI ends the image; anything after it (trailers, appended EXIF) is dropped.
            if (marker == 0xD9) {
                out.write(0xFF)
                out.write(0xD9)
                break
            }
            // Standalone markers with no payload length (RST0..RST7, TEM)
            if (marker == 0x01 || marker in 0xD0..0xD7) {
                out.write(0xFF)
                out.write(marker)
                i = markerIdx + 1
                continue
            }

            if (markerIdx + 2 >= jpegBytes.size) break
            val segLen = ((jpegBytes[markerIdx + 1].toInt() and 0xFF) shl 8) or
                (jpegBytes[markerIdx + 2].toInt() and 0xFF)
            if (segLen < 2 || markerIdx + 1 + segLen > jpegBytes.size) break

            val isMetadataSegment = (marker in 0xE1..0xEF) || marker == 0xFE // APP1..APP15, COM
            if (!isMetadataSegment) {
                out.write(0xFF)
                out.write(marker)
                out.write(jpegBytes, markerIdx + 1, segLen)
            }
            i = markerIdx + 1 + segLen

            if (marker == 0xDA) {
                // Entropy-coded data runs until the next real marker (not FF00 stuffing or RSTn).
                val scanEnd = findScanEnd(jpegBytes, i)
                out.write(jpegBytes, i, scanEnd - i)
                i = scanEnd
            }
        }
        return out.toByteArray()
    }

    private fun findScanEnd(bytes: ByteArray, start: Int): Int {
        var j = start
        while (j < bytes.size - 1) {
            if (bytes[j] == 0xFF.toByte()) {
                val next = bytes[j + 1].toInt() and 0xFF
                val isData = next == 0x00 || next in 0xD0..0xD7
                if (!isData && next != 0xFF) return j
            }
            j++
        }
        return bytes.size
    }
}
