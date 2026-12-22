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

    fun stripMetadata(jpegBytes: ByteArray): ByteArray {
        if (jpegBytes.size < 4 || jpegBytes[0] != 0xFF.toByte() || jpegBytes[1] != 0xD8.toByte()) {
            return jpegBytes
        }

        val out = ByteArrayOutputStream(jpegBytes.size)
        out.write(0xFF)
        out.write(0xD8) // SOI

        var i = 2
        while (i < jpegBytes.size) {
            if (jpegBytes[i] != 0xFF.toByte()) {
                out.write(jpegBytes, i, jpegBytes.size - i)
                break
            }
            // Skip fill 0xFF bytes
            var markerIdx = i + 1
            while (markerIdx < jpegBytes.size && jpegBytes[markerIdx] == 0xFF.toByte()) {
                markerIdx++
            }
            if (markerIdx >= jpegBytes.size) break
            val marker = jpegBytes[markerIdx].toInt() and 0xFF

            // SOS (0xDA) starts entropy-coded scan data through EOI — copy verbatim
            if (marker == 0xDA) {
                out.write(jpegBytes, i, jpegBytes.size - i)
                break
            }
            // Standalone markers with no payload length (EOI, RST0..RST7, TEM)
            if (marker == 0xD9 || marker == 0x01 || marker in 0xD0..0xD7) {
                out.write(0xFF)
                out.write(marker)
                i = markerIdx + 1
                if (marker == 0xD9) break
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
        }
        return out.toByteArray()
    }
}
