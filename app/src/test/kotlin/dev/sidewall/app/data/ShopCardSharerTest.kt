package dev.sidewall.app.data

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.SidewallParser
import dev.sidewall.core.ValveType
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShopCardSharerTest {

    private lateinit var exportDir: File

    @Before
    fun setUp() {
        exportDir = Files.createTempDirectory("sidewall-card-share-test").toFile()
    }

    @After
    fun tearDown() {
        exportDir.deleteRecursively()
    }

    @Test
    fun `writeCardPng renders valid bounded PNG, sanitizes filename, and prunes old exports`() {
        val analysis = SidewallParser.analyze("26 x 1 3/8 (37-590) 50-70 PSI")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            bikeName = "../Evil/../../Bike Name!! " + "A".repeat(200),
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        // Seed 12 old files so pruning runs
        repeat(12) { idx ->
            File(exportDir, "old_$idx.png").apply {
                writeBytes(byteArrayOf(1, 2, 3))
                setLastModified(1_000L + idx)
            }
        }

        val bitmap = ShopCardSharer.renderCardBitmap(card)
        try {
            assertEquals(1080, bitmap.width)
            assertTrue(bitmap.height in 860..4096, "Unexpected height ${bitmap.height}")
        } finally {
            bitmap.recycle()
        }

        val pngFile = ShopCardSharer.writeCardPng(exportDir, card, nowEpochMs = 1_700_000_000_000L)
        assertTrue(pngFile.isFile)
        assertEquals(exportDir.canonicalFile, pngFile.parentFile?.canonicalFile)
        assertTrue(pngFile.name.startsWith("sidewall_card_"))
        assertTrue(pngFile.name.endsWith(".png"))
        assertTrue(!pngFile.name.contains(".."))

        val bytes = pngFile.readBytes()
        assertTrue(bytes.size > 100)
        // PNG magic bytes: 89 50 4E 47
        assertEquals(0x89.toByte(), bytes[0])
        assertEquals(0x50.toByte(), bytes[1])
        assertEquals(0x4E.toByte(), bytes[2])
        assertEquals(0x47.toByte(), bytes[3])

        // Old exports pruned down to maxFiles + 1 newly written file
        val remaining = exportDir.listFiles().orEmpty()
        assertTrue(remaining.size <= 11, "Expected <= 11 files after pruning, got ${remaining.size}")
    }

    @Test
    fun `buildShareIntent creates ACTION_SEND image_png intent with FileProvider URI, ClipData, and copyable text`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val analysis = SidewallParser.analyze("35-622 700x35C 50-85 PSI")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            bikeName = "Green Townie",
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        val intent = ShopCardSharer.buildShareIntent(
            context = context,
            card = card,
            shoppingUrl = "https://www.google.com/search?tbm=shop&q=700x28-38c"
        )

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        assertNotNull(intent.clipData)
        val extraText = assertNotNull(intent.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(extraText.contains("Green Townie"))
        assertTrue(extraText.contains("28 × 1.4\""))
        assertTrue(extraText.contains("Presta (SV)"))
        assertTrue(extraText.contains("https://www.google.com/search?tbm=shop"))
    }
}
