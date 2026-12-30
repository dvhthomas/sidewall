package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SidewallImageProcessorAndExifTest {

    @Test
    fun `computes power-of-two sample sizes and aspect-preserving dimensions`() {
        assertEquals(1, SidewallImageProcessor.computeInSampleSize(1200, 900, 1600))
        assertEquals(2, SidewallImageProcessor.computeInSampleSize(4000, 3000, 1600))
        assertEquals(4, SidewallImageProcessor.computeInSampleSize(8000, 6000, 1600))
        assertEquals(1, SidewallImageProcessor.computeInSampleSize(0, 100, 1600))

        assertEquals(ImageDimensions(800, 600), SidewallImageProcessor.computeScaledDimensions(800, 600, 1440))
        assertEquals(ImageDimensions(1440, 1080), SidewallImageProcessor.computeScaledDimensions(4000, 3000, 1440))
        assertEquals(ImageDimensions(720, 1440), SidewallImageProcessor.computeScaledDimensions(1500, 3000, 1440))
    }

    @Test
    fun `computes centered sidewall strip bounds`() {
        val rect = SidewallImageProcessor.computeSidewallStripBounds(width = 1000, height = 1000, heightFraction = 0.42f)
        assertEquals(CropRect(x = 0, y = 290, width = 1000, height = 420), rect)

        val tiny = SidewallImageProcessor.computeSidewallStripBounds(width = 100, height = 40, heightFraction = 0.42f)
        assertEquals(CropRect(x = 0, y = 0, width = 100, height = 40), tiny)
    }

    @Test
    fun `enhances low-contrast embossed ARGB pixels into high-contrast grayscale`() {
        val w = 32
        val h = 24
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            // Subtle dark-gray embossed band (values 28..42)
            val v = if (x in 10..20 && y in 8..15) 42 else 28
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val enhanced = SidewallImageProcessor.enhanceEmbossedArgb(pixels, w, h, tilesX = 4, tilesY = 3)
        assertEquals(pixels.size, enhanced.size)

        var minLuma = 255
        var maxLuma = 0
        for (px in enhanced) {
            val a = (px ushr 24) and 0xFF
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            assertEquals(0xFF, a)
            assertEquals(r, g)
            assertEquals(g, b)
            if (r < minLuma) minLuma = r
            if (r > maxLuma) maxLuma = r
        }
        assertTrue(maxLuma - minLuma > 100, "Expected CLAHE + unsharp mask to amplify contrast, got range $minLuma..$maxLuma")
    }

    @Test
    fun `rejects invalid image dimensions or pixel array lengths`() {
        assertFailsWith<IllegalArgumentException> {
            SidewallImageProcessor.enhanceEmbossedArgb(IntArray(4), width = 3, height = 2)
        }
        assertFailsWith<IllegalArgumentException> {
            SidewallImageProcessor.computeScaledDimensions(0, 100)
        }
    }

    @Test
    fun `strips EXIF APP1 COM inter-scan metadata and post-EOI trailers in pure KMP`() {
        val bytes = mutableListOf<Byte>()
        fun addU8(v: Int) { bytes += v.toByte() }
        fun addAscii(s: String) { for (ch in s) bytes += ch.code.toByte() }
        fun addSegment(marker: Int, payload: String) {
            val len = payload.length + 2
            addU8(0xFF); addU8(marker)
            addU8((len shr 8) and 0xFF); addU8(len and 0xFF)
            addAscii(payload)
        }

        // SOI + JFIF APP0 (preserved)
        addU8(0xFF); addU8(0xD8)
        addSegment(0xE0, "JFIF\u0000\u0001\u0001\u0000\u0000\u0001\u0000\u0001\u0000\u0000")
        // APP1 EXIF + GPS (stripped)
        addSegment(0xE1, "Exif\u0000\u0000GPS_LAT=37.7749")
        // COM comment (stripped)
        addSegment(0xFE, "SECRET_COMMENT")
        // Standalone restart marker
        addU8(0xFF); addU8(0xD0)
        // Scan + stuffed FF 00 + EOI
        addU8(0xFF); addU8(0xDA)
        byteArrayOf(0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00).forEach { bytes += it }
        byteArrayOf(0x11, 0xFF.toByte(), 0x00, 0x22).forEach { bytes += it }
        // Inter-scan APP1 (stripped)
        addSegment(0xE1, "INTER_SCAN_GPS")
        addU8(0xFF); addU8(0xD9)
        // Trailing Motion Photo / Live Photo bytes (stripped)
        addAscii("LIVE_PHOTO_TRAILER")

        val raw = bytes.toByteArray()
        assertTrue(JpegExifStripper.isJpeg(raw))
        val stripped = JpegExifStripper.stripMetadata(raw)
        val ascii = stripped.map { (it.toInt() and 0xFF).toChar() }.joinToString("")

        assertTrue(JpegExifStripper.isJpeg(stripped))
        assertEquals(0xFF.toByte(), stripped[stripped.size - 2])
        assertEquals(0xD9.toByte(), stripped[stripped.size - 1])
        assertTrue(ascii.contains("JFIF"))
        assertFalse(ascii.contains("GPS_LAT"))
        assertFalse(ascii.contains("SECRET_COMMENT"))
        assertFalse(ascii.contains("INTER_SCAN_GPS"))
        assertFalse(ascii.contains("LIVE_PHOTO_TRAILER"))

        // Non-JPEG bytes pass through unchanged and report isJpeg == false
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        assertFalse(JpegExifStripper.isJpeg(png))
        assertTrue(png.contentEquals(JpegExifStripper.stripMetadata(png)))
    }
}
