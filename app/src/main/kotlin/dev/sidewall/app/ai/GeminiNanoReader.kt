package dev.sidewall.app.ai

import android.graphics.Bitmap
import android.os.SystemClock
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Content
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device multimodal reader powered by Gemini Nano via Android AICore (Pixel 9 / 10 / 11+
 * and supported flagships). Passes BOTH the raw tire photo and the CLAHE contrast-enhanced
 * image in a single local multimodal prompt with zero bundled model size.
 */
class GeminiNanoReader : SidewallReader {

    override val engine: ReaderEngine = ReaderEngine.GEMINI_NANO

    private val clientLazy = lazy { Generation.getClient() }
    private val client get() = clientLazy.value
    private val closed = AtomicBoolean(false)

    override suspend fun status(): EngineStatus = withContext(Dispatchers.IO) {
        try {
            when (client.checkStatus()) {
                FeatureStatus.AVAILABLE -> EngineStatus(
                    engine = engine,
                    availability = EngineAvailability.AVAILABLE,
                    detail = "Ready on device via Pixel AICore"
                )
                FeatureStatus.DOWNLOADABLE -> EngineStatus(
                    engine = engine,
                    availability = EngineAvailability.DOWNLOADABLE,
                    detail = "Supported — tap to download Gemini Nano via AICore"
                )
                FeatureStatus.DOWNLOADING -> EngineStatus(
                    engine = engine,
                    availability = EngineAvailability.DOWNLOADING,
                    detail = "AICore is downloading Gemini Nano..."
                )
                else -> EngineStatus(
                    engine = engine,
                    availability = EngineAvailability.UNAVAILABLE,
                    detail = "AICore / Gemini Nano not available on this device"
                )
            }
        } catch (t: Throwable) {
            EngineStatus(
                engine = engine,
                availability = EngineAvailability.UNAVAILABLE,
                detail = "AICore unavailable: ${t.message ?: t.javaClass.simpleName}"
            )
        }
    }

    fun download(): Flow<String> = client.download().map { st ->
        when (st) {
            is DownloadStatus.DownloadStarted -> "Starting Gemini Nano download..."
            is DownloadStatus.DownloadProgress -> "Downloading Gemini Nano (${st.totalBytesDownloaded / (1024 * 1024)} MB)..."
            DownloadStatus.DownloadCompleted -> "Gemini Nano ready!"
            is DownloadStatus.DownloadFailed -> "Download failed: ${st.e.message}"
        }
    }

    override suspend fun read(rawBitmap: Bitmap, enhancedBitmap: Bitmap): ReadResult =
        withContext(Dispatchers.IO) {
            val start = SystemClock.elapsedRealtime()
            val content = Content.Builder()
                .addPart(ImagePart(rawBitmap))
                .addPart(ImagePart(enhancedBitmap))
                .addPart(TextPart(SidewallPrompts.TRANSCRIBE_SIDEWALL.trimIndent()))
                .build()
            val response = client.generateContent(
                generateContentRequest(content) {
                    temperature = 0.0f
                    topK = 1
                    maxOutputTokens = 160
                }
            )
            val elapsed = SystemClock.elapsedRealtime() - start
            val text = response.candidates.firstOrNull()?.text.orEmpty().trim()
            val sanitized = if (text.contains("NO_SIZE_VISIBLE", ignoreCase = true)) {
                text.replace("NO_SIZE_VISIBLE", "", ignoreCase = true).trim()
            } else {
                text
            }
            ReadResult(
                rawText = sanitized,
                engineUsed = engine,
                latencyMs = elapsed,
                diagnostics = "Gemini Nano multimodal (raw + CLAHE) in ${elapsed}ms"
            )
        }

    override fun close() {
        if (closed.compareAndSet(false, true) && clientLazy.isInitialized()) {
            runCatching { clientLazy.value.close() }
        }
    }
}
