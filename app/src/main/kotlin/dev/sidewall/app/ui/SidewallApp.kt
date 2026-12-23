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
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.sidewall.core.BikePhotoKind

internal val SidewallDarkColors = darkColorScheme(
    primary = Color(0xFFD9F95B),
    onPrimary = Color(0xFF151908),
    primaryContainer = Color(0xFF243010),
    onPrimaryContainer = Color(0xFFECFF9E),
    secondary = Color(0xFF7FD4FF),
    onSecondary = Color(0xFF0A1D29),
    secondaryContainer = Color(0xFF173142),
    onSecondaryContainer = Color(0xFFD2F0FF),
    tertiary = Color(0xFFC5B3FF),
    onTertiary = Color(0xFF1E1433),
    background = Color(0xFF0E1014),
    surface = Color(0xFF15181F),
    surfaceVariant = Color(0xFF202530)
)

@Composable
fun SidewallApp(viewModel: SidewallViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showSamplesSheet by rememberSaveable { mutableStateOf(false) }
    var showEngineSheet by rememberSaveable { mutableStateOf(false) }
    var showManualDialog by rememberSaveable { mutableStateOf(false) }
    var activeHelpTab by rememberSaveable { mutableStateOf<HelpTab?>(null) }
    var showSaveBikeDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pendingShareIntent) {
        val shareIntent = state.pendingShareIntent ?: return@LaunchedEffect
        viewModel.consumeShareIntent()
        context.startActivity(Intent.createChooser(shareIntent, "Export EXIF-free training sample"))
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
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) viewModel.attachValveBitmap(bmp)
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

    MaterialTheme(colorScheme = SidewallDarkColors) {
        val mechanicCard = state.activeMechanicCard
        val analysis = state.analysis

        // Proper Android Back button / gesture navigation between state-driven screens
        BackHandler(enabled = activeHelpTab != null || mechanicCard != null || state.showGarage || analysis != null) {
            when {
                activeHelpTab != null -> activeHelpTab = null
                mechanicCard != null -> viewModel.closeMechanicCard()
                state.showGarage -> viewModel.closeGarage()
                analysis != null -> viewModel.clearResult()
            }
        }

        when {
            activeHelpTab != null -> {
                SizingHelpScreen(
                    onBack = { activeHelpTab = null },
                    initialTab = activeHelpTab!!,
                    activeModelLabel = state.selectedEngine.label,
                    sampleCount = state.sampleFixtures.size,
                    onCheckWheelRim = { showManualDialog = true },
                    onOpenAdvancedEngine = {
                        viewModel.refreshStatuses()
                        showEngineSheet = true
                    },
                    onOpenSamples = {
                        activeHelpTab = null
                        showSamplesSheet = true
                    }
                )
            }

            mechanicCard != null -> {
                ShowMechanicScreen(
                    card = mechanicCard,
                    photos = state.mechanicPhotos,
                    onBack = { viewModel.closeMechanicCard() }
                )
            }

            state.showGarage -> {
                GarageScreen(
                    bikes = state.bikes,
                    photoFiles = state.bikePhotoFiles,
                    statusToast = state.statusToast,
                    onBack = { viewModel.closeGarage() },
                    onShowMechanic = { bike, wheel -> viewModel.openMechanicFromBike(bike, wheel) },
                    onAddPhotoToBike = { bike, kind ->
                        viewModel.setPendingPhotoTarget(bike.id, kind)
                        bikePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onExportSample = { bike, photo -> viewModel.requestSampleExport(bike, photo) },
                    onRenameBike = { bike, newName -> viewModel.renameBike(bike.id, newName) },
                    onDeleteBike = { bike -> viewModel.deleteBike(bike.id) }
                )
            }

            analysis != null -> {
                ResultScreen(
                    analysis = analysis,
                    rimAnalysis = state.rimAnalysis,
                    readResult = state.lastReadResult,
                    capturedBitmap = state.capturedBitmap,
                    enhancedBitmap = state.enhancedBitmap,
                    valveBitmap = state.valveBitmap,
                    selectedValveType = state.selectedValveType,
                    showEnhancedPreview = state.showEnhancedPreview,
                    isScanning = state.isScanning,
                    selectedEngine = state.selectedEngine,
                    activeFixture = state.activeFixture,
                    statusToast = state.statusToast,
                    errorMessage = state.errorMessage,
                    onBack = { viewModel.clearResult() },
                    onToggleEnhanced = { viewModel.toggleEnhancedPreview() },
                    onRescan = { viewModel.rescanCurrentBitmap() },
                    onOpenEngineSettings = {
                        viewModel.refreshStatuses()
                        showEngineSheet = true
                    },
                    onEditText = { viewModel.analyzeManualInput(it) },
                    onOpenManualEntry = { showManualDialog = true },
                    onSelectValveType = { viewModel.selectValveType(it) },
                    onSnapValvePhoto = { valveCameraLauncher.launch(null) },
                    onPickValvePhoto = {
                        valveGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSaveToBike = { showSaveBikeDialog = true },
                    onShowMechanic = { viewModel.openMechanicFromCurrentResult() },
                    onOpenFieldGuide = { activeHelpTab = HelpTab.HOW_TO_SCAN },
                    onCheckRim = { showManualDialog = true },
                    onOpenSizingHelp = { activeHelpTab = HelpTab.SIZING_BASICS }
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
                    onOpenFieldGuide = { activeHelpTab = HelpTab.HOW_TO_SCAN },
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
                onConfirm = { bikeId, bikeName, position, valve, photoKind ->
                    viewModel.saveCurrentResultToBike(bikeId, bikeName, position, valve, photoKind)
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
                title = { Text("Type a Tire or Rim Size") },
                text = {
                    Column {
                        Text(
                            "Type any number you see on the tire (like 37-622, 700x28C, 26 x 1 3/8) or metal rim (like 622-19).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = typed,
                            onValueChange = { typed = it },
                            placeholder = { Text("e.g. 37-622, 700x35C, or 622-19") },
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
