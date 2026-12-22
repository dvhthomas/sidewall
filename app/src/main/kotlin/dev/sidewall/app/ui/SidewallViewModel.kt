package dev.sidewall.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.sidewall.app.ai.EngineStatus
import dev.sidewall.app.ai.ReadResult
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.app.ai.SidewallReaderCoordinator
import dev.sidewall.app.data.SampleFixtureRepository
import dev.sidewall.app.vision.ImageEnhancer
import dev.sidewall.core.CanonicalFixture
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.SidewallParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class FixtureBenchmarkRow(
    val fixture: CanonicalFixture,
    val passed: Boolean,
    val actualIso: String?,
    val rawText: String,
    val latencyMs: Long,
    val engineUsed: ReaderEngine
)

data class SidewallUiState(
    val selectedEngine: ReaderEngine = ReaderEngine.AUTO,
    val engineStatuses: List<EngineStatus> = emptyList(),
    val downloadBanner: String? = null,
    val isScanning: Boolean = false,
    val capturedBitmap: Bitmap? = null,
    val enhancedBitmap: Bitmap? = null,
    val showEnhancedPreview: Boolean = false,
    val analysis: SidewallAnalysis? = null,
    val lastReadResult: ReadResult? = null,
    val manualText: String = "",
    val activeFixture: CanonicalFixture? = null,
    val sampleFixtures: List<CanonicalFixture> = emptyList(),
    val benchmarkRows: List<FixtureBenchmarkRow> = emptyList(),
    val isBenchmarking: Boolean = false,
    val errorMessage: String? = null
)

class SidewallViewModel(application: Application) : AndroidViewModel(application) {

    private val coordinator = SidewallReaderCoordinator(application)
    private val sampleRepo = SampleFixtureRepository(application)

    private val _uiState = MutableStateFlow(SidewallUiState())
    val uiState: StateFlow<SidewallUiState> = _uiState.asStateFlow()

    init {
        refreshStatuses()
        viewModelScope.launch {
            runCatching { sampleRepo.loadFixtures() }
                .onSuccess { list -> _uiState.update { it.copy(sampleFixtures = list) } }
        }
    }

    fun refreshStatuses() {
        viewModelScope.launch {
            val statuses = coordinator.allEngineStatuses()
            _uiState.update { it.copy(engineStatuses = statuses) }
        }
    }

    fun selectEngine(engine: ReaderEngine) {
        _uiState.update { it.copy(selectedEngine = engine) }
    }

    fun toggleEnhancedPreview() {
        _uiState.update { it.copy(showEnhancedPreview = !it.showEnhancedPreview) }
    }

    fun clearResult() {
        _uiState.update {
            it.copy(
                capturedBitmap = null,
                enhancedBitmap = null,
                analysis = null,
                lastReadResult = null,
                activeFixture = null,
                errorMessage = null
            )
        }
    }

