package dev.sidewall.app.ai

import android.content.Context
import android.graphics.Bitmap
import dev.sidewall.core.HeuristicTireTextInterpreter
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireTextInterpreter
import kotlinx.coroutines.flow.Flow

data class ScanOutcome(
    val analysis: SidewallAnalysis,
    val readResult: ReadResult,
    val enhancedBitmap: Bitmap
)

/**
 * Coordinates the three strictly-local readers (Pixel Gemini Nano, LiteRT-LM, ML Kit OCR)
 * and routes extracted transcripts through the pluggable `:core-tire` [TireTextInterpreter].
 */
class SidewallReaderCoordinator(
    context: Context,
    private val interpreter: TireTextInterpreter = HeuristicTireTextInterpreter()
) {

    val geminiNano = GeminiNanoReader()
    val liteRtLm = LiteRtLmReader(context.applicationContext)
    val mlKitOcr = MlKitOcrReader()
    val quickReader: QuickTextReader get() = mlKitOcr

    suspend fun allEngineStatuses(): List<EngineStatus> = listOf(
        geminiNano.status(),
        liteRtLm.status(),
        mlKitOcr.status()
    )

    fun downloadGeminiNano(): Flow<String> = geminiNano.download()

    suspend fun scan(
        rawBitmap: Bitmap,
        enhancedBitmap: Bitmap,
        preferredEngine: ReaderEngine
    ): ScanOutcome {
        val readResult = when (preferredEngine) {
            ReaderEngine.MLKIT_OCR -> mlKitOcr.read(rawBitmap, enhancedBitmap)
            ReaderEngine.GEMINI_NANO -> readWithFallback(geminiNano, rawBitmap, enhancedBitmap)
            ReaderEngine.LITERT_LM -> readWithFallback(liteRtLm, rawBitmap, enhancedBitmap)
            ReaderEngine.AUTO -> readAuto(rawBitmap, enhancedBitmap)
        }

        val analysis = interpreter.interpret(readResult.rawText)
        return ScanOutcome(
            analysis = analysis,
            readResult = readResult,
            enhancedBitmap = enhancedBitmap
        )
    }

    private suspend fun readAuto(rawBitmap: Bitmap, enhancedBitmap: Bitmap): ReadResult {
        // 1. Run fast OCR first (~100ms). If it finds an explicit ETRTO size cleanly, we're done fast;
        //    otherwise escalate to on-device VLM (Pixel Gemini Nano or LiteRT-LM) for hard embossed rubber!
        val ocrResult = mlKitOcr.read(rawBitmap, enhancedBitmap)
        val ocrAnalysis = interpreter.interpret(ocrResult.rawText)

        val nanoStatus = geminiNano.status()
        if (nanoStatus.availability == EngineAvailability.AVAILABLE) {
            val vlmResult = runCatching { geminiNano.read(rawBitmap, enhancedBitmap) }.getOrNull()
            if (vlmResult != null) {
                val combinedText = listOf(vlmResult.rawText, ocrResult.rawText)
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                return ReadResult(
                    rawText = combinedText,
                    engineUsed = ReaderEngine.GEMINI_NANO,
                    latencyMs = ocrResult.latencyMs + vlmResult.latencyMs,
                    diagnostics = "Auto: ${vlmResult.diagnostics} + OCR merge"
                )
            }
        }

        val litertStatus = liteRtLm.status()
        if (litertStatus.availability == EngineAvailability.AVAILABLE && !ocrAnalysis.hasTireSize) {
            val vlmResult = runCatching { liteRtLm.read(rawBitmap, enhancedBitmap) }.getOrNull()
            if (vlmResult != null) {
                val combinedText = listOf(vlmResult.rawText, ocrResult.rawText)
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                return ReadResult(
                    rawText = combinedText,
                    engineUsed = ReaderEngine.LITERT_LM,
                    latencyMs = ocrResult.latencyMs + vlmResult.latencyMs,
                    diagnostics = "Auto: ${vlmResult.diagnostics} + OCR merge"
                )
            }
        }

        return ocrResult.copy(
            diagnostics = "Auto → ${ocrResult.diagnostics}"
        )
    }

    private suspend fun readWithFallback(
        primary: SidewallReader,
        rawBitmap: Bitmap,
        enhancedBitmap: Bitmap
    ): ReadResult {
        return try {
            val st = primary.status()
            if (st.availability == EngineAvailability.AVAILABLE) {
                primary.read(rawBitmap, enhancedBitmap)
            } else {
                val fallback = mlKitOcr.read(rawBitmap, enhancedBitmap)
                fallback.copy(
                    diagnostics = "${primary.engine.shortLabel} (${st.detail}) → fell back to ${fallback.diagnostics}"
                )
            }
        } catch (t: Throwable) {
            val fallback = mlKitOcr.read(rawBitmap, enhancedBitmap)
            fallback.copy(
                diagnostics = "${primary.engine.shortLabel} error (${t.message}) → fell back to ${fallback.diagnostics}"
            )
        }
    }

    fun close() {
        geminiNano.close()
        liteRtLm.close()
        mlKitOcr.close()
    }
}
