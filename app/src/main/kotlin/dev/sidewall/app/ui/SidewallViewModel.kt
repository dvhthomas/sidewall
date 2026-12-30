package dev.sidewall.app.ui

import dev.sidewall.core.LiveScanHint

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.edit
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.sidewall.app.BuildConfig
import dev.sidewall.app.ai.EngineStatus
import dev.sidewall.app.ai.ReadResult
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.app.ai.SidewallReaderCoordinator
import dev.sidewall.app.data.BikeGarageStore
import dev.sidewall.app.data.LocalBikeGarageRepository
import dev.sidewall.app.data.ModelImportPolicy
import dev.sidewall.app.data.SampleFixtureRepository
import dev.sidewall.app.data.ShopCardSharer
import dev.sidewall.app.data.TrainingSampleExporter
import dev.sidewall.app.data.UriBitmapDecoder
import dev.sidewall.app.vision.ImageEnhancer
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.CanonicalFixture
import dev.sidewall.core.HeuristicTireTextInterpreter
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.RescanComparison
import dev.sidewall.core.RescanComparisonBuilder
import dev.sidewall.core.RimAnalysis
import dev.sidewall.core.RimMarkingParser
import dev.sidewall.core.ShoppingLinkBuilder
import dev.sidewall.core.SidewallAnalysis
import dev.sidewall.core.TireTextInterpreter
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelPosition
import dev.sidewall.core.WheelSpecRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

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
    val preferredMeasurementSystem: MeasurementSystem = MeasurementSystem.FRENCH,
    val engineStatuses: List<EngineStatus> = emptyList(),
    val downloadBanner: String? = null,
    val isDownloadingGeminiNano: Boolean = false,
    val isScanning: Boolean = false,
    val rescanningPhotoId: String? = null,
    val pendingRescanComparison: RescanComparison? = null,
    val liveScanHint: LiveScanHint = LiveScanHint.Idle,
    val capturedBitmap: Bitmap? = null,
    val enhancedBitmap: Bitmap? = null,
    val valveBitmap: Bitmap? = null,
    val selectedValveType: ValveType = ValveType.UNKNOWN,
    val selectedRimInnerWidthMm: Int? = null,
    val selectedRimDepthMm: Int? = null,
    val selectedStemLengthMm: Int? = null,
    val scanFlowStep: dev.sidewall.core.ScanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE,
    val capturingRimSticker: Boolean = false,
    val hasCapableVlm: Boolean = false,
    val isClassifyingValve: Boolean = false,
    val valveAiHint: String? = null,
    val showEnhancedPreview: Boolean = false,
    val analysis: SidewallAnalysis? = null,
    val rimAnalysis: RimAnalysis? = null,
    val lastReadResult: ReadResult? = null,
    val manualText: String = "",
    val activeFixture: CanonicalFixture? = null,
    val sampleFixtures: List<CanonicalFixture> = emptyList(),
    val benchmarkRows: List<FixtureBenchmarkRow> = emptyList(),
    val isBenchmarking: Boolean = false,
    val bikes: List<BikeProfile> = emptyList(),
    val bikesLoaded: Boolean = false,
    val bikePhotoFiles: Map<String, File> = emptyMap(),
    val showGarage: Boolean = true,
    val selectedBikeId: String? = null,
    val activeMechanicCard: MechanicCardModel? = null,
    val activeMechanicBikeId: String? = null,
    val activeMechanicWheelId: String? = null,
    val mechanicPhotos: List<MechanicPhotoItem> = emptyList(),
    val pendingShareIntent: Intent? = null,
    val pendingBackupPreview: dev.sidewall.core.GarageBackupPreview? = null,
    val statusToast: String? = null,
    val errorMessage: String? = null
)

class SidewallViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val interpreter: TireTextInterpreter = HeuristicTireTextInterpreter()
    private val coordinator = SidewallReaderCoordinator(application, interpreter)
    private val sampleRepo = SampleFixtureRepository(application)
    private val garageRepo: BikeGarageStore = LocalBikeGarageRepository(File(application.filesDir, "garage"))

    private val _uiState = MutableStateFlow(
        SidewallUiState(preferredMeasurementSystem = MeasurementSystem.FRENCH)
    )
    val uiState: StateFlow<SidewallUiState> = _uiState.asStateFlow()

    // Cached last rescan analysis so switching target wheels on multi-wheel bikes recomputes instantly
    private var lastRescanContext: Triple<BikePhotoRecord, Pair<SidewallAnalysis, RimAnalysis?>, String>? = null

    // Rotation-safe target for attaching gallery photos to a bike in Garage
    private var pendingPhotoTarget: Pair<String, BikePhotoKind>? = null
    // Uncropped, full-resolution original photo bytes kept locally for mechanic inspection
    private var originalCaptureJpegBytes: ByteArray? = null
    private var originalValveJpegBytes: ByteArray? = null
    private var pendingValveCaptureFile: File? = null
    private var pendingValveCaptureBikeId: String? = null
    private val liveFrameBusy = AtomicBoolean(false)
    private val liveScanTracker = dev.sidewall.core.LiveScanTracker(interpreter)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { TrainingSampleExporter.clearExports(File(getApplication<Application>().cacheDir, "exports")) }
            runCatching { File(getApplication<Application>().cacheDir, "captures").deleteRecursively() }
        }
        refreshStatuses()
        refreshBikes()
        viewModelScope.launch {
            runCatching { sampleRepo.loadFixtures() }
                .onSuccess { list -> _uiState.update { it.copy(sampleFixtures = list) } }
        }
    }

    fun refreshStatuses() {
        viewModelScope.launch {
            val statuses = coordinator.allEngineStatuses()
            val vlmReady = coordinator.hasCapableVlm()
            _uiState.update { it.copy(engineStatuses = statuses, hasCapableVlm = vlmReady) }
        }
    }

    fun refreshBikes() {
        viewModelScope.launch {
            val (bikes, photoMap) = withContext(Dispatchers.IO) {
                val list = garageRepo.listBikes()
                val files = buildMap<String, File> {
                    for (bike in list) {
                        for (photo in bike.photos) {
                            garageRepo.resolvePhotoFile(photo)?.let { put(photo.id, it) }
                        }
                    }
                }
                list to files
            }
            _uiState.update { state ->
                state.copy(
                    bikes = bikes,
                    bikesLoaded = true,
                    bikePhotoFiles = photoMap
                )
            }
        }
    }

    fun returnHome() {
        scanJob?.cancel()
        scanJob = null
        originalCaptureJpegBytes = null
        originalValveJpegBytes = null
        refreshBikes()
        _uiState.update {
            it.copy(
                showGarage = true,
                selectedBikeId = null,
                activeMechanicCard = null,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                mechanicPhotos = emptyList(),
                capturedBitmap = null,
                enhancedBitmap = null,
                valveBitmap = null,
                selectedValveType = ValveType.UNKNOWN,
                selectedRimInnerWidthMm = null,
                selectedRimDepthMm = null,
                selectedStemLengthMm = null,
                scanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE,
                capturingRimSticker = false,
                isClassifyingValve = false,
                valveAiHint = null,
                analysis = null,
                rimAnalysis = null,
                lastReadResult = null,
                activeFixture = null,
                statusToast = null,
                errorMessage = null
            )
        }
    }

    fun selectEngine(engine: ReaderEngine) {
        _uiState.update { it.copy(selectedEngine = engine) }
    }

    fun advanceScanFlowStep() {
        _uiState.update { state ->
            val next = when (state.scanFlowStep) {
                dev.sidewall.core.ScanFlowStep.TIRE -> dev.sidewall.core.ScanFlowStep.VALVE
                dev.sidewall.core.ScanFlowStep.VALVE -> dev.sidewall.core.ScanFlowStep.RIM
                dev.sidewall.core.ScanFlowStep.RIM -> dev.sidewall.core.ScanFlowStep.SUMMARY
                dev.sidewall.core.ScanFlowStep.SUMMARY -> dev.sidewall.core.ScanFlowStep.SUMMARY
            }
            val nextCard = if (next == dev.sidewall.core.ScanFlowStep.SUMMARY) {
                buildCurrentScanMechanicCard(state)
            } else {
                state.activeMechanicCard
            }
            state.copy(
                scanFlowStep = next,
                capturingRimSticker = false,
                activeMechanicCard = nextCard,
                mechanicPhotos = if (next == dev.sidewall.core.ScanFlowStep.SUMMARY) buildCurrentScanPhotos(state) else state.mechanicPhotos
            )
        }
    }

    fun skipScanFlowToSummary() {
        _uiState.update { state ->
            state.copy(
                scanFlowStep = dev.sidewall.core.ScanFlowStep.SUMMARY,
                capturingRimSticker = false,
                activeMechanicCard = buildCurrentScanMechanicCard(state),
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                mechanicPhotos = buildCurrentScanPhotos(state)
            )
        }
    }

    fun stepBackInScanFlow() {
        val current = _uiState.value
        if (current.capturingRimSticker) {
            _uiState.update { it.copy(capturingRimSticker = false) }
            return
        }
        when (current.scanFlowStep) {
            dev.sidewall.core.ScanFlowStep.TIRE -> clearResult()
            dev.sidewall.core.ScanFlowStep.VALVE -> _uiState.update { it.copy(scanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE) }
            dev.sidewall.core.ScanFlowStep.RIM -> _uiState.update { it.copy(scanFlowStep = dev.sidewall.core.ScanFlowStep.VALVE) }
            dev.sidewall.core.ScanFlowStep.SUMMARY -> _uiState.update {
                it.copy(
                    scanFlowStep = dev.sidewall.core.ScanFlowStep.RIM,
                    activeMechanicCard = null
                )
            }
        }
    }

    fun startRimStickerCapture() {
        liveScanTracker.reset()
        _uiState.update {
            it.copy(
                capturingRimSticker = true,
                showGarage = false,
                errorMessage = null,
                liveScanHint = LiveScanHint.Idle
            )
        }
    }

    fun cancelRimStickerCapture() {
        liveScanTracker.reset()
        _uiState.update { it.copy(capturingRimSticker = false, liveScanHint = LiveScanHint.Idle) }
    }

    fun updateDraftValveAndStem(
        valveType: ValveType,
        rimDepthMm: Int?,
        preferredStemLengthMm: Int?
    ) {
        _uiState.update { state ->
            val nextDepth = rimDepthMm ?: state.selectedRimDepthMm
            val nextStem = if (valveType == ValveType.PRESTA) preferredStemLengthMm else null
            val nextState = state.copy(
                selectedValveType = valveType,
                selectedRimDepthMm = nextDepth,
                selectedStemLengthMm = nextStem,
                valveAiHint = null
            )
            val updatedCard = if (nextState.activeMechanicCard != null && nextState.activeMechanicBikeId == null) {
                buildCurrentScanMechanicCard(nextState) ?: nextState.activeMechanicCard
            } else {
                nextState.activeMechanicCard
            }
            nextState.copy(activeMechanicCard = updatedCard)
        }
    }

    fun updateDraftRimInfo(innerRimWidthMm: Int?, rimDepthMm: Int?) {
        _uiState.update { state ->
            val nextState = state.copy(
                selectedRimInnerWidthMm = innerRimWidthMm,
                selectedRimDepthMm = rimDepthMm
            )
            val updatedCard = if (nextState.activeMechanicCard != null && nextState.activeMechanicBikeId == null) {
                buildCurrentScanMechanicCard(nextState) ?: nextState.activeMechanicCard
            } else {
                nextState.activeMechanicCard
            }
            nextState.copy(activeMechanicCard = updatedCard)
        }
    }

    private fun buildCurrentScanMechanicCard(state: SidewallUiState): MechanicCardModel? =
        dev.sidewall.core.ScanResultMapper.toMechanicCard(
            analysis = state.analysis,
            rimAnalysis = state.rimAnalysis,
            valveType = state.selectedValveType,
            preferredSystem = state.preferredMeasurementSystem,
            innerRimWidthMm = state.selectedRimInnerWidthMm,
            rimDepthMm = state.selectedRimDepthMm,
            preferredStemLengthMm = state.selectedStemLengthMm
        )

    private fun buildCurrentScanPhotos(state: SidewallUiState): List<MechanicPhotoItem> = buildList {
        state.capturedBitmap?.let { bmp ->
            add(MechanicPhotoItem(label = if (state.rimAnalysis?.hasRimSize == true) "Wheel Rim" else "Tire Sidewall", bitmap = bmp))
        }
        state.valveBitmap?.let { bmp ->
            add(MechanicPhotoItem(label = "Valve Stem", bitmap = bmp))
        }
    }

    fun selectValveType(valveType: ValveType) {
        updateDraftValveAndStem(
            valveType = valveType,
            rimDepthMm = _uiState.value.selectedRimDepthMm,
            preferredStemLengthMm = _uiState.value.selectedStemLengthMm
        )
    }

    fun setPendingPhotoTarget(bikeId: String, kind: BikePhotoKind) {
        pendingPhotoTarget = bikeId to kind
    }

    fun onBikePhotoPicked(uri: Uri?) {
        val target = pendingPhotoTarget
        pendingPhotoTarget = null
        if (uri != null && target != null) {
            attachGalleryPhotoToBike(target.first, target.second, uri)
        }
    }

    fun prepareValveCaptureUri(bikeId: String? = null): Uri {
        val app = getApplication<Application>()
        val capturesDir = File(app.cacheDir, "captures").apply { mkdirs() }
        val file = File(capturesDir, "valve_${System.currentTimeMillis()}.jpg")
        pendingValveCaptureFile = file
        pendingValveCaptureBikeId = bikeId
        return androidx.core.content.FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            file
        )
    }

    fun onValveCaptureFinished(success: Boolean) {
        val file = pendingValveCaptureFile
        val targetBikeId = pendingValveCaptureBikeId
        pendingValveCaptureFile = null
        pendingValveCaptureBikeId = null
        if (!success || file == null || !file.isFile) {
            file?.delete()
            return
        }
        viewModelScope.launch {
            try {
                val (originalBytes, previewBmp) = withContext(Dispatchers.IO) {
                    val uri = Uri.fromFile(file)
                    val oriented = decodeOrientedBitmap(uri) ?: error("Could not decode valve photo")
                    val bytes = encodeJpeg(oriented, quality = 95)
                    val preview = ImageEnhancer.scaleDownForAnalysis(oriented)
                    file.delete()
                    bytes to preview
                }
                if (targetBikeId != null) {
                    val (updated, photos) = withContext(Dispatchers.IO) {
                        val profile = garageRepo.attachPhoto(
                            bikeId = targetBikeId,
                            kind = BikePhotoKind.VALVE,
                            photoBytes = originalBytes
                        )
                        val resolved = profile?.photos.orEmpty().mapNotNull { photo ->
                            garageRepo.resolvePhotoFile(photo)?.let {
                                MechanicPhotoItem(label = photo.kind.displayName, file = it)
                            }
                        }
                        profile to resolved
                    }
                    if (updated != null) {
                        refreshBikes()
                        _uiState.update { state ->
                            state.copy(
                                mechanicPhotos = if (state.activeMechanicBikeId == targetBikeId) photos else state.mechanicPhotos,
                                statusToast = "Saved valve stem photo to ${updated.name}"
                            )
                        }
                    }
                    classifyValvePhotoIfCapable(previewBmp, applyToDraft = false)
                } else {
                    originalValveJpegBytes = originalBytes
                    _uiState.update { it.copy(valveBitmap = previewBmp, statusToast = "Valve stem photo attached") }
                    classifyValvePhotoIfCapable(previewBmp, applyToDraft = true)
                }
            } catch (t: Throwable) {
                file.delete()
                _uiState.update { it.copy(statusToast = "Could not open valve photo: ${t.message}") }
            }
        }
    }

    fun attachValveBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            val (originalBytes, scaled) = withContext(Dispatchers.Default) {
                encodeJpeg(bitmap, quality = 95) to ImageEnhancer.scaleDownForAnalysis(bitmap)
            }
            originalValveJpegBytes = originalBytes
            _uiState.update { it.copy(valveBitmap = scaled, statusToast = "Valve stem photo attached") }
            classifyValvePhotoIfCapable(scaled, applyToDraft = true)
        }
    }

    fun attachValveGalleryUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val (originalBytes, scaled) = withContext(Dispatchers.IO) {
                    val bmp = decodeOrientedBitmap(uri) ?: error("Could not decode valve photo")
                    encodeJpeg(bmp, quality = 95) to ImageEnhancer.scaleDownForAnalysis(bmp)
                }
                originalValveJpegBytes = originalBytes
                _uiState.update { it.copy(valveBitmap = scaled, statusToast = "Valve stem photo attached") }
                classifyValvePhotoIfCapable(scaled, applyToDraft = true)
            } catch (t: Throwable) {
                _uiState.update { it.copy(statusToast = "Could not open valve photo: ${t.message}") }
            }
        }
    }

    private fun classifyValvePhotoIfCapable(previewBmp: Bitmap, applyToDraft: Boolean) {
        if (!_uiState.value.hasCapableVlm) return
        viewModelScope.launch {
            _uiState.update { it.copy(isClassifyingValve = true, valveAiHint = null) }
            val result = runCatching { coordinator.classifyValve(previewBmp) }.getOrNull()
            _uiState.update { state ->
                if (result != null && result.valveType != ValveType.UNKNOWN) {
                    val friendly = result.valveType.displayName.substringBefore(" (")
                    val hint = "Suggested from photo: $friendly — confirm or tap another below"
                    if (applyToDraft) {
                        val tier = if (result.valveType == ValveType.PRESTA) result.suggestedRimDepthTier else null
                        state.copy(
                            isClassifyingValve = false,
                            selectedValveType = result.valveType,
                            selectedRimDepthMm = state.selectedRimDepthMm ?: tier?.representativeDepthMm,
                            selectedStemLengthMm = state.selectedStemLengthMm ?: tier?.recommendedStemMm,
                            valveAiHint = hint
                        )
                    } else {
                        state.copy(isClassifyingValve = false, valveAiHint = hint)
                    }
                } else {
                    state.copy(
                        isClassifyingValve = false,
                        valveAiHint = "Couldn't tell from photo — tap the matching picture below"
                    )
                }
            }
        }
    }

    fun toggleEnhancedPreview() {
        _uiState.update { it.copy(showEnhancedPreview = !it.showEnhancedPreview) }
    }

    fun openGarage() {
        refreshBikes()
        _uiState.update {
            it.copy(
                showGarage = true,
                selectedBikeId = null,
                activeMechanicCard = null,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                statusToast = null,
                errorMessage = null
            )
        }
    }

    fun closeGarage() {
        _uiState.update { it.copy(showGarage = false, selectedBikeId = null, statusToast = null) }
    }

    fun openBikeDetail(bikeId: String) {
        _uiState.update { it.copy(selectedBikeId = bikeId, statusToast = null) }
    }

    fun closeBikeDetail() {
        _uiState.update { it.copy(selectedBikeId = null, statusToast = null) }
    }

    fun closeMechanicCard() {
        _uiState.update {
            it.copy(
                activeMechanicCard = null,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                mechanicPhotos = emptyList()
            )
        }
    }

    fun consumeShareIntent() {
        _uiState.update { it.copy(pendingShareIntent = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private var scanJob: Job? = null

    /** Background work that surfaces failures as a toast instead of crashing the app. */
    private fun launchGuarded(failureMessage: String, block: suspend () -> Unit): Job =
        viewModelScope.launch {
            try {
                block()
            } catch (t: CancellationException) {
                throw t
            } catch (t: Throwable) {
                _uiState.update { it.copy(statusToast = "$failureMessage: ${t.message ?: "unexpected error"}") }
            }
        }

    fun clearResult() {
        scanJob?.cancel()
        scanJob = null
        liveScanTracker.reset()
        originalCaptureJpegBytes = null
        originalValveJpegBytes = null
        _uiState.update {
            it.copy(
                capturedBitmap = null,
                enhancedBitmap = null,
                valveBitmap = null,
                selectedValveType = ValveType.UNKNOWN,
                selectedRimInnerWidthMm = null,
                selectedRimDepthMm = null,
                selectedStemLengthMm = null,
                scanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE,
                capturingRimSticker = false,
                isClassifyingValve = false,
                valveAiHint = null,
                analysis = null,
                rimAnalysis = null,
                lastReadResult = null,
                activeFixture = null,
                activeMechanicCard = null,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                mechanicPhotos = emptyList(),
                liveScanHint = LiveScanHint.Idle,
                statusToast = null,
                errorMessage = null
            )
        }
    }

    /**
     * Live RAM-only camera frame hint (like a credit-card or ID scanner): inspects a downscaled
     * center strip in memory and updates the viewfinder indicator without saving anything to disk.
     */
    fun inspectLivePreviewFrame(frameBitmap: Bitmap) {
        if (_uiState.value.isScanning || (_uiState.value.analysis != null && !_uiState.value.capturingRimSticker) || _uiState.value.showGarage) {
            frameBitmap.recycle()
            return
        }
        if (!liveFrameBusy.compareAndSet(false, true)) {
            frameBitmap.recycle()
            return
        }
        val target = if (_uiState.value.capturingRimSticker) {
            dev.sidewall.core.ScanTarget.RIM_STICKER
        } else {
            dev.sidewall.core.ScanTarget.TIRE_OR_RIM
        }
        viewModelScope.launch {
            try {
                val hint = withContext(Dispatchers.Default) {
                    try {
                        val strip = ImageEnhancer.cropSidewallStrip(frameBitmap, heightFraction = 0.42f)
                        val rawText = coordinator.quickReader.quickReadStrip(strip)
                        if (strip !== frameBitmap) strip.recycle()
                        liveScanTracker.onFrame(rawText, target)
                    } finally {
                        frameBitmap.recycle()
                    }
                }
                _uiState.update { it.copy(liveScanHint = hint) }
            } catch (_: Throwable) {
                // Live preview hints are best-effort; silently keep camera responsive
            } finally {
                liveFrameBusy.set(false)
            }
        }
    }

    fun openLiveLockedSize(rawText: String) {
        if (_uiState.value.capturingRimSticker) {
            val rim = RimMarkingParser.analyze(rawText)
            applyScannedRimSticker(rim, rim.rimSpec?.innerRimWidthMm)
            return
        }
        analyzeManualInput(rawText)
    }

    private fun applyScannedRimSticker(rim: RimAnalysis, innerWidthMm: Int?) {
        liveScanTracker.reset()
        val current = _uiState.value
        val bikeId = current.activeMechanicBikeId
        val wheelId = current.activeMechanicWheelId
        if (bikeId != null && wheelId != null && innerWidthMm != null) {
            _uiState.update {
                it.copy(capturingRimSticker = false, isScanning = false, liveScanHint = LiveScanHint.Idle)
            }
            updateWheelRim(bikeId, wheelId, innerWidthMm, current.activeMechanicCard?.rimDepthMm)
            return
        }
        _uiState.update { state ->
            val nextInner = innerWidthMm ?: state.selectedRimInnerWidthMm
            val nextState = state.copy(
                capturingRimSticker = false,
                isScanning = false,
                liveScanHint = LiveScanHint.Idle,
                rimAnalysis = if (rim.hasRimSize) rim else state.rimAnalysis,
                selectedRimInnerWidthMm = nextInner,
                statusToast = if (innerWidthMm != null) {
                    "Read rim width: $innerWidthMm mm"
                } else {
                    dev.sidewall.core.LiveScanEvaluator.rimCaptureMissMessage(rim.rawInput, interpreter)
                }
            )
            val nextCard = if (nextState.activeMechanicCard != null && nextState.activeMechanicBikeId == null) {
                buildCurrentScanMechanicCard(nextState) ?: nextState.activeMechanicCard
            } else {
                nextState.activeMechanicCard
            }
            nextState.copy(activeMechanicCard = nextCard)
        }
    }

    fun analyzeCameraBitmap(bitmap: Bitmap, cropStrip: Boolean = true) {
        val isRimStickerMode = _uiState.value.capturingRimSticker
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                if (isRimStickerMode) {
                    it.copy(isScanning = true, errorMessage = null, statusToast = null)
                } else {
                    it.copy(
                        isScanning = true,
                        errorMessage = null,
                        statusToast = null,
                        activeFixture = null,
                        rimAnalysis = null,
                        scanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE
                    )
                }
            }
            try {
                val (originalBytes, displayUncropped, ocrBitmap) = withContext(Dispatchers.Default) {
                    val rawBytes = encodeJpeg(bitmap, quality = 95)
                    val scaled = ImageEnhancer.scaleDownForAnalysis(bitmap)
                    val ocr = if (cropStrip) ImageEnhancer.cropSidewallStrip(scaled, heightFraction = 0.48f) else scaled
                    Triple(rawBytes, scaled, ocr)
                }
                if (isRimStickerMode) {
                    val enhanced = withContext(Dispatchers.Default) { ImageEnhancer.enhanceEmbossedSidewall(ocrBitmap) }
                    val outcome = coordinator.scan(ocrBitmap, enhanced, _uiState.value.selectedEngine)
                    val rim = RimMarkingParser.analyze(outcome.readResult.rawText)
                    applyScannedRimSticker(rim, rim.rimSpec?.innerRimWidthMm)
                    return@launch
                }
                originalCaptureJpegBytes = originalBytes
                runScanOnBitmap(ocrBitmap, displayBitmap = displayUncropped, fixture = null)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, capturingRimSticker = false, errorMessage = t.message ?: "Scan failed") }
            }
        }
    }

    fun analyzeGalleryUri(uri: Uri) {
        val isRimStickerMode = _uiState.value.capturingRimSticker
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                if (isRimStickerMode) {
                    it.copy(isScanning = true, errorMessage = null, statusToast = null)
                } else {
                    it.copy(
                        isScanning = true,
                        errorMessage = null,
                        statusToast = null,
                        activeFixture = null,
                        rimAnalysis = null,
                        scanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE
                    )
                }
            }
            try {
                val (originalBytes, scaled) = withContext(Dispatchers.IO) {
                    val bitmap = decodeOrientedBitmap(uri) ?: error("Could not decode selected photo")
                    encodeJpeg(bitmap, quality = 95) to ImageEnhancer.scaleDownForAnalysis(bitmap)
                }
                if (isRimStickerMode) {
                    val enhanced = withContext(Dispatchers.Default) { ImageEnhancer.enhanceEmbossedSidewall(scaled) }
                    val outcome = coordinator.scan(scaled, enhanced, _uiState.value.selectedEngine)
                    val rim = RimMarkingParser.analyze(outcome.readResult.rawText)
                    applyScannedRimSticker(rim, rim.rimSpec?.innerRimWidthMm)
                    return@launch
                }
                originalCaptureJpegBytes = originalBytes
                runScanOnBitmap(scaled, displayBitmap = scaled, fixture = null)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, capturingRimSticker = false, errorMessage = t.message ?: "Could not open image") }
            }
        }
    }

    fun analyzeSampleFixture(fixture: CanonicalFixture) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    errorMessage = null,
                    statusToast = null,
                    activeFixture = fixture,
                    rimAnalysis = null,
                    scanFlowStep = dev.sidewall.core.ScanFlowStep.TIRE
                )
            }
            try {
                val (originalBytes, scaled) = withContext(Dispatchers.Default) {
                    val bitmap = sampleRepo.loadBitmap(fixture)
                    encodeJpeg(bitmap, quality = 95) to ImageEnhancer.scaleDownForAnalysis(bitmap)
                }
                originalCaptureJpegBytes = originalBytes
                runScanOnBitmap(scaled, displayBitmap = scaled, fixture = fixture)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, errorMessage = t.message ?: "Failed to scan sample") }
            }
        }
    }

    fun rescanCurrentBitmap() {
        val current = _uiState.value.capturedBitmap ?: return
        val fixture = _uiState.value.activeFixture
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, errorMessage = null) }
            try {
                runScanOnBitmap(current, fixture = fixture)
            } catch (t: CancellationException) {
                throw t
            } catch (t: Throwable) {
                _uiState.update { it.copy(isScanning = false, errorMessage = t.message ?: "Scan failed") }
            }
        }
    }

    fun analyzeManualInput(text: String) {
        val (analysis, rimFallback) = resolveTireOrRim(interpreter.interpret(text), text)
        _uiState.update { state ->
            val stayOnSummary = state.scanFlowStep == dev.sidewall.core.ScanFlowStep.SUMMARY && state.activeMechanicBikeId == null
            val nextState = state.copy(
                manualText = text,
                analysis = analysis,
                rimAnalysis = rimFallback ?: state.rimAnalysis,
                selectedRimInnerWidthMm = rimFallback?.rimSpec?.innerRimWidthMm ?: state.selectedRimInnerWidthMm,
                showGarage = false,
                selectedBikeId = null,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                scanFlowStep = if (stayOnSummary) dev.sidewall.core.ScanFlowStep.SUMMARY else dev.sidewall.core.ScanFlowStep.TIRE,
                statusToast = null,
                errorMessage = null
            )
            nextState.copy(
                activeMechanicCard = if (stayOnSummary) buildCurrentScanMechanicCard(nextState) else null,
                mechanicPhotos = if (stayOnSummary) buildCurrentScanPhotos(nextState) else emptyList()
            )
        }
    }

    fun analyzeRimInput(text: String) {
        val rim = RimMarkingParser.analyze(text)
        val emptySidewall = SidewallAnalysis(
            rawInput = text,
            primaryTire = null,
            alternateTires = emptyList(),
            pressure = null,
            tubeRecommendations = emptyList(),
            warnings = emptyList(),
            parsedMarkings = emptyList()
        )
        _uiState.update {
            it.copy(
                manualText = text,
                analysis = emptySidewall,
                rimAnalysis = rim,
                showGarage = false,
                selectedBikeId = null,
                activeMechanicCard = null,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                mechanicPhotos = emptyList(),
                statusToast = null,
                errorMessage = null
            )
        }
    }

    private fun loadSavedMeasurementSystem(): MeasurementSystem {
        val raw = prefs.getString(KEY_MEASUREMENT_SYSTEM, null) ?: return MeasurementSystem.FRENCH
        return runCatching { MeasurementSystem.valueOf(raw) }.getOrDefault(MeasurementSystem.FRENCH)
    }

    fun selectMeasurementSystem(system: MeasurementSystem) {
        prefs.edit { putString(KEY_MEASUREMENT_SYSTEM, system.name) }
        _uiState.update { state ->
            val refreshedCard = when {
                state.activeMechanicCard == null -> null
                state.activeMechanicBikeId != null && state.activeMechanicWheelId != null -> {
                    val bike = state.bikes.firstOrNull { it.id == state.activeMechanicBikeId }
                    val wheel = bike?.wheels?.firstOrNull { w ->
                        val key = RescanComparisonBuilder.wheelKey(w)
                        key == state.activeMechanicWheelId || w.id == state.activeMechanicWheelId
                    }
                    if (bike != null && wheel != null) {
                        MechanicCardFormatter.fromBikeWheel(bike, wheel, preferredSystem = system)
                    } else {
                        state.activeMechanicCard
                    }
                }
                state.analysis?.hasTireSize == true -> {
                    MechanicCardFormatter.fromSidewallAnalysis(
                        state.analysis,
                        valveType = state.selectedValveType,
                        preferredSystem = system
                    )
                }
                else -> state.activeMechanicCard
            }
            state.copy(
                preferredMeasurementSystem = system,
                activeMechanicCard = refreshedCard
            )
        }
    }

    fun shareMechanicCard(card: MechanicCardModel) {
        launchGuarded("Could not prepare shop card") {
            val shoppingLink = ShoppingLinkBuilder.build(
                query = card.shoppingSearchQuery,
                storeName = BuildConfig.SHOPPING_STORE_NAME,
                urlTemplate = BuildConfig.SHOPPING_URL_TEMPLATE,
                isAffiliate = BuildConfig.SHOPPING_IS_AFFILIATE
            )
            val intent = withContext(Dispatchers.IO) {
                ShopCardSharer.buildShareIntent(
                    context = getApplication(),
                    card = card,
                    shoppingUrl = shoppingLink.url
                )
            }
            _uiState.update { it.copy(pendingShareIntent = intent) }
        }
    }

    fun shareCurrentScanCard() {
        val state = _uiState.value
        val valve = state.selectedValveType
        val sys = state.preferredMeasurementSystem
        val card = when {
            state.analysis?.hasTireSize == true -> {
                MechanicCardFormatter.fromSidewallAnalysis(state.analysis, valveType = valve, preferredSystem = sys)
            }
            state.rimAnalysis?.hasRimSize == true -> {
                MechanicCardFormatter.fromRimAnalysis(state.rimAnalysis, valveType = valve)
            }
            state.analysis != null -> {
                MechanicCardFormatter.fromSidewallAnalysis(state.analysis, valveType = valve, preferredSystem = sys)
            }
            else -> return
        }
        shareMechanicCard(card)
    }

    fun shareBikeWheelCard(bike: BikeProfile, wheel: WheelSpecRecord) {
        val card = MechanicCardFormatter.fromBikeWheel(
            bike = bike,
            wheel = wheel,
            preferredSystem = _uiState.value.preferredMeasurementSystem
        )
        shareMechanicCard(card)
    }

    fun rescanSavedBikePhoto(bike: BikeProfile, photo: BikePhotoRecord) {
        if (_uiState.value.rescanningPhotoId != null) return
        val engine = _uiState.value.selectedEngine
        val preferredSystem = _uiState.value.preferredMeasurementSystem
        launchGuarded("Could not re-scan saved photo") {
            _uiState.update { it.copy(rescanningPhotoId = photo.id, statusToast = "Re-scanning with ${engine.label}…") }
            try {
                val file = withContext(Dispatchers.IO) {
                    val candidate = _uiState.value.bikePhotoFiles[photo.id] ?: garageRepo.resolvePhotoFile(photo)
                    candidate?.takeIf { it.exists() }
                }
                if (file == null) {
                    _uiState.update { it.copy(statusToast = "Saved photo file could not be opened") }
                    return@launchGuarded
                }
                val (readResult, pair) = withContext(Dispatchers.Default) {
                    val bitmap = decodeSavedPhotoBitmap(file) ?: error("Could not decode saved photo")
                    val enhanced = ImageEnhancer.enhanceEmbossedSidewall(bitmap)
                    try {
                        val outcome = coordinator.scan(
                            rawBitmap = bitmap,
                            enhancedBitmap = enhanced,
                            preferredEngine = engine
                        )
                        val resolved = resolveTireOrRim(outcome.analysis, outcome.readResult.rawText)
                        outcome.readResult to resolved
                    } finally {
                        bitmap.recycle()
                        enhanced.recycle()
                    }
                }
                val latestBike = _uiState.value.bikes.firstOrNull { it.id == bike.id } ?: bike
                val engineLabel = readResult.engineUsed.label
                lastRescanContext = Triple(photo, pair, engineLabel)
                val comparison = RescanComparisonBuilder.build(
                    bike = latestBike,
                    photo = photo,
                    engineLabel = engineLabel,
                    newAnalysis = pair.first,
                    newRimAnalysis = pair.second,
                    preferredSystem = preferredSystem
                )
                _uiState.update {
                    it.copy(
                        rescanningPhotoId = null,
                        pendingRescanComparison = comparison,
                        statusToast = null
                    )
                }
            } finally {
                _uiState.update { it.copy(rescanningPhotoId = null) }
            }
        }
    }

    fun selectRescanTargetWheel(wheelId: String) {
        val current = _uiState.value.pendingRescanComparison ?: return
        val ctx = lastRescanContext ?: return
        val bike = _uiState.value.bikes.firstOrNull { it.id == current.bikeId } ?: return
        val (photo, pair, engineLabel) = ctx
        val updated = RescanComparisonBuilder.build(
            bike = bike,
            photo = photo,
            engineLabel = engineLabel,
            newAnalysis = pair.first,
            newRimAnalysis = pair.second,
            targetWheelIdOverride = wheelId,
            preferredSystem = _uiState.value.preferredMeasurementSystem
        )
        _uiState.update { it.copy(pendingRescanComparison = updated) }
    }

    fun confirmRescanUpdate() {
        val comparison = _uiState.value.pendingRescanComparison ?: return
        val proposed = comparison.proposedWheel ?: return
        launchGuarded("Could not update bike record") {
            withContext(Dispatchers.IO) {
                garageRepo.updateWheelFromRescan(
                    bikeId = comparison.bikeId,
                    targetWheelId = comparison.targetWheelId,
                    updatedWheel = proposed,
                    photoId = comparison.photoId,
                    updatedRawText = comparison.newRawText
                )
            }
            refreshBikes()
            lastRescanContext = null
            _uiState.update {
                it.copy(
                    pendingRescanComparison = null,
                    statusToast = "Updated ${comparison.bikeName} to ${comparison.newHeadline}"
                )
            }
        }
    }

    fun dismissRescanComparison() {
        lastRescanContext = null
        _uiState.update { it.copy(pendingRescanComparison = null) }
    }

    private fun decodeSavedPhotoBitmap(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = ImageEnhancer.computeInSampleSize(bounds.outWidth, bounds.outHeight, 1600)
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    fun openMechanicFromCurrentResult() {
        val state = _uiState.value
        val card = buildCurrentScanMechanicCard(state) ?: return
        val photos = buildCurrentScanPhotos(state)
        _uiState.update {
            it.copy(
                scanFlowStep = dev.sidewall.core.ScanFlowStep.SUMMARY,
                activeMechanicCard = card,
                activeMechanicBikeId = null,
                activeMechanicWheelId = null,
                mechanicPhotos = photos
            )
        }
    }

    fun openMechanicFromBike(bike: BikeProfile, wheel: WheelSpecRecord) {
        val card = MechanicCardFormatter.fromBikeWheel(
            bike = bike,
            wheel = wheel,
            preferredSystem = _uiState.value.preferredMeasurementSystem
        )
        val wheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(wheel)
        viewModelScope.launch {
            val photos = withContext(Dispatchers.IO) {
                bike.photos.mapNotNull { photo ->
                    val file = garageRepo.resolvePhotoFile(photo)
                    if (file != null) MechanicPhotoItem(label = photo.kind.displayName, file = file) else null
                }
            }
            _uiState.update {
                it.copy(
                    activeMechanicCard = card,
                    activeMechanicBikeId = bike.id,
                    activeMechanicWheelId = wheelKey,
                    mechanicPhotos = photos
                )
            }
        }
    }

    fun saveCurrentResultToBike(
        bikeId: String?,
        bikeName: String,
        position: WheelPosition,
        valve: ValveType,
        photoKind: BikePhotoKind,
        wheelLabel: String = "",
        addAsSeparateSet: Boolean = false
    ) {
        val state = _uiState.value
        val wheel = dev.sidewall.core.ScanResultMapper.toWheelSpec(
            analysis = state.analysis,
            rimAnalysis = state.rimAnalysis,
            position = position,
            valveType = valve,
            wheelLabel = wheelLabel,
            innerRimWidthMm = state.selectedRimInnerWidthMm,
            rimDepthMm = state.selectedRimDepthMm,
            preferredStemLengthMm = state.selectedStemLengthMm
        ) ?: return

        val bitmap = state.capturedBitmap
        val valveBitmap = state.valveBitmap
        val cachedOriginalBytes = originalCaptureJpegBytes
        val cachedValveBytes = originalValveJpegBytes
        val rawText = state.analysis?.rawInput ?: state.rimAnalysis?.rawInput.orEmpty()
        launchGuarded("Could not save to My Bikes") {
            val saved = withContext(Dispatchers.IO) {
                val jpegBytes = cachedOriginalBytes ?: bitmap?.let { encodeJpeg(it, quality = 95) }
                var profile = garageRepo.saveBikeWheel(
                    bikeId = bikeId,
                    bikeName = bikeName,
                    wheel = wheel,
                    photoBytes = jpegBytes,
                    photoKind = photoKind,
                    parsedRawText = rawText,
                    addAsSeparateSet = addAsSeparateSet
                )
                val valveBytes = cachedValveBytes ?: valveBitmap?.let { encodeJpeg(it, quality = 95) }
                if (valveBytes != null) {
                    profile = garageRepo.attachPhoto(
                        bikeId = profile.id,
                        kind = BikePhotoKind.VALVE,
                        photoBytes = valveBytes,
                        caption = valve.displayName
                    ) ?: profile
                }
                profile
            }
            refreshBikes()
            val savedWheel = saved.wheels.lastOrNull()
            if (savedWheel != null) {
                openMechanicFromBike(saved, savedWheel)
            }
            _uiState.update { it.copy(statusToast = "Saved to ${saved.name}") }
        }
    }

    fun attachGalleryPhotoToBike(bikeId: String, kind: BikePhotoKind, uri: Uri) {
        viewModelScope.launch {
            try {
                val (updated, photos) = withContext(Dispatchers.IO) {
                    val bmp = decodeOrientedBitmap(uri) ?: error("Could not decode photo")
                    val bytes = encodeJpeg(bmp, quality = 95)
                    val profile = garageRepo.attachPhoto(bikeId = bikeId, kind = kind, photoBytes = bytes)
                    val resolved = profile?.photos.orEmpty().mapNotNull { photo ->
                        garageRepo.resolvePhotoFile(photo)?.let {
                            MechanicPhotoItem(label = photo.kind.displayName, file = it)
                        }
                    }
                    profile to resolved
                }
                if (updated != null) {
                    refreshBikes()
                    _uiState.update { state ->
                        state.copy(
                            mechanicPhotos = if (state.activeMechanicBikeId == bikeId) photos else state.mechanicPhotos,
                            statusToast = "Saved original ${kind.displayName} photo to ${updated.name}"
                        )
                    }
                }
            } catch (t: Throwable) {
                _uiState.update { it.copy(statusToast = "Could not attach photo: ${t.message}") }
            }
        }
    }

    fun renameBike(bikeId: String, newName: String) {
        launchGuarded("Could not rename bike") {
            val updated = withContext(Dispatchers.IO) { garageRepo.renameBike(bikeId, newName) }
            refreshBikes()
            if (updated != null && _uiState.value.activeMechanicBikeId == bikeId) {
                val activeWheelId = _uiState.value.activeMechanicWheelId
                val wheel = updated.wheels.firstOrNull { w ->
                    val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
                    key == activeWheelId || w.id == activeWheelId
                }
                if (wheel != null) {
                    _uiState.update {
                        it.copy(
                            activeMechanicCard = MechanicCardFormatter.fromBikeWheel(
                                updated,
                                wheel,
                                preferredSystem = it.preferredMeasurementSystem
                            )
                        )
                    }
                }
            }
        }
    }

    fun updateFrameClearance(bikeId: String, maxFrameClearanceMm: Int?) {
        launchGuarded("Could not update frame clearance") {
            val updated = withContext(Dispatchers.IO) {
                garageRepo.updateFrameClearance(bikeId, maxFrameClearanceMm)
            }
            refreshBikes()
            if (updated != null) {
                val toast = if (updated.maxFrameClearanceMm != null) {
                    "Saved ${updated.maxFrameClearanceMm} mm frame & fork clearance"
                } else {
                    "Cleared frame & fork clearance"
                }
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId) {
                        val activeWheelId = state.activeMechanicWheelId
                        val wheel = updated.wheels.firstOrNull { w ->
                            val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
                            key == activeWheelId || w.id == activeWheelId
                        }
                        wheel?.let {
                            MechanicCardFormatter.fromBikeWheel(
                                bike = updated,
                                wheel = it,
                                preferredSystem = state.preferredMeasurementSystem
                            )
                        } ?: state.activeMechanicCard
                    } else {
                        state.activeMechanicCard
                    }
                    state.copy(activeMechanicCard = nextCard, statusToast = toast)
                }
            }
        }
    }

    fun updateWheelClearance(
        bikeId: String,
        wheelId: String,
        maxFrameClearanceMm: Int?,
        hasFendersOrRack: Boolean
    ) {
        launchGuarded("Could not update wheelset clearance") {
            val updated = withContext(Dispatchers.IO) {
                garageRepo.updateWheelClearance(bikeId, wheelId, maxFrameClearanceMm, hasFendersOrRack)
            }
            refreshBikes()
            if (updated != null) {
                val wheel = updated.wheels.firstOrNull { w ->
                    val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
                    key == wheelId || w.id == wheelId
                }
                val toast = if (wheel?.maxFrameClearanceMm != null) {
                    val fenderTag = if (wheel.hasFendersOrRack) " (with fenders/rack)" else ""
                    "Saved ${wheel.maxFrameClearanceMm} mm clearance$fenderTag"
                } else {
                    "Cleared wheelset clearance"
                }
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId && wheel != null) {
                        MechanicCardFormatter.fromBikeWheel(
                            bike = updated,
                            wheel = wheel,
                            preferredSystem = state.preferredMeasurementSystem
                        )
                    } else {
                        state.activeMechanicCard
                    }
                    state.copy(activeMechanicCard = nextCard, statusToast = toast)
                }
            }
        }
    }

    fun deleteBike(bikeId: String) {
        launchGuarded("Could not delete bike") {
            withContext(Dispatchers.IO) { garageRepo.deleteBike(bikeId) }
            refreshBikes()
            _uiState.update {
                val closing = it.activeMechanicBikeId == bikeId
                it.copy(
                    selectedBikeId = if (it.selectedBikeId == bikeId) null else it.selectedBikeId,
                    activeMechanicCard = if (closing) null else it.activeMechanicCard,
                    activeMechanicBikeId = if (closing) null else it.activeMechanicBikeId,
                    activeMechanicWheelId = if (closing) null else it.activeMechanicWheelId,
                    mechanicPhotos = if (closing) emptyList() else it.mechanicPhotos,
                    statusToast = "Deleted bike from My Bikes"
                )
            }
        }
    }

    fun renameWheel(bikeId: String, wheelId: String, newLabel: String) {
        launchGuarded("Could not update wheelset label") {
            val updated = withContext(Dispatchers.IO) { garageRepo.renameWheel(bikeId, wheelId, newLabel) }
            refreshBikes()
            if (updated != null && _uiState.value.activeMechanicBikeId == bikeId) {
                val wheel = updated.wheels.firstOrNull { w ->
                    val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
                    key == wheelId || w.id == wheelId
                }
                if (wheel != null) {
                    _uiState.update {
                        it.copy(
                            activeMechanicCard = MechanicCardFormatter.fromBikeWheel(
                                updated,
                                wheel,
                                preferredSystem = it.preferredMeasurementSystem
                            )
                        )
                    }
                }
            }
        }
    }

    fun updateWheelValve(bikeId: String, wheelId: String, valveType: ValveType) {
        launchGuarded("Could not update valve type") {
            val updated = withContext(Dispatchers.IO) { garageRepo.updateWheelValve(bikeId, wheelId, valveType) }
            refreshBikes()
            if (updated != null) {
                val friendly = valveType.displayName.substringBefore(" (")
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId) {
                        val wheel = dev.sidewall.core.GarageStateEngine.findWheel(updated, wheelId)
                        wheel?.let { MechanicCardFormatter.fromBikeWheel(updated, it, state.preferredMeasurementSystem) } ?: state.activeMechanicCard
                    } else {
                        state.activeMechanicCard
                    }
                    state.copy(
                        activeMechanicCard = nextCard,
                        statusToast = "Saved $friendly valve for ${updated.name}"
                    )
                }
            }
        }
    }

    fun updateWheelValveAndStem(
        bikeId: String,
        wheelId: String,
        valveType: ValveType,
        rimDepthMm: Int?,
        preferredStemLengthMm: Int?
    ) {
        launchGuarded("Could not update valve & stem") {
            val updated = withContext(Dispatchers.IO) {
                garageRepo.updateWheelValveAndStem(bikeId, wheelId, valveType, rimDepthMm, preferredStemLengthMm)
            }
            refreshBikes()
            if (updated != null) {
                val friendly = valveType.displayName.substringBefore(" (")
                val stemPart = if (valveType == ValveType.PRESTA && preferredStemLengthMm != null) {
                    " ($preferredStemLengthMm mm stem)"
                } else ""
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId) {
                        val wheel = dev.sidewall.core.GarageStateEngine.findWheel(updated, wheelId)
                        wheel?.let { MechanicCardFormatter.fromBikeWheel(updated, it, state.preferredMeasurementSystem) } ?: state.activeMechanicCard
                    } else {
                        state.activeMechanicCard
                    }
                    state.copy(
                        activeMechanicCard = nextCard,
                        valveAiHint = null,
                        statusToast = "Saved $friendly$stemPart for ${updated.name}"
                    )
                }
            }
        }
    }

    fun updateWheelTireSize(bikeId: String, wheelId: String, rawText: String) {
        val parsed = interpreter.interpret(rawText).primaryTire ?: return
        launchGuarded("Could not update tire size") {
            val updated = withContext(Dispatchers.IO) {
                garageRepo.updateWheelTireSize(
                    bikeId = bikeId,
                    wheelId = wheelId,
                    widthMm = parsed.widthMm,
                    bsdMm = parsed.bsdMm,
                    sourceMarking = rawText.trim()
                )
            }
            refreshBikes()
            if (updated != null) {
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId) {
                        val wheel = dev.sidewall.core.GarageStateEngine.findWheel(updated, wheelId)
                        wheel?.let { MechanicCardFormatter.fromBikeWheel(updated, it, state.preferredMeasurementSystem) } ?: state.activeMechanicCard
                    } else {
                        state.activeMechanicCard
                    }
                    state.copy(
                        activeMechanicCard = nextCard,
                        statusToast = "Updated tire size to ${parsed.etrtoCode}"
                    )
                }
            }
        }
    }

    fun updateWheelWidth(bikeId: String, wheelId: String, widthMm: Int) {
        launchGuarded("Could not update tire width") {
            val updated = withContext(Dispatchers.IO) { garageRepo.updateWheelWidth(bikeId, wheelId, widthMm) }
            refreshBikes()
            if (updated != null) {
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId) {
                        val wheel = updated.wheels.firstOrNull { w ->
                            val key = w.id.ifBlank { "${w.position.name}_${w.sourceMarking}" }
                            key == wheelId || w.id == wheelId
                        }
                        wheel?.let { MechanicCardFormatter.fromBikeWheel(updated, it) } ?: state.activeMechanicCard
                    } else {
                        state.activeMechanicCard
                    }
                    state.copy(
                        activeMechanicCard = nextCard,
                        statusToast = "Confirmed $widthMm mm tire width for ${updated.name}"
                    )
                }
            }
        }
    }

    fun updateWheelRim(bikeId: String, wheelId: String, innerRimWidthMm: Int?, rimDepthMm: Int?) {
        launchGuarded("Could not update wheel rim") {
            val updated = withContext(Dispatchers.IO) {
                garageRepo.updateWheelRim(bikeId, wheelId, innerRimWidthMm, rimDepthMm)
            }
            refreshBikes()
            if (updated != null) {
                _uiState.update { state ->
                    val nextCard = if (state.activeMechanicBikeId == bikeId) {
                        val wheel = dev.sidewall.core.GarageStateEngine.findWheel(updated, wheelId)
                        wheel?.let {
                            MechanicCardFormatter.fromBikeWheel(updated, it, state.preferredMeasurementSystem)
                        } ?: state.activeMechanicCard
                    } else {
                        state.activeMechanicCard
                    }
                    val toast = if (innerRimWidthMm == null && rimDepthMm == null) {
                        "Cleared rim details for ${updated.name}"
                    } else {
                        "Saved wheel rim details for ${updated.name}"
                    }
                    state.copy(
                        activeMechanicCard = nextCard,
                        statusToast = toast
                    )
                }
            }
        }
    }

    fun deleteWheel(bikeId: String, wheelId: String) {
        launchGuarded("Could not remove wheelset") {
            withContext(Dispatchers.IO) { garageRepo.deleteWheel(bikeId, wheelId) }
            refreshBikes()
            _uiState.update {
                val closing = it.activeMechanicBikeId == bikeId && it.activeMechanicWheelId == wheelId
                it.copy(
                    activeMechanicCard = if (closing) null else it.activeMechanicCard,
                    activeMechanicBikeId = if (closing) null else it.activeMechanicBikeId,
                    activeMechanicWheelId = if (closing) null else it.activeMechanicWheelId,
                    mechanicPhotos = if (closing) emptyList() else it.mechanicPhotos,
                    statusToast = "Removed wheelset entry"
                )
            }
        }
    }

    fun moveWheel(
        sourceBikeId: String,
        wheelId: String,
        targetBikeId: String,
        addAsSeparateSet: Boolean = true,
        movePhotos: Boolean = false
    ) {
        launchGuarded("Could not move wheelset") {
            val (result, targetPhotos) = withContext(Dispatchers.IO) {
                val moved = garageRepo.moveWheel(
                    sourceBikeId = sourceBikeId,
                    wheelId = wheelId,
                    targetBikeId = targetBikeId,
                    addAsSeparateSet = addAsSeparateSet,
                    movePhotos = movePhotos
                ) ?: return@withContext (null to emptyList<MechanicPhotoItem>())
                val resolvedPhotos = moved.targetBike.photos.mapNotNull { photo ->
                    garageRepo.resolvePhotoFile(photo)?.let {
                        MechanicPhotoItem(label = photo.kind.displayName, file = it)
                    }
                }
                moved to resolvedPhotos
            }
            if (result != null) {
                refreshBikes()
                _uiState.update { state ->
                    val viewingMovedWheel =
                        state.activeMechanicBikeId == sourceBikeId &&
                            state.activeMechanicWheelId == wheelId
                    val toast = "Moved ${result.movedWheel.displayHeading} to ${result.targetBike.name}"
                    if (viewingMovedWheel) {
                        val nextWheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(result.movedWheel)
                        state.copy(
                            activeMechanicBikeId = result.targetBike.id,
                            activeMechanicWheelId = nextWheelKey,
                            activeMechanicCard = MechanicCardFormatter.fromBikeWheel(
                                bike = result.targetBike,
                                wheel = result.movedWheel,
                                preferredSystem = state.preferredMeasurementSystem
                            ),
                            mechanicPhotos = targetPhotos,
                            statusToast = toast
                        )
                    } else {
                        state.copy(statusToast = toast)
                    }
                }
            }
        }
    }

    /**
     * Prepares the EXIF/GPS-stripped sample archive off the Main thread and emits a one-shot
     * share intent for the Activity to launch.
     */
    fun requestSampleExport(bike: BikeProfile, photo: BikePhotoRecord) {
        launchGuarded("Could not prepare sample") {
            val intent = withContext(Dispatchers.IO) {
                val file = garageRepo.resolvePhotoFile(photo) ?: return@withContext null
                val primaryWheel = bike.wheels.firstOrNull()
                TrainingSampleExporter.buildShareIntent(
                    context = getApplication(),
                    rawImageFile = file,
                    photoKind = photo.kind,
                    etrtoCode = primaryWheel?.etrtoCode,
                    bsdMm = primaryWheel?.bsdMm,
                    widthConfirmed = primaryWheel?.widthConfirmed ?: false,
                    rawText = photo.parsedRawText.ifBlank { primaryWheel?.sourceMarking.orEmpty() },
                    valveType = primaryWheel?.valveType ?: ValveType.UNKNOWN
                )
            }
            if (intent != null) {
                _uiState.update {
                    it.copy(
                        pendingShareIntent = intent,
                        statusToast = "Sharing the photo (no location), its size label, the text we read and today's date."
                    )
                }
            } else {
                _uiState.update { it.copy(statusToast = "Could not prepare photo export") }
            }
        }
    }

    fun exportGarageYamlToUri(uri: Uri) {
        launchGuarded("Could not export bikes") {
            val count = withContext(Dispatchers.IO) {
                val bikes = garageRepo.listBikes()
                val yaml = dev.sidewall.core.GarageYamlCodec.encode(bikes)
                val resolver = getApplication<Application>().contentResolver
                // Use "wt" so overwriting an existing shorter file always truncates cleanly on Android SAF.
                val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
                    ?: resolver.openOutputStream(uri)
                    ?: error("Could not open destination file")
                stream.use { out ->
                    out.write(yaml.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                bikes.size
            }
            _uiState.update { it.copy(statusToast = "Exported $count bike(s)") }
        }
    }

    fun shareGarageYaml() {
        launchGuarded("Could not share bikes") {
            val (yaml, count) = withContext(Dispatchers.IO) {
                val bikes = garageRepo.listBikes()
                dev.sidewall.core.GarageYamlCodec.encode(bikes) to bikes.size
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Sidewall bikes ($count)")
                putExtra(Intent.EXTRA_TEXT, yaml)
            }
            _uiState.update {
                it.copy(
                    pendingShareIntent = intent,
                    statusToast = "Sharing $count bike(s)"
                )
            }
        }
    }

    fun importGarageYamlFromUri(uri: Uri) {
        launchGuarded("Could not read backup") {
            val (text, fileName) = withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                val displayName = runCatching {
                    resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull() ?: uri.lastPathSegment
                val content = resolver.openInputStream(uri)?.use { input ->
                    val maxBytes = dev.sidewall.core.GarageYamlCodec.MAX_IMPORT_CHARS
                    val buffer = ByteArray(maxBytes + 1)
                    var offset = 0
                    while (offset < buffer.size) {
                        val read = input.read(buffer, offset, buffer.size - offset)
                        if (read <= 0) break
                        offset += read
                    }
                    if (offset > maxBytes) error("File is larger than 512 KB.")
                    String(buffer, 0, offset, Charsets.UTF_8)
                } ?: error("Could not read selected file")
                content to displayName
            }
            importGarageYamlText(text, sourceLabel = fileName)
        }
    }

    fun importGarageYamlText(yamlText: String, sourceLabel: String? = null) {
        launchGuarded("Could not read backup") {
            val existingBikes = _uiState.value.bikes
            val preview = withContext(Dispatchers.Default) {
                dev.sidewall.core.GarageYamlCodec.previewImport(yamlText, existingBikes, sourceLabel)
            }
            if (preview.items.isEmpty()) error("No bikes found in that backup.")
            _uiState.update { it.copy(pendingBackupPreview = preview, errorMessage = null) }
        }
    }

    fun confirmBackupImport(selectedIndices: Set<Int>) {
        val preview = _uiState.value.pendingBackupPreview ?: return
        val selected = preview.selectedBikes(selectedIndices)
        if (selected.isEmpty()) return
        launchGuarded("Could not import bikes") {
            val importedCount = withContext(Dispatchers.IO) {
                garageRepo.importBikes(selected)
            }
            refreshBikes()
            val warningCount = preview.warnings.size
            val suffix = if (warningCount > 0) " ($warningCount minor line(s) skipped)" else ""
            _uiState.update {
                it.copy(
                    pendingBackupPreview = null,
                    statusToast = "Imported $importedCount bike(s)$suffix"
                )
            }
        }
    }

    fun dismissBackupPreview() {
        _uiState.update { it.copy(pendingBackupPreview = null) }
    }

    fun downloadGeminiNano() {
        if (_uiState.value.isDownloadingGeminiNano) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingGeminiNano = true,
                    downloadBanner = "Requesting Gemini Nano from Android AICore..."
                )
            }
            try {
                coordinator.downloadGeminiNano().collect { msg ->
                    _uiState.update { it.copy(downloadBanner = msg) }
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(downloadBanner = "Gemini Nano download error: ${t.message ?: t.javaClass.simpleName}")
                }
            } finally {
                _uiState.update { it.copy(isDownloadingGeminiNano = false) }
                refreshStatuses()
            }
        }
    }

    @android.annotation.SuppressLint("UsableSpace")
    fun importLiteRtModel(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(downloadBanner = "Importing .litertlm model...") }
            try {
                coordinator.liteRtLm.unload()
                val destName = withContext(Dispatchers.IO) {
                    val modelsDir = coordinator.liteRtLm.modelsDir()
                    val resolver = getApplication<Application>().contentResolver
                    ModelImportPolicy.rejectionReason(UriBitmapDecoder.declaredSizeBytes(resolver, uri), modelsDir.usableSpace)
                        ?.let { error(it) }
                    val tmp = File(modelsDir, "custom_sidewall_vlm.litertlm.tmp")
                    val target = File(modelsDir, "custom_sidewall_vlm.litertlm")
                    try {
                        resolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(tmp).use { output ->
                                val copied = ModelImportPolicy.copyBounded(input, output)
                                if (copied < ModelImportPolicy.MIN_BYTES) error("That file is too small to be a model.")
                            }
                        } ?: error("Could not read selected model file")
                        if (!tmp.renameTo(target)) {
                            tmp.copyTo(target, overwrite = true)
                            tmp.delete()
                        }
                    } catch (t: Throwable) {
                        tmp.delete()
                        throw t
                    }
                    target.name
                }
                _uiState.update { it.copy(downloadBanner = "Imported $destName into local storage") }
                refreshStatuses()
            } catch (t: Throwable) {
                _uiState.update { it.copy(downloadBanner = "Model import failed: ${t.message}") }
            }
        }
    }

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
                    val passed = dev.sidewall.core.FixtureBenchmarkEvaluator.matches(fixture, outcome.analysis)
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

    private fun resolveTireOrRim(analysis: SidewallAnalysis, text: String): Pair<SidewallAnalysis, RimAnalysis?> =
        RimMarkingParser.resolveTireOrRim(analysis, text).let { it.analysis to it.rim }

    private suspend fun runScanOnBitmap(
        preparedBitmap: Bitmap,
        fixture: CanonicalFixture?,
        displayBitmap: Bitmap = preparedBitmap
    ) {
        val enhanced = withContext(Dispatchers.Default) {
            ImageEnhancer.enhanceEmbossedSidewall(preparedBitmap)
        }
        val outcome = coordinator.scan(
            rawBitmap = preparedBitmap,
            enhancedBitmap = enhanced,
            preferredEngine = _uiState.value.selectedEngine
        )
        val (resolvedAnalysis, rimFallback) = resolveTireOrRim(outcome.analysis, outcome.readResult.rawText)
        _uiState.update {
            it.copy(
                isScanning = false,
                capturedBitmap = displayBitmap,
                enhancedBitmap = outcome.enhancedBitmap,
                analysis = resolvedAnalysis,
                rimAnalysis = rimFallback,
                lastReadResult = outcome.readResult,
                manualText = outcome.readResult.rawText,
                activeFixture = fixture
            )
        }
    }

    private fun encodeJpeg(bitmap: Bitmap, quality: Int = 95): ByteArray =
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }

    private fun decodeOrientedBitmap(uri: Uri): Bitmap? =
        UriBitmapDecoder.decodeOriented(getApplication<Application>().contentResolver, uri)

    override fun onCleared() {
        super.onCleared()
        coordinator.close()
    }

    companion object {
        private const val PREFS_NAME = "sidewall_prefs"
        private const val KEY_MEASUREMENT_SYSTEM = "measurement_system"
    }
}
