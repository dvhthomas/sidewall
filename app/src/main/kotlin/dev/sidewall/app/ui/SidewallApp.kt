package dev.sidewall.app.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val SidewallDarkColors = darkColorScheme(
    primary = Color(0xFFD9F95B),
    onPrimary = Color(0xFF151908),
    primaryContainer = Color(0xFF243010),
    onPrimaryContainer = Color(0xFFECFF9E),
    secondary = Color(0xFF7FD4FF),
    secondaryContainer = Color(0xFF173142),
    onSecondaryContainer = Color(0xFFD2F0FF),
    background = Color(0xFF0E1014),
    surface = Color(0xFF15181F),
    surfaceVariant = Color(0xFF202530)
)

@Composable
fun SidewallApp(viewModel: SidewallViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showSamplesSheet by remember { mutableStateOf(false) }
    var showEngineSheet by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.analyzeGalleryUri(uri)
    }

    val modelFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLiteRtModel(uri)
    }

    MaterialTheme(colorScheme = SidewallDarkColors) {
        val analysis = state.analysis
        if (analysis != null) {
            ResultScreen(
                analysis = analysis,
                readResult = state.lastReadResult,
                capturedBitmap = state.capturedBitmap,
                enhancedBitmap = state.enhancedBitmap,
                showEnhancedPreview = state.showEnhancedPreview,
                isScanning = state.isScanning,
                selectedEngine = state.selectedEngine,
                activeFixture = state.activeFixture,
                onBack = { viewModel.clearResult() },
                onToggleEnhanced = { viewModel.toggleEnhancedPreview() },
                onRescan = { viewModel.rescanCurrentBitmap() },
                onOpenEngineSettings = {
                    viewModel.refreshStatuses()
                    showEngineSheet = true
                },
                onEditText = { viewModel.analyzeManualInput(it) }
            )
        } else {
            CameraScreen(
                selectedEngine = state.selectedEngine,
                isScanning = state.isScanning,
                sampleCount = state.sampleFixtures.size,
                onCaptureBitmap = { viewModel.analyzeCameraBitmap(it) },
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
                onOpenManualEntry = { showManualDialog = true }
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
            var typed by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showManualDialog = false },
                title = { Text("Enter Tire Sidewall Marking") },
                text = {
                    Column {
                        Text(
                            "Try ETRTO (37-622), French (700x28C, 650x42B), or Imperial (26 x 1 3/8, 28 x 1 1/2, 27 x 1 1/4).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = typed,
                            onValueChange = { typed = it },
                            placeholder = { Text("e.g. 26 x 1 3/8 or 47-622") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (typed.isNotBlank()) {
                                viewModel.analyzeManualInput(typed)
                                showManualDialog = false
                            }
                        }
                    ) {
                        Text("Decode")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showManualDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}
