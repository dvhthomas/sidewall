package dev.sidewall.app.data

import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.TrainingSampleSidecar
import dev.sidewall.core.ValveType
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingSampleExporterTest {

    private lateinit var exportDir: File

    @BeforeTest
    fun setUp() {
        exportDir = Files.createTempDirectory("sidewall-export-test").toFile()
    }

    @AfterTest
    fun tearDown() {
        exportDir.deleteRecursively()
    }

    @Test
    fun `strips EXIF APP1 and GPS metadata segments while preserving JPEG image scan data`() {
        val jpegWithGps = buildSyntheticJpegWithExifAndComment(
            exifPayload = "Exif\u0000\u0000GPS_LAT=37.7749,LON=-122.4194,CAM_SERIAL=PIXEL9PRO",
            commentPayload = "PRIVATE_OWNER_NOTE"
        )
        val rawStr = jpegWithGps.toString(Charsets.ISO_8859_1)
        assertTrue(rawStr.contains("37.7749"))
        assertTrue(rawStr.contains("PRIVATE_OWNER_NOTE"))

        val sidecar = TrainingSampleSidecar(
            photoKind = BikePhotoKind.SIDEWALL,
            etrtoCode = "37-622",
            bsdMm = 622,
            widthConfirmed = true,
            rawText = "37-622 700x35C",
            valveType = ValveType.PRESTA,
            exportedAtEpochMs = 1_700_000_000_000L
        )

        val zipFile = TrainingSampleExporter.writeSampleArchive(exportDir, jpegWithGps, sidecar)
        assertTrue(zipFile.isFile)

        ZipFile(zipFile).use { zip ->
            val imgEntry = assertNotNull(zip.getEntry("sample.jpg"))
            val labelEntry = assertNotNull(zip.getEntry("label.json"))

            val exportedImg = zip.getInputStream(imgEntry).readBytes()
            val exportedStr = exportedImg.toString(Charsets.ISO_8859_1)
            // SOI & EOI preserved, JFIF preserved, EXIF/GPS/COM completely stripped
            assertEquals(0xFF.toByte(), exportedImg[0])
            assertEquals(0xD8.toByte(), exportedImg[1])
            assertTrue(exportedStr.contains("JFIF"))
            assertFalse(exportedStr.contains("Exif"), "EXIF APP1 marker survived export")
            assertFalse(exportedStr.contains("37.7749"), "GPS coordinates survived export")
            assertFalse(exportedStr.contains("PIXEL9PRO"), "Camera serial survived export")
            assertFalse(exportedStr.contains("PRIVATE_OWNER_NOTE"), "JPEG COM metadata survived export")

            val labelJson = zip.getInputStream(labelEntry).bufferedReader().readText()
            val decoded = Json.decodeFromString(TrainingSampleSidecar.serializer(), labelJson)
            assertEquals("37-622", decoded.etrtoCode)
            assertEquals(622, decoded.bsdMm)
            assertEquals(BikePhotoKind.SIDEWALL, decoded.photoKind)
            assertNull(decoded.bikeLabel)
        }
    }

    @Test
    fun `computes safe power-of-two inSampleSize and prunes stale exports`() {
        assertEquals(1, dev.sidewall.app.vision.ImageEnhancer.computeInSampleSize(1200, 900, 1600))
        assertEquals(2, dev.sidewall.app.vision.ImageEnhancer.computeInSampleSize(4000, 3000, 1600))
        assertEquals(4, dev.sidewall.app.vision.ImageEnhancer.computeInSampleSize(8000, 6000, 1600))

        repeat(14) { i ->
            val f = File(exportDir, "old_$i.zip")
            f.writeText("x")
            f.setLastModified(1_000L * (i + 1))
        }
        TrainingSampleExporter.pruneOldExports(exportDir, maxFiles = 10)
        assertEquals(10, exportDir.listFiles()?.size)
    }

    @Test
    fun `strips trailing Motion Photo bytes after EOI and inter-scan metadata in progressive JPEGs`() {
        val out = ByteArrayOutputStream()
        // SOI + APP0
        out.write(0xFF); out.write(0xD8)
        writeSegment(out, 0xE0, "JFIF\u0000\u0001\u0001\u0000\u0000\u0001\u0000\u0001\u0000\u0000".toByteArray(Charsets.ISO_8859_1))
        // Scan 1 (SOS header length = 8, entropy data containing stuffed FF 00 and restart marker FF D0)
        out.write(0xFF); out.write(0xDA)
        out.write(byteArrayOf(0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00))
        out.write(byteArrayOf(0x11, 0xFF.toByte(), 0x00, 0x22, 0xFF.toByte(), 0xD0.toByte(), 0x33))
        // Inter-scan COM + APP1 metadata (must be stripped!)
        writeSegment(out, 0xFE, "INTER_SCAN_SECRET".toByteArray(Charsets.ISO_8859_1))
        writeSegment(out, 0xE1, "Exif\u0000\u0000INTER_SCAN_GPS".toByteArray(Charsets.ISO_8859_1))
        // Scan 2 + EOI
        out.write(0xFF); out.write(0xDA)
        out.write(byteArrayOf(0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00, 0x44, 0x55))
        out.write(0xFF); out.write(0xD9)
        // Trailing Motion Photo / Ultra HDR bytes appended AFTER EOI (must be stripped!)
        out.write("MOTION_PHOTO_TRAILER_SECRET_MP4".toByteArray(Charsets.ISO_8859_1))

        val stripped = JpegExifStripper.stripMetadata(out.toByteArray())
        val text = stripped.toString(Charsets.ISO_8859_1)
        assertTrue(JpegExifStripper.isJpeg(stripped))
        assertEquals(0xFF.toByte(), stripped[stripped.size - 2])
        assertEquals(0xD9.toByte(), stripped[stripped.size - 1])
        assertTrue(text.contains("JFIF"))
        assertFalse(text.contains("INTER_SCAN_SECRET"), "Inter-scan COM survived")
        assertFalse(text.contains("INTER_SCAN_GPS"), "Inter-scan APP1 survived")
        assertFalse(text.contains("MOTION_PHOTO_TRAILER_SECRET_MP4"), "Trailing EOI payload survived")
    }

    @Test
    fun `rejects non-JPEG bytes in writeSampleArchive`() {
        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val sidecar = TrainingSampleSidecar(
            photoKind = BikePhotoKind.SIDEWALL,
            etrtoCode = "28-622",
            bsdMm = 622,
            widthConfirmed = true,
            rawText = "28-622",
            valveType = ValveType.PRESTA,
            exportedAtEpochMs = 1_700_000_000_000L
        )
        var threw = false
        try {
            TrainingSampleExporter.writeSampleArchive(exportDir, fakePng, sidecar)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw, "writeSampleArchive must reject non-JPEG payloads")
    }

    @Test
    fun `strips real EXIF APP1 from canonical Vittoria fixture JPEG`() {
        val candidates = listOf(
            File("src/main/assets/samples/easy_vittoria_700x23c.jpg"),
            File("app/src/main/assets/samples/easy_vittoria_700x23c.jpg")
        )
        val fixture = candidates.firstOrNull { it.isFile }
        assertNotNull(fixture, "Expected canonical fixture easy_vittoria_700x23c.jpg to exist")
        val raw = fixture.readBytes()
        val stripped = JpegExifStripper.stripMetadata(raw)
        assertTrue(JpegExifStripper.isJpeg(stripped))
        assertEquals(0xFF.toByte(), stripped[stripped.size - 2])
        assertEquals(0xD9.toByte(), stripped[stripped.size - 1])
        assertFalse(stripped.toString(Charsets.ISO_8859_1).contains("Exif"), "Real EXIF header survived")
    }

    private fun buildSyntheticJpegWithExifAndComment(exifPayload: String, commentPayload: String): ByteArray {
        val out = ByteArrayOutputStream()
        // SOI
        out.write(0xFF); out.write(0xD8)
        // APP0 JFIF (must be kept)
        val jfif = "JFIF\u0000\u0001\u0001\u0000\u0000\u0001\u0000\u0001\u0000\u0000".toByteArray(Charsets.ISO_8859_1)
        writeSegment(out, 0xE0, jfif)
        // APP1 EXIF + GPS (must be stripped)
        writeSegment(out, 0xE1, exifPayload.toByteArray(Charsets.ISO_8859_1))
        // COM comment (must be stripped)
        writeSegment(out, 0xFE, commentPayload.toByteArray(Charsets.ISO_8859_1))
        // SOS + dummy scan data + EOI (must be kept)
        out.write(0xFF); out.write(0xDA)
        out.write(byteArrayOf(0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00, 0x11, 0x22))
        out.write(0xFF); out.write(0xD9)
        return out.toByteArray()
    }

    private fun writeSegment(out: ByteArrayOutputStream, marker: Int, payload: ByteArray) {
        val len = payload.size + 2
        out.write(0xFF); out.write(marker)
        out.write((len shr 8) and 0xFF); out.write(len and 0xFF)
        out.write(payload)
    }

    @Test
    fun `clearExports removes every cached export`() {
        val dir = kotlin.io.path.createTempDirectory("exports").toFile()
        File(dir, "a.zip").writeText("x")
        File(dir, "b.zip").writeText("y")
        TrainingSampleExporter.clearExports(dir)
        assertTrue(dir.listFiles().orEmpty().isEmpty())
        dir.deleteRecursively()
    }
}
