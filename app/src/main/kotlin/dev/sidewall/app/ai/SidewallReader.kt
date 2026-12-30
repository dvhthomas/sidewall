package dev.sidewall.app.ai

import android.graphics.Bitmap

enum class ReaderEngine(val label: String, val shortLabel: String) {
    AUTO("Auto (Best Local AI)", "Auto"),
    GEMINI_NANO("Gemini Nano (Pixel AICore)", "Gemini Nano"),
    LITERT_LM("LiteRT-LM (Local VLM)", "LiteRT-LM"),
    MLKIT_OCR("ML Kit OCR (Fast)", "OCR")
}

enum class EngineAvailability {
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    NEEDS_MODEL_FILE,
    UNAVAILABLE
}

data class EngineStatus(
    val engine: ReaderEngine,
    val availability: EngineAvailability,
    val detail: String
)

data class ReadResult(
    val rawText: String,
    val engineUsed: ReaderEngine,
    val latencyMs: Long,
    val diagnostics: String
)

/**
 * Pluggable local vision reader contract.
 * Implementations never make cloud calls — all inference runs strictly on-device.
 */
interface SidewallReader {
    val engine: ReaderEngine
    suspend fun status(): EngineStatus
    suspend fun read(rawBitmap: Bitmap, enhancedBitmap: Bitmap): ReadResult
    fun close() {}
}

/** Optional capability: a cheap single-pass read of a small strip, used only for the live viewfinder hint. */
interface QuickTextReader {
    suspend fun quickReadStrip(stripBitmap: Bitmap): String
}

/** Optional capability: on-device multimodal VLM that can suggest valve type from a close-up photo. */
interface ValveClassifier {
    suspend fun classifyValve(bitmap: Bitmap): dev.sidewall.core.ValveClassificationResult
}

object SidewallPrompts {
    const val TRANSCRIBE_SIDEWALL: String = dev.sidewall.core.SidewallPrompts.TRANSCRIBE_SIDEWALL
}