    fun analyzeCameraBitmap(bitmap: Bitmap, cropStrip: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, errorMessage = null, activeFixture = null) }
            try {
                val prepared = withContext(Dispatchers.Default) {
                    val scaled = ImageEnhancer.scaleDownForAnalysis(bitmap)
                    if (cropStrip) ImageEnhancer.cropSidewallStrip(scaled, heightFraction = 0.48f) else scaled
                }
                runScanOnBitmap(prepared, fixture = null)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, errorMessage = t.message ?: "Scan failed") }
            }
        }
    }

    fun analyzeGalleryUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, errorMessage = null, activeFixture = null) }
            try {
                val bitmap = withContext(Dispatchers.IO) { decodeOrientedBitmap(uri) }
                    ?: error("Could not decode selected photo")
                val scaled = withContext(Dispatchers.Default) {
                    ImageEnhancer.scaleDownForAnalysis(bitmap)
                }
                runScanOnBitmap(scaled, fixture = null)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, errorMessage = t.message ?: "Could not open image") }
            }
        }
    }

    fun analyzeSampleFixture(fixture: CanonicalFixture) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, errorMessage = null, activeFixture = fixture) }
            try {
                val bitmap = sampleRepo.loadBitmap(fixture)
                val scaled = withContext(Dispatchers.Default) {
                    ImageEnhancer.scaleDownForAnalysis(bitmap)
                }
                runScanOnBitmap(scaled, fixture = fixture)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, errorMessage = t.message ?: "Failed to scan sample") }
            }
        }
    }

    fun rescanCurrentBitmap() {
        val current = _uiState.value.capturedBitmap ?: return
        val fixture = _uiState.value.activeFixture
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, errorMessage = null) }
            runScanOnBitmap(current, fixture = fixture)
        }
    }

    fun analyzeManualInput(text: String) {
        val analysis = SidewallParser.analyze(text)
        _uiState.update {
            it.copy(
                manualText = text,
                analysis = analysis,
                errorMessage = null
            )
        }
    }

    fun downloadGeminiNano() {
        viewModelScope.launch {
            try {
                coordinator.downloadGeminiNano().collect { msg ->
                    _uiState.update { it.copy(downloadBanner = msg) }
                }
                refreshStatuses()
            } catch (t: Throwable) {
                _uiState.update { it.copy(downloadBanner = "Gemini Nano download error: ${t.message}") }
            }
        }
    }

    fun importLiteRtModel(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(downloadBanner = "Importing .litertlm model...") }
            try {
                val destName = withContext(Dispatchers.IO) {
                    val modelsDir = coordinator.liteRtLm.modelsDir()
                    val target = File(modelsDir, "custom_sidewall_vlm.litertlm")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { output ->
                            input.copyTo(output)
                        }
                    } ?: error("Could not read selected model file")
                    target.name
                }
                _uiState.update { it.copy(downloadBanner = "Imported $destName into local storage") }
                refreshStatuses()
            } catch (t: Throwable) {
                _uiState.update { it.copy(downloadBanner = "Model import failed: ${t.message}") }
            }
        }
    }

    /**
     * Runs all 14 canonical fixtures through the currently selected local AI engine on-device
     * to validate real-world accuracy & latency right on the Pixel.
     */
    fun runAllCanonicalFixtures() {
        val fixtures = _uiState.value.sampleFixtures
        if (fixtures.isEmpty() || _uiState.value.isBenchmarking) return
        val engine = _uiState.value.selectedEngine

        viewModelScope.launch {
            _uiState.update { it.copy(isBenchmarking = true, benchmarkRows = emptyList()) }
            val rows = mutableListOf<FixtureBenchmarkRow>()
            for (fixture in fixtures) {
                try {
                    val raw = withContext(Dispatchers.Default) {
                        ImageEnhancer.scaleDownForAnalysis(sampleRepo.loadBitmap(fixture))
                    }
                    val enhanced = withContext(Dispatchers.Default) {
                        ImageEnhancer.enhanceEmbossedSidewall(raw)
                    }
                    val outcome = coordinator.scan(raw, enhanced, engine)
                    val tire = outcome.analysis.primaryTire
                    val actualIso = tire?.etrtoCode
                    val passed = if (fixture.expectedIsoBsdMm == null) {
                        tire == null
                    } else {
                        tire != null &&
                            tire.bsdMm == fixture.expectedIsoBsdMm &&
                            (fixture.expectedIsoWidthMm == null ||
                                kotlin.math.abs(tire.widthMm - fixture.expectedIsoWidthMm!!) <= 3)
                    }
                    rows += FixtureBenchmarkRow(
                        fixture = fixture,
                        passed = passed,
                        actualIso = actualIso,
                        rawText = outcome.readResult.rawText.replace("\n", " | ").take(120),
                        latencyMs = outcome.readResult.latencyMs,
                        engineUsed = outcome.readResult.engineUsed
                    )
                    _uiState.update { it.copy(benchmarkRows = rows.toList()) }
                } catch (t: Throwable) {
                    rows += FixtureBenchmarkRow(
                        fixture = fixture,
                        passed = false,
                        actualIso = "ERR: ${t.message}",
                        rawText = "",
                        latencyMs = 0,
                        engineUsed = engine
                    )
                    _uiState.update { it.copy(benchmarkRows = rows.toList()) }
                }
            }
            _uiState.update { it.copy(isBenchmarking = false) }
        }
    }

    private suspend fun runScanOnBitmap(preparedBitmap: Bitmap, fixture: CanonicalFixture?) {
        val enhanced = withContext(Dispatchers.Default) {
            ImageEnhancer.enhanceEmbossedSidewall(preparedBitmap)
        }
        val outcome = coordinator.scan(
            rawBitmap = preparedBitmap,
            enhancedBitmap = enhanced,
            preferredEngine = _uiState.value.selectedEngine
        )
        _uiState.update {
            it.copy(
                isScanning = false,
                capturedBitmap = preparedBitmap,
                enhancedBitmap = outcome.enhancedBitmap,
                analysis = outcome.analysis,
                lastReadResult = outcome.readResult,
                manualText = outcome.readResult.rawText,
                activeFixture = fixture
            )
        }
    }

    private fun decodeOrientedBitmap(uri: Uri): Bitmap? {
        val resolver = getApplication<Application>().contentResolver
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val orientation = runCatching {
            ExifInterface(bytes.inputStream()).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return raw
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    }

    override fun onCleared() {
        super.onCleared()
        coordinator.close()
    }
}
