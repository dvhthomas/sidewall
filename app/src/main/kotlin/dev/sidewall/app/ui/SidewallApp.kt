package dev.sidewall.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.sidewall.core.BikePhotoKind

@Composable
fun SidewallApp(viewModel: SidewallViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showSamplesSheet by rememberSaveable { mutableStateOf(false) }
    var showEngineSheet by rememberSaveable { mutableStateOf(false) }
    var showManualDialog by rememberSaveable { mutableStateOf(false) }
    var activeHelpTab by rememberSaveable { mutableStateOf<HelpTab?>(null) }
    var activeHelpTopicId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showBackupRestore by rememberSaveable { mutableStateOf(false) }
    var showSaveBikeDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pendingShareIntent) {
        val shareIntent = state.pendingShareIntent ?: return@LaunchedEffect
        viewModel.consumeShareIntent()
        context.startActivity(Intent.createChooser(shareIntent, "Share from Sidewall"))
    }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.analyzeGalleryUri(uri)
    }

    val bikePhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onBikePhotoPicked(uri)
    }

    val valveCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onValveCaptureFinished(success)
    }

    val valveGalleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachValveGalleryUri(uri)
    }

    val modelFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLiteRtModel(uri)
    }

    val yamlSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/yaml")
    ) { uri ->
        if (uri != null) viewModel.exportGarageYamlToUri(uri)
    }

    val yamlImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importGarageYamlFromUri(uri)
    }

    SidewallTheme {
        val mechanicCard = state.activeMechanicCard
        val analysis = state.analysis

        // Proper Android Back button / gesture navigation: Home (showGarage) is the root screen.
        BackHandler(
            enabled = showBackupRestore || showSettings || activeHelpTab != null || state.capturingRimSticker || mechanicCard != null || state.selectedBikeId != null || analysis != null || !state.showGarage
        ) {
            when {
                showBackupRestore -> showBackupRestore = false
                showSettings -> showSettings = false
                activeHelpTab != null -> {
                    activeHelpTab = null
                    activeHelpTopicId = null
                }
                state.capturingRimSticker -> viewModel.cancelRimStickerCapture()
                mechanicCard != null -> {
                    if (state.activeMechanicBikeId == null && analysis != null) {
                        viewModel.stepBackInScanFlow()
                    } else {
                        viewModel.closeMechanicCard()
                    }
                }
                state.selectedBikeId != null -> viewModel.closeBikeDetail()
                analysis != null -> viewModel.stepBackInScanFlow()
                !state.showGarage -> viewModel.openGarage()
            }
        }

        val selectedBike = state.selectedBikeId?.let { id -> state.bikes.firstOrNull { it.id == id } }

        val goHome: () -> Unit = {
            showBackupRestore = false
            showSettings = false
            activeHelpTab = null
            activeHelpTopicId = null
            viewModel.returnHome()
        }

        val openHelp: (HelpTab, String?) -> Unit = { tab, topicId ->
            activeHelpTab = tab
            activeHelpTopicId = topicId
        }

        when {
            showBackupRestore -> {
                BackupRestoreScreen(
                    bikeCount = state.bikes.size,
                    statusToast = state.statusToast,
                    pendingBackupPreview = state.pendingBackupPreview,
                    onBack = {
                        viewModel.dismissBackupPreview()
                        showBackupRestore = false
                    },
                    onGoHome = {
                        viewModel.dismissBackupPreview()
                        goHome()
                    },
                    onExportFile = { yamlSaveLauncher.launch("sidewall-bikes.yaml") },
                    onShareText = { viewModel.shareGarageYaml() },
                    onImportFile = {
                        yamlImportLauncher.launch(arrayOf("text/*", "application/x-yaml", "application/yaml", "*/*"))
                    },
                    onImportText = { viewModel.importGarageYamlText(it) },
                    onConfirmImport = { viewModel.confirmBackupImport(it) },
                    onDismissImportPreview = { viewModel.dismissBackupPreview() }
                )
            }

            showSettings -> {
                SettingsScreen(
                    selectedEngine = state.selectedEngine,
                    engineStatuses = state.engineStatuses,
                    activeModelLabel = state.selectedEngine.label,
                    downloadBanner = state.downloadBanner,
                    isDownloadingGeminiNano = state.isDownloadingGeminiNano,
                    sampleCount = state.sampleFixtures.size,
                    onBack = { showSettings = false },
                    onGoHome = goHome,
                    onOpenBackupRestore = { showBackupRestore = true },
                    onSelectEngine = { viewModel.selectEngine(it) },
                    onDownloadGeminiNano = { viewModel.downloadGeminiNano() },
                    onOpenAdvancedEngine = {
                        viewModel.refreshStatuses()
                        showEngineSheet = true
                    },
                    onOpenSamples = {
                        showSettings = false
                        showSamplesSheet = true
                    }
                )
            }

            activeHelpTab != null -> {
                SizingHelpScreen(
                    onBack = {
                        activeHelpTab = null
                        activeHelpTopicId = null
                    },
                    onGoHome = goHome,
                    initialTab = activeHelpTab!!,
                    initialTopicId = activeHelpTopicId,
                    onCheckWheelRim = { showManualDialog = true }
                )
            }

            state.capturingRimSticker -> {
                CameraScreen(
                    selectedEngine = state.selectedEngine,
                    isScanning = state.isScanning,
                    liveScanHint = state.liveScanHint,
                    scanTarget = dev.sidewall.core.ScanTarget.RIM_STICKER,
                    errorMessage = state.errorMessage,
                    sampleCount = state.sampleFixtures.size,
                    bikeCount = state.bikes.size,
                    onCaptureBitmap = { viewModel.analyzeCameraBitmap(it) },
                    onInspectLiveFrame = { viewModel.inspectLivePreviewFrame(it) },
                    onAcceptLiveLock = { raw -> viewModel.openLiveLockedSize(raw) },
                    onPickGallery = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenSamples = { showSamplesSheet = true },
                    onOpenEngineSettings = {
                        viewModel.refreshStatuses()
                        showEngineSheet = true
                    },
                    onOpenManualEntry = {
                        viewModel.cancelRimStickerCapture()
                        showManualDialog = true
                    },
                    onOpenGarage = { viewModel.cancelRimStickerCapture() },
                    onOpenFieldGuide = { openHelp(HelpTab.HOW_TO_SCAN, null) },
                    onDismissError = { viewModel.clearError() }
                )
            }

            mechanicCard != null -> {
                val savedBike = state.activeMechanicBikeId?.let { id -> state.bikes.firstOrNull { it.id == id } }
                val savedWheelId = state.activeMechanicWheelId
                val savedWheel = if (savedBike != null && savedWheelId != null) {
                    dev.sidewall.core.GarageStateEngine.findWheel(savedBike, savedWheelId)
                } else null
                ShowMechanicScreen(
                    card = mechanicCard,
                    photos = state.mechanicPhotos,
                    onBack = {
                        if (savedBike == null && analysis != null) {
                            viewModel.stepBackInScanFlow()
                        } else {
                            viewModel.closeMechanicCard()
                        }
                    },
                    onGoHome = { viewModel.returnHome() },
                    onOpenHelp = { openHelp(HelpTab.SIZING_BASICS, null) },
                    onOpenValveStemHelp = {
                        openHelp(HelpTab.SIZING_BASICS, dev.sidewall.core.SizingBasicsGuide.TOPIC_VALVE_STEM_LENGTH)
                    },
                    onOpenRimWidthHelp = {
                        openHelp(HelpTab.SIZING_BASICS, "rim-bead-width")
                    },
                    onOpenClearanceHelp = {
                        openHelp(HelpTab.SIZING_BASICS, "frame-fork-clearance")
                    },
                    savedBike = savedBike,
                    savedWheel = savedWheel,
                    onSelectWheel = savedBike?.let { bike ->
                        { wheel -> viewModel.openMechanicFromBike(bike, wheel) }
                    },
                    onSaveUnsavedToBike = if (savedBike == null && (analysis?.hasTireSize == true || state.rimAnalysis?.hasRimSize == true)) {
                        { showSaveBikeDialog = true }
                    } else null,
                    onScanAnotherWheel = {
                        viewModel.clearResult()
                        viewModel.closeGarage()
                    },
                    onRenameBike = savedBike?.let { bike -> { newName -> viewModel.renameBike(bike.id, newName) } },
                    onRenameWheel = if (savedBike != null && savedWheelId != null) {
                        { newLabel -> viewModel.renameWheel(savedBike.id, savedWheelId, newLabel) }
                    } else null,
                    onUpdateValve = if (savedBike != null && savedWheelId != null) {
                        { valve -> viewModel.updateWheelValve(savedBike.id, savedWheelId, valve) }
                    } else {
                        { valve -> viewModel.selectValveType(valve) }
                    },
                    onUpdateValveAndStem = if (savedBike != null && savedWheelId != null) {
                        { valve, depthMm, stemMm ->
                            viewModel.updateWheelValveAndStem(savedBike.id, savedWheelId, valve, depthMm, stemMm)
                        }
                    } else {
                        { valve, depthMm, stemMm ->
                            viewModel.updateDraftValveAndStem(valve, depthMm, stemMm)
                        }
                    },
                    onSnapValvePhoto = if (savedBike != null) {
                        { valveCameraLauncher.launch(viewModel.prepareValveCaptureUri(savedBike.id)) }
                    } else {
                        { valveCameraLauncher.launch(viewModel.prepareValveCaptureUri()) }
                    },
                    onPickValvePhoto = if (savedBike != null) {
                        {
                            viewModel.setPendingPhotoTarget(savedBike.id, BikePhotoKind.VALVE)
                            bikePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    } else {
                        {
                            valveGalleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    hasCapableVlm = state.hasCapableVlm,
                    isClassifyingValve = state.isClassifyingValve,
                    valveAiHint = state.valveAiHint,
                    onUpdateTireWidth = if (savedBike != null && savedWheelId != null) {
                        { widthMm -> viewModel.updateWheelWidth(savedBike.id, savedWheelId, widthMm) }
                    } else null,
                    onUpdateTireSize = if (savedBike != null && savedWheelId != null) {
                        { rawText -> viewModel.updateWheelTireSize(savedBike.id, savedWheelId, rawText) }
                    } else {
                        { rawText -> viewModel.analyzeManualInput(rawText) }
                    },
                    onUpdateWheelRim = if (savedBike != null && savedWheelId != null) {
                        { innerMm, depthMm -> viewModel.updateWheelRim(savedBike.id, savedWheelId, innerMm, depthMm) }
                    } else {
                        { innerMm, depthMm -> viewModel.updateDraftRimInfo(innerMm, depthMm) }
                    },
                    onScanRimPhoto = { viewModel.startRimStickerCapture() },
                    onAddRimPhoto = savedBike?.let { bike ->
                        {
                            viewModel.setPendingPhotoTarget(bike.id, BikePhotoKind.RIM)
                            bikePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    onUpdateWheelClearance = if (savedBike != null && savedWheelId != null) {
                        { gapMm, hasFenders ->
                            viewModel.updateWheelClearance(savedBike.id, savedWheelId, gapMm, hasFenders)
                        }
                    } else null,
                    onUpdateFrameClearance = savedBike?.let { bike ->
                        { gapMm -> viewModel.updateFrameClearance(bike.id, gapMm) }
                    },
                    onFixSize = if (savedBike == null) {
                        { showManualDialog = true }
                    } else null,
                    onDeleteWheel = if (savedBike != null && savedWheelId != null) {
                        { viewModel.deleteWheel(savedBike.id, savedWheelId) }
                    } else null,
                    onDeleteBike = savedBike?.let { bike -> { viewModel.deleteBike(bike.id) } },
                    otherBikes = savedBike?.let { bike -> state.bikes.filter { it.id != bike.id } }.orEmpty(),
                    onMoveWheelToBike = if (savedBike != null && savedWheelId != null) {
                        { targetBikeId, movePhotos ->
                            viewModel.moveWheel(
                                sourceBikeId = savedBike.id,
                                wheelId = savedWheelId,
                                targetBikeId = targetBikeId,
                                movePhotos = movePhotos
                            )
                        }
                    } else null,
                    statusToast = state.statusToast,
                    onSelectMeasurementSystem = { viewModel.selectMeasurementSystem(it) },
                    onShareCard = { viewModel.shareMechanicCard(mechanicCard) }
                )
            }

            selectedBike != null -> {
                BikeDetailScreen(
                    bike = selectedBike,
                    photoFiles = state.bikePhotoFiles,
                    statusToast = state.statusToast,
                    onBack = { viewModel.closeBikeDetail() },
                    onOpenHelp = { openHelp(HelpTab.SIZING_BASICS, null) },
                    onRenameBike = { newName -> viewModel.renameBike(selectedBike.id, newName) },
                    onUpdateFrameClearance = { gapMm -> viewModel.updateFrameClearance(selectedBike.id, gapMm) },
                    onUpdateWheelValve = { wheel, valve ->
                        val wheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(wheel)
                        viewModel.updateWheelValve(selectedBike.id, wheelKey, valve)
                    },
                    onUpdateWheelValveAndStem = { wheel, valve, depthMm, stemMm ->
                        val wheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(wheel)
                        viewModel.updateWheelValveAndStem(selectedBike.id, wheelKey, valve, depthMm, stemMm)
                    },
                    onSnapValvePhoto = {
                        valveCameraLauncher.launch(viewModel.prepareValveCaptureUri(selectedBike.id))
                    },
                    onScanTire = { viewModel.closeGarage() },
                    onDeleteBike = { viewModel.deleteBike(selectedBike.id) },
                    onShowMechanic = { wheel -> viewModel.openMechanicFromBike(selectedBike, wheel) },
                    onAddPhoto = { kind ->
                        viewModel.setPendingPhotoTarget(selectedBike.id, kind)
                        bikePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onExportSample = { photo -> viewModel.requestSampleExport(selectedBike, photo) },
                    onShareWheel = { wheel -> viewModel.shareBikeWheelCard(selectedBike, wheel) },
                    onRescanPhoto = { photo -> viewModel.rescanSavedBikePhoto(selectedBike, photo) },
                    rescanningPhotoId = state.rescanningPhotoId,
                    rescanComparison = state.pendingRescanComparison,
                    onSelectRescanTargetWheel = { wheelId -> viewModel.selectRescanTargetWheel(wheelId) },
                    onConfirmRescanUpdate = { viewModel.confirmRescanUpdate() },
                    onDismissRescanComparison = { viewModel.dismissRescanComparison() },
                    otherBikes = state.bikes.filter { it.id != selectedBike.id },
                    onMoveWheelToBike = { wheel, targetBikeId, movePhotos ->
                        val wheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(wheel)
                        viewModel.moveWheel(
                            sourceBikeId = selectedBike.id,
                            wheelId = wheelKey,
                            targetBikeId = targetBikeId,
                            movePhotos = movePhotos
                        )
                    }
                )
            }

            state.showGarage -> {
                if (state.bikesLoaded && state.bikes.isEmpty()) {
                    WelcomeScreen(
                        bikeCount = 0,
                        onStartScan = { viewModel.closeGarage() },
                        onOpenGarage = {},
                        onOpenSizingGuide = { openHelp(HelpTab.SIZING_BASICS, null) },
                        onOpenSettings = { showSettings = true }
                    )
                } else {
                    GarageScreen(
                        bikes = state.bikes,
                        photoFiles = state.bikePhotoFiles,
                        statusToast = state.statusToast,
                        onBack = { viewModel.closeGarage() },
                        onOpenBike = { bike ->
                            val primaryWheel = bike.wheels.firstOrNull()
                            if (primaryWheel != null) {
                                viewModel.openMechanicFromBike(bike, primaryWheel)
                            } else {
                                viewModel.openBikeDetail(bike.id)
                            }
                        },
                        onOpenHelp = { openHelp(HelpTab.SIZING_BASICS, null) },
                        onOpenHelpTopic = { topicId -> openHelp(HelpTab.SIZING_BASICS, topicId) },
                        onOpenSettings = { showSettings = true },
                        onShowMechanic = { bike, wheel -> viewModel.openMechanicFromBike(bike, wheel) },
                        onAddPhotoToBike = { bike, kind ->
                            viewModel.setPendingPhotoTarget(bike.id, kind)
                            bikePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onExportSample = { bike, photo -> viewModel.requestSampleExport(bike, photo) },
                        onRenameBike = { bike, newName -> viewModel.renameBike(bike.id, newName) },
                        onDeleteBike = { bike -> viewModel.deleteBike(bike.id) },
                        onRenameWheel = { bike, wheelId, newLabel -> viewModel.renameWheel(bike.id, wheelId, newLabel) },
                        onDeleteWheel = { bike, wheelId -> viewModel.deleteWheel(bike.id, wheelId) },
                        onUpdateWheelValve = { bike, wheel, valve ->
                            val wheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(wheel)
                            viewModel.updateWheelValve(bike.id, wheelKey, valve)
                        },
                        onUpdateWheelValveAndStem = { bike, wheel, valve, depthMm, stemMm ->
                            val wheelKey = dev.sidewall.core.GarageStateEngine.wheelKey(wheel)
                            viewModel.updateWheelValveAndStem(bike.id, wheelKey, valve, depthMm, stemMm)
                        },
                        onLookupSize = { typed -> viewModel.analyzeManualInput(typed) }
                    )
                }
            }

            analysis != null -> {
                ScanFlowScreen(
                    step = state.scanFlowStep,
                    analysis = analysis,
                    rimAnalysis = state.rimAnalysis,
                    capturedBitmap = state.capturedBitmap,
                    valveBitmap = state.valveBitmap,
                    selectedValveType = state.selectedValveType,
                    selectedRimInnerWidthMm = state.selectedRimInnerWidthMm,
                    selectedRimDepthMm = state.selectedRimDepthMm,
                    selectedStemLengthMm = state.selectedStemLengthMm,
                    hasCapableVlm = state.hasCapableVlm,
                    isScanning = state.isScanning,
                    isClassifyingValve = state.isClassifyingValve,
                    valveAiHint = state.valveAiHint,
                    preferredMeasurementSystem = state.preferredMeasurementSystem,
                    onBack = { viewModel.stepBackInScanFlow() },
                    onRetakeTire = { viewModel.clearResult() },
                    onEditSizeText = { viewModel.analyzeManualInput(it) },
                    onUpdateValveAndStem = { valve, depthMm, stemMm ->
                        viewModel.updateDraftValveAndStem(valve, depthMm, stemMm)
                    },
                    onSnapValvePhoto = { valveCameraLauncher.launch(viewModel.prepareValveCaptureUri()) },
                    onPickValvePhoto = {
                        valveGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onUpdateRimInfo = { innerMm, depthMm ->
                        viewModel.updateDraftRimInfo(innerMm, depthMm)
                    },
                    onScanRimPhoto = { viewModel.startRimStickerCapture() },
                    onAdvance = { viewModel.advanceScanFlowStep() },
                    onSkipToSummary = { viewModel.skipScanFlowToSummary() },
                    onOpenFullSizingGuide = { openHelp(HelpTab.SIZING_BASICS, null) }
                )
            }

            else -> {
                CameraScreen(
                    selectedEngine = state.selectedEngine,
                    isScanning = state.isScanning,
                    liveScanHint = state.liveScanHint,
                    errorMessage = state.errorMessage,
                    sampleCount = state.sampleFixtures.size,
                    bikeCount = state.bikes.size,
                    onCaptureBitmap = { viewModel.analyzeCameraBitmap(it) },
                    onInspectLiveFrame = { viewModel.inspectLivePreviewFrame(it) },
                    onAcceptLiveLock = { raw -> viewModel.openLiveLockedSize(raw) },
                    onPickGallery = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenSamples = { showSamplesSheet = true },
                    onOpenEngineSettings = {
                        viewModel.refreshStatuses()
                        showEngineSheet = true
                    },
                    onOpenManualEntry = { showManualDialog = true },
                    onOpenGarage = { viewModel.openGarage() },
                    onOpenFieldGuide = { openHelp(HelpTab.HOW_TO_SCAN, null) },
                    onDismissError = { viewModel.clearError() }
                )
            }
        }

        if (showSaveBikeDialog) {
            SaveToBikeDialog(
                existingBikes = state.bikes,
                defaultPhotoKind = if (state.rimAnalysis?.hasRimSize == true) BikePhotoKind.RIM else BikePhotoKind.SIDEWALL,
                defaultValve = state.selectedValveType,
                hasPhoto = state.capturedBitmap != null,
                onConfirm = { bikeId, bikeName, position, valve, photoKind, wheelLabel, addAsSeparateSet ->
                    if (valve != dev.sidewall.core.ValveType.UNKNOWN) {
                        viewModel.selectValveType(valve)
                    }
                    viewModel.saveCurrentResultToBike(
                        bikeId = bikeId,
                        bikeName = bikeName,
                        position = position,
                        valve = valve,
                        photoKind = photoKind,
                        wheelLabel = wheelLabel,
                        addAsSeparateSet = addAsSeparateSet
                    )
                    showSaveBikeDialog = false
                },
                onDismiss = { showSaveBikeDialog = false }
            )
        }

        if (showSamplesSheet) {
            ValidationBenchSheet(
                fixtures = state.sampleFixtures,
                benchmarkRows = state.benchmarkRows,
                isBenchmarking = state.isBenchmarking,
                selectedEngine = state.selectedEngine,
                onSelectFixture = { fixture ->
                    showSamplesSheet = false
                    viewModel.analyzeSampleFixture(fixture)
                },
                onRunAll = { viewModel.runAllCanonicalFixtures() },
                onDismiss = { showSamplesSheet = false }
            )
        }

        if (showEngineSheet) {
            EngineSettingsSheet(
                selectedEngine = state.selectedEngine,
                statuses = state.engineStatuses,
                downloadBanner = state.downloadBanner,
                isDownloadingGeminiNano = state.isDownloadingGeminiNano,
                onSelectEngine = { engine -> viewModel.selectEngine(engine) },
                onDownloadGeminiNano = { viewModel.downloadGeminiNano() },
                onImportLiteRtModel = { modelFilePicker.launch(arrayOf("*/*")) },
                onDismiss = { showEngineSheet = false }
            )
        }

        if (showManualDialog) {
            var typed by rememberSaveable { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showManualDialog = false },
                title = { Text("Type a Size") },
                text = {
                    Column {
                        Text(
                            "Type a tire or rim size (e.g. 37-622 or 700x28C).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = typed,
                            onValueChange = { typed = it },
                            placeholder = {
                                Text(
                                    text = "e.g. 37-622 or 700x35C",
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = typed.isNotBlank(),
                        onClick = {
                            viewModel.analyzeManualInput(typed)
                            showManualDialog = false
                        }
                    ) {
                        Text("Look up")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showManualDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}
