package dev.sidewall.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local multimodal VLM reader powered by LiteRT-LM (e.g., Gemma 4 E2B or Gemma 3n `.litertlm`).
 *
 * Lifecycle rules per LiteRT-LM guidance:
 * - One single-thread executor owns Engine initialization, inference, and closing.
 * - Model files stay outside the APK in app storage (`filesDir/models/` `.litertlm` files).
 * - Engine is stored only after initialize() succeeds and closed at most once.
 */
class LiteRtLmReader(private val appContext: Context) : SidewallReader, ValveClassifier {

    override val engine: ReaderEngine = ReaderEngine.LITERT_LM

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "litert-lm-owner").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()

    @Volatile
    private var loadedEngine: Engine? = null

    @Volatile
    private var loadedPath: String? = null

    private val closed = AtomicBoolean(false)

    fun modelsDir(): File = File(appContext.filesDir, "models").apply { mkdirs() }

    fun findLocalModelFile(): File? {
        return modelsDir()
            .listFiles { f -> f.isFile && f.name.endsWith(".litertlm", ignoreCase = true) }
            ?.maxByOrNull { it.lastModified() }
    }

    override suspend fun status(): EngineStatus = withContext(dispatcher) {
        val file = findLocalModelFile()
        if (file == null) {
            EngineStatus(
                engine = engine,
                availability = EngineAvailability.NEEDS_MODEL_FILE,
                detail = "Import a multimodal .litertlm file (e.g. Gemma 4 E2B or Gemma 3n) to enable"
            )
        } else {
            val mb = file.length() / (1024 * 1024)
            EngineStatus(
                engine = engine,
                availability = EngineAvailability.AVAILABLE,
                detail = "Ready: ${file.name} (${mb} MB)"
            )
        }
    }

    override suspend fun read(rawBitmap: Bitmap, enhancedBitmap: Bitmap): ReadResult =
        withContext(dispatcher) {
            val modelFile = findLocalModelFile()
                ?: error("No .litertlm model file found in ${modelsDir().absolutePath}")

            val start = SystemClock.elapsedRealtime()
            val eng = ensureEngineLoaded(modelFile)

            val rawPng = bitmapToPngBytes(rawBitmap)
            val enhancedPng = bitmapToPngBytes(enhancedBitmap)

            val conversationConfig = ConversationConfig(
                samplerConfig = SamplerConfig(topK = 1, topP = 0.95, temperature = 0.0)
            )

            val reply = eng.createConversation(conversationConfig).use { conversation ->
                conversation.sendMessage(
                    Contents.of(
                        Content.ImageBytes(rawPng),
                        Content.ImageBytes(enhancedPng),
                        Content.Text(SidewallPrompts.TRANSCRIBE_SIDEWALL.trimIndent())
                    )
                ).toString()
            }

            val elapsed = SystemClock.elapsedRealtime() - start
            val sanitized = dev.sidewall.core.SidewallPrompts.sanitizeModelOutput(reply)
            ReadResult(
                rawText = sanitized,
                engineUsed = engine,
                latencyMs = elapsed,
                diagnostics = "LiteRT-LM (${modelFile.name}) in ${elapsed}ms"
            )
        }

    override suspend fun classifyValve(bitmap: Bitmap): dev.sidewall.core.ValveClassificationResult =
        withContext(dispatcher) {
            val modelFile = findLocalModelFile()
                ?: error("No .litertlm model file found in ${modelsDir().absolutePath}")
            val eng = ensureEngineLoaded(modelFile)
            val png = bitmapToPngBytes(bitmap)
            val conversationConfig = ConversationConfig(
                samplerConfig = SamplerConfig(topK = 1, topP = 0.95, temperature = 0.0)
            )
            val reply = eng.createConversation(conversationConfig).use { conversation ->
                conversation.sendMessage(
                    Contents.of(
                        Content.ImageBytes(png),
                        Content.Text(dev.sidewall.core.ValveClassificationParser.CLASSIFY_VALVE_PROMPT.trimIndent())
                    )
                ).toString()
            }
            dev.sidewall.core.ValveClassificationParser.parse(reply)
        }

    private fun ensureEngineLoaded(modelFile: File): Engine {
        val existing = loadedEngine
        if (existing != null && loadedPath == modelFile.absolutePath) {
            return existing
        }
        releaseLoadedEngine()

        // Prefer GPU decoder + CPU vision encoder (most compatible across Pixel & Snapdragon),
        // falling back cleanly to pure CPU if GPU initialization fails on a device.
        val cacheDir = appContext.cacheDir.absolutePath
        val newEngine = try {
            val gpuConfig = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = Backend.GPU(),
                visionBackend = Backend.CPU(),
                cacheDir = cacheDir
            )
            val gpuEngine = Engine(gpuConfig)
            try {
                gpuEngine.also { it.initialize() }
            } catch (t: Throwable) {
                runCatching { gpuEngine.close() }
                throw t
            }
        } catch (_: Throwable) {
            val cpuConfig = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = Backend.CPU(),
                visionBackend = Backend.CPU(),
                cacheDir = cacheDir
            )
            Engine(cpuConfig).also { it.initialize() }
        }

        loadedEngine = newEngine
        loadedPath = modelFile.absolutePath
        return newEngine
    }

    /** Releases the loaded model so its file can be safely replaced (e.g. on re-import). */
    suspend fun unload() {
        if (closed.get()) return
        withContext(dispatcher) { releaseLoadedEngine() }
    }

    private fun releaseLoadedEngine() {
        val prev = loadedEngine
        loadedEngine = null
        loadedPath = null
        if (prev != null) {
            runCatching { prev.close() }
        }
    }

    private fun bitmapToPngBytes(bitmap: Bitmap): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return baos.toByteArray()
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            executor.execute {
                releaseLoadedEngine()
            }
            executor.shutdown()
        }
    }
}
