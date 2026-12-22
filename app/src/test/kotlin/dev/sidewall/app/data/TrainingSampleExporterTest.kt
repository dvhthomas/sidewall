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
        assertEquals(1, TrainingSampleExporter.computeInSampleSize(1200, 900, 1600))
        assertEquals(2, TrainingSampleExporter.computeInSampleSize(4000, 3000, 1600))
        assertEquals(4, TrainingSampleExporter.computeInSampleSize(8000, 6000, 1600))

        repeat(14) { i ->
            val f = File(exportDir, "old_$i.zip")
            f.writeText("x")
            f.setLastModified(1_000L * (i + 1))
        }
        TrainingSampleExporter.pruneOldExports(exportDir, maxFiles = 10)
        assertEquals(10, exportDir.listFiles()?.size)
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
}
