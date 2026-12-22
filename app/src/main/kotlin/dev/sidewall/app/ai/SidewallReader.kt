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

object SidewallPrompts {
    const val TRANSCRIBE_SIDEWALL = """
You are reading a close-up photo of a bicycle tire sidewall or wheel rim.
You are given the original photo and a contrast-enhanced version to help read faint raised black-on-black molded rubber lettering.

Task: Transcribe ONLY the exact size markings, rim stamps, and tire pressure markings literally visible in the photo.
Look specifically for:
- ETRTO / ISO tire numbers like "28-622", "47-559", "52-559", "40-635", "37-590"
- French sizes like "700x28C", "700x35C", "650x38B", "650B", "700x38B", or non-standard forms like "700c 28mm", "650B 47"
- Imperial or slang sizes like "26 x 1.90", "26 x 2.00", "26 x 1 3/8", "27 x 1 1/4", "28 x 1 1/2", "29er 2.25", "27.5 x 2.25", "28\"x33"
- Wheel rim stamps if tire text is absent: e.g. "622x19C", "ETRTO 559-21", "584x25"
- Pressure like "45-70 PSI", "3.0-5.0 BAR", "29 PSI"

Rules:
1. Output ONLY the literal markings you actually see (even if partially worn or non-standard), separated by newlines.
2. Do NOT guess, convert, explain, or invent a size if no tire or rim size is visible.
3. If no tire or rim size marking is visible in the photo, output: NO_SIZE_VISIBLE (plus any pressure marking if visible).
"""
}
