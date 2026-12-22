package dev.sidewall.app.ai

import android.graphics.Bitmap
import android.os.SystemClock
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dev.sidewall.app.vision.ImageEnhancer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Instant, zero-download bundled on-device OCR reader using ML Kit Text Recognition v2.
 *
 * Runs multiple targeted passes (raw image + CLAHE contrast-enhanced image + center sidewall strip)
 * and merges all distinct lines so our deterministic SidewallParser sees every candidate marking.
 */
class MlKitOcrReader : SidewallReader {

    override val engine: ReaderEngine = ReaderEngine.MLKIT_OCR

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun status(): EngineStatus = EngineStatus(
        engine = engine,
        availability = EngineAvailability.AVAILABLE,
        detail = "Always ready (bundled on-device OCR)"
    )

    override suspend fun read(rawBitmap: Bitmap, enhancedBitmap: Bitmap): ReadResult =
        withContext(Dispatchers.IO) {
            val start = SystemClock.elapsedRealtime()
            val lines = LinkedHashSet<String>()

            // Pass 1: Original image
            runPass(rawBitmap, lines)
            // Pass 2: CLAHE + unsharp mask contrast-enhanced image (helps embossed rubber)
            runPass(enhancedBitmap, lines)
            // Pass 3: Tightened center strip of enhanced image (reduces background clutter)
            val strip = ImageEnhancer.cropSidewallStrip(enhancedBitmap, heightFraction = 0.55f)
            runPass(strip, lines)

            val elapsed = SystemClock.elapsedRealtime() - start
            ReadResult(
                rawText = lines.joinToString("\n"),
                engineUsed = engine,
                latencyMs = elapsed,
                diagnostics = "ML Kit OCR (3-pass raw + CLAHE + strip) in ${elapsed}ms, ${lines.size} lines"
            )
        }

    private suspend fun runPass(bitmap: Bitmap, out: MutableSet<String>) {
        val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val cleaned = line.text.trim()
                if (cleaned.isNotEmpty()) {
                    out += cleaned
                }
            }
        }
    }

    override fun close() {
        runCatching { recognizer.close() }
    }
}
