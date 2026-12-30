package dev.sidewall.core

/**
 * Pure-Kotlin (KMP) JPEG metadata stripper that removes EXIF/GPS/XMP (APP1), APP2–APP15,
 * COM segments, and any trailing payload after EOI (such as Motion Photos / Live Photo trailers)
 * while preserving JFIF (APP0), quantization/Huffman tables, SOF, and scan image data.
 *
 * Shared across Android and iOS as defense-in-depth before exporting any training sample.
 */
object JpegExifStripper {

    fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()

    fun stripMetadata(jpegBytes: ByteArray): ByteArray {
        if (!isJpeg(jpegBytes)) return jpegBytes

        val out = ByteBuffer(jpegBytes.size)
        out.writeByte(0xFF)
        out.writeByte(0xD8) // SOI

        var i = 2
        while (i < jpegBytes.size) {
            if (jpegBytes[i] != 0xFF.toByte()) break // garbage between segments: drop it
            var markerIdx = i + 1
            while (markerIdx < jpegBytes.size && jpegBytes[markerIdx] == 0xFF.toByte()) markerIdx++
            if (markerIdx >= jpegBytes.size) break
            val marker = jpegBytes[markerIdx].toInt() and 0xFF

            // EOI ends the image; anything after it (trailers, appended EXIF) is dropped.
            if (marker == 0xD9) {
                out.writeByte(0xFF)
                out.writeByte(0xD9)
                break
            }
            // Standalone markers with no payload length (RST0..RST7, TEM)
            if (marker == 0x01 || marker in 0xD0..0xD7) {
                out.writeByte(0xFF)
                out.writeByte(marker)
                i = markerIdx + 1
                continue
            }

            if (markerIdx + 2 >= jpegBytes.size) break
            val segLen = ((jpegBytes[markerIdx + 1].toInt() and 0xFF) shl 8) or
                (jpegBytes[markerIdx + 2].toInt() and 0xFF)
            if (segLen < 2 || markerIdx + 1 + segLen > jpegBytes.size) break

            val isMetadataSegment = (marker in 0xE1..0xEF) || marker == 0xFE // APP1..APP15, COM
            if (!isMetadataSegment) {
                out.writeByte(0xFF)
                out.writeByte(marker)
                out.writeSlice(jpegBytes, markerIdx + 1, segLen)
            }
            i = markerIdx + 1 + segLen

            if (marker == 0xDA) {
                // Entropy-coded data runs until the next real marker (not FF00 stuffing or RSTn).
                val scanEnd = findScanEnd(jpegBytes, i)
                out.writeSlice(jpegBytes, i, scanEnd - i)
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

    private class ByteBuffer(initialCapacity: Int) {
        private var buf = ByteArray(initialCapacity.coerceAtLeast(32))
        private var size = 0

        fun writeByte(value: Int) {
            ensureCapacity(size + 1)
            buf[size++] = value.toByte()
        }

        fun writeSlice(source: ByteArray, offset: Int, length: Int) {
            if (length <= 0) return
            ensureCapacity(size + length)
            source.copyInto(buf, destinationOffset = size, startIndex = offset, endIndex = offset + length)
            size += length
        }

        fun toByteArray(): ByteArray = buf.copyOf(size)

        private fun ensureCapacity(needed: Int) {
            if (needed <= buf.size) return
            var next = buf.size * 2
            while (next < needed) next *= 2
            buf = buf.copyOf(next)
        }
    }
}
