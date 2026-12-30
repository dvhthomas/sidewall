package dev.sidewall.app.ui

import dev.sidewall.core.LiveScanHint

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.SidewallParser
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelPosition
import dev.sidewall.core.WheelSpecRecord
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the actual Jetpack Compose screens headlessly via Robolectric Native Graphics
 * and writes PNG previews to build/reports/ui-previews (or -Dsidewall.preview.dir=...).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class ScreenPreviewRenderTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun outputDir(): File {
        val custom = System.getProperty("sidewall.preview.dir")?.takeIf { it.isNotBlank() }
        val dir = if (custom != null) File(custom) else File("build/reports/ui-previews")
        dir.mkdirs()
        return dir
    }

    private fun captureScreen(fileName: String) {
        composeRule.waitForIdle()
        val decorView = composeRule.activity.window.decorView
        val width = decorView.width
        val height = decorView.height
        assertTrue("Expected positive decorView size, got ${width}x${height}", width >= 300 && height >= 300)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread {
            val canvas = Canvas(bitmap)
            decorView.draw(canvas)
        }

        val outFile = File(outputDir(), fileName)
        outFile.outputStream().use { stream ->
            assertTrue("PNG compression failed for $fileName", bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        assertTrue("Expected non-empty PNG at ${outFile.absolutePath}", outFile.length() > 1_000L)
        bitmap.recycle()
    }

    @Test
    fun renderCameraPortrait() {
        composeRule.setContent {
            SidewallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CameraScreen(
                        selectedEngine = ReaderEngine.AUTO,
                        isScanning = false,
                        liveScanHint = LiveScanHint.SizeLocked("37-622", "37-622 700x35C"),
                        errorMessage = null,
                        sampleCount = 14,
                        bikeCount = 2,
                        onCaptureBitmap = {},
                        onInspectLiveFrame = {},
                        onAcceptLiveLock = {},
                        onPickGallery = {},
                        onOpenSamples = {},
                        onOpenEngineSettings = {},
                        onOpenManualEntry = {},
                        onOpenGarage = {},
                        onOpenFieldGuide = {},
                        onDismissError = {},
                        previewBackdrop = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF2B303A), Color(0xFF0E1014))
                                        )
                                    )
                            )
                        }
                    )
                }
            }
        }
        composeRule.onNodeWithText("Spotted 37-622", substring = true).assertIsDisplayed()
        captureScreen("01-camera-portrait.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w915dp-h412dp-land-xxhdpi")
    fun renderCameraLandscape() {
        composeRule.setContent {
            SidewallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CameraScreen(
                        selectedEngine = ReaderEngine.AUTO,
                        isScanning = false,
                        liveScanHint = LiveScanHint.TextSpotted,
                        errorMessage = null,
                        sampleCount = 14,
                        bikeCount = 2,
                        onCaptureBitmap = {},
                        onInspectLiveFrame = {},
                        onAcceptLiveLock = {},
                        onPickGallery = {},
                        onOpenSamples = {},
                        onOpenEngineSettings = {},
                        onOpenManualEntry = {},
                        onOpenGarage = {},
                        onOpenFieldGuide = {},
                        onDismissError = {},
                        previewBackdrop = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF2B303A), Color(0xFF0E1014))
                                        )
                                    )
                            )
                        }
                    )
                }
            }
        }
        composeRule.onNodeWithText("Text spotted", substring = true).assertIsDisplayed()
        captureScreen("02-camera-landscape.png")
    }

    @Test
    fun renderResultConfirmed() {
        val analysis = SidewallParser.analyze("37-622 700x35C 50-85 PSI")
        composeRule.setContent {
            SidewallTheme {
                ResultScreen(
                    analysis = analysis,
                    rimAnalysis = null,
                    readResult = null,
                    capturedBitmap = null,
                    enhancedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.PRESTA,
                    showEnhancedPreview = false,
                    isScanning = false,
                    selectedEngine = ReaderEngine.AUTO,
                    activeFixture = null,
                    statusToast = null,
                    errorMessage = null,
                    onBack = {},
                    onToggleEnhanced = {},
                    onRescan = {},
                    onOpenEngineSettings = {},
                    onEditText = {},
                    onOpenManualEntry = {},
                    onSelectValveType = {},
                    onSnapValvePhoto = {},
                    onPickValvePhoto = {},
                    onSaveToBike = {},
                    onShowMechanic = {},
                    onOpenFieldGuide = {},
                    onCheckRim = {}
                )
            }
        }
        composeRule.onAllNodesWithText("37-622", substring = true).onFirst().assertIsDisplayed()
        captureScreen("03-result-confirmed.png")
    }

    @Test
    fun renderResultBestGuess() {
        val analysis = SidewallParser.analyze("MAXXIS 52-SS9 NYLON")
        composeRule.setContent {
            SidewallTheme {
                ResultScreen(
                    analysis = analysis,
                    rimAnalysis = null,
                    readResult = null,
                    capturedBitmap = null,
                    enhancedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.SCHRADER,
                    showEnhancedPreview = false,
                    isScanning = false,
                    selectedEngine = ReaderEngine.AUTO,
                    activeFixture = null,
                    statusToast = null,
                    errorMessage = null,
                    onBack = {},
                    onToggleEnhanced = {},
                    onRescan = {},
                    onOpenEngineSettings = {},
                    onEditText = {},
                    onOpenManualEntry = {},
                    onSelectValveType = {},
                    onSnapValvePhoto = {},
                    onPickValvePhoto = {},
                    onSaveToBike = {},
                    onShowMechanic = {},
                    onOpenFieldGuide = {},
                    onCheckRim = {}
                )
            }
        }
        composeRule.onAllNodesWithText("52-559", substring = true).onFirst().assertIsDisplayed()
        captureScreen("04-result-best-guess.png")
    }

    @Test
    fun renderGarageMyBikes() {
        val bikes = sampleBikes()
        composeRule.setContent {
            SidewallTheme {
                GarageScreen(
                    bikes = bikes,
                    photoFiles = emptyMap(),
                    statusToast = null,
                    onBack = {},
                    onShowMechanic = { _, _ -> },
                    onAddPhotoToBike = { _, _ -> },
                    onExportSample = { _, _ -> },
                    onRenameBike = { _, _ -> },
                    onDeleteBike = {}
                )
            }
        }
        composeRule.onNodeWithText("My Bikes (2)").assertIsDisplayed()
        captureScreen("05-garage-my-bikes.png")
    }

    @Test
    fun renderShowMechanic() {
        val bike = sampleBikes().first()
        val wheel = bike.wheels.first().copy(rimDepthMm = 40, preferredStemLengthMm = 60, innerRimWidthMm = 19)
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel, dev.sidewall.core.MeasurementSystem.FRENCH)
        composeRule.setContent {
            SidewallTheme {
                ShowMechanicScreen(
                    card = card,
                    photos = emptyList(),
                    onBack = {},
                    savedBike = bike,
                    savedWheel = wheel,
                    onSelectWheel = {},
                    onUpdateValveAndStem = { _, _, _ -> },
                    onUpdateWheelRim = { _, _ -> },
                    onUpdateTireSize = {},
                    onUpdateFrameClearance = {},
                    onShareCard = {},
                    onRenameBike = {},
                    onRenameWheel = {},
                    onDeleteWheel = {},
                    onDeleteBike = {}
                )
            }
        }
        composeRule.onNodeWithText("Peter's bike").assertIsDisplayed()
        captureScreen("06-show-mechanic.png")
    }

    @Test
    fun renderResultRimFallback() {
        val analysis = SidewallParser.analyze("ETRTO 622-19 ALLOY 6061")
        val rimAnalysis = dev.sidewall.core.RimMarkingParser.analyze("ETRTO 622-19 ALLOY 6061")
        composeRule.setContent {
            SidewallTheme {
                ResultScreen(
                    analysis = analysis,
                    rimAnalysis = rimAnalysis,
                    readResult = null,
                    capturedBitmap = null,
                    enhancedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.PRESTA,
                    showEnhancedPreview = false,
                    isScanning = false,
                    selectedEngine = ReaderEngine.AUTO,
                    activeFixture = null,
                    statusToast = null,
                    errorMessage = null,
                    onBack = {},
                    onToggleEnhanced = {},
                    onRescan = {},
                    onOpenEngineSettings = {},
                    onEditText = {},
                    onOpenManualEntry = {},
                    onSelectValveType = {},
                    onSnapValvePhoto = {},
                    onPickValvePhoto = {},
                    onSaveToBike = {},
                    onShowMechanic = {},
                    onOpenFieldGuide = {},
                    onCheckRim = {}
                )
            }
        }
        composeRule.onAllNodesWithText("622", substring = true).onFirst().assertIsDisplayed()
        captureScreen("07-result-rim-fallback.png")
    }

    @Test
    fun renderSizingHelpBasics() {
        composeRule.setContent {
            SidewallTheme {
                SizingHelpScreen(onBack = {}, initialTab = HelpTab.SIZING_BASICS)
            }
        }
        composeRule.onNodeWithText("Help").assertIsDisplayed()
        Thread.sleep(250)
        composeRule.waitForIdle()
        captureScreen("08-help-sizing-basics.png")
    }

    @Test
    fun renderWelcomeFirstRun() {
        composeRule.setContent {
            SidewallTheme {
                WelcomeScreen(
                    bikeCount = 0,
                    onStartScan = {},
                    onOpenGarage = {},
                    onOpenSizingGuide = {}
                )
            }
        }
        composeRule.onNodeWithText("No bikes saved yet").assertIsDisplayed()
        composeRule.onNodeWithText("Scan Your First Tire").assertIsDisplayed()
        captureScreen("00-welcome-first-run.png")
    }

    @Test
    fun renderScanFlowStepsAndDarkUnifiedSummary() {
        val analysis = SidewallParser.analyze("55-622 700x55C 29x2.15")
        composeRule.setContent {
            SidewallTheme(darkTheme = true) {
                ScanFlowScreen(
                    step = dev.sidewall.core.ScanFlowStep.VALVE,
                    analysis = analysis,
                    rimAnalysis = null,
                    capturedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.PRESTA,
                    selectedRimInnerWidthMm = null,
                    selectedRimDepthMm = 40,
                    selectedStemLengthMm = 60,
                    hasCapableVlm = true,
                    isScanning = false,
                    isClassifyingValve = false,
                    valveAiHint = null,
                    preferredMeasurementSystem = dev.sidewall.core.MeasurementSystem.FRENCH,
                    onBack = {},
                    onRetakeTire = {},
                    onEditSizeText = {},
                    onUpdateValveAndStem = { _, _, _ -> },
                    onSnapValvePhoto = {},
                    onPickValvePhoto = {},
                    onUpdateRimInfo = { _, _ -> },
                    onScanRimPhoto = {},
                    onAdvance = {},
                    onSkipToSummary = {},
                    onOpenFullSizingGuide = {}
                )
            }
        }
        composeRule.onNodeWithText("Step 2 of 3 · Valve").assertIsDisplayed()
        captureScreen("09-scan-flow-step2-valve-dark.png")
    }

    @Test
    fun renderUnifiedBikeToTubeDark() {
        val bike = sampleBikes().first()
        val wheel = bike.wheels.first().copy(rimDepthMm = 40, preferredStemLengthMm = 60, innerRimWidthMm = 19)
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel, dev.sidewall.core.MeasurementSystem.FRENCH)
        composeRule.setContent {
            SidewallTheme(darkTheme = true) {
                ShowMechanicScreen(
                    card = card,
                    photos = emptyList(),
                    onBack = {},
                    savedBike = bike,
                    savedWheel = wheel,
                    onSelectWheel = {},
                    onUpdateValveAndStem = { _, _, _ -> },
                    onUpdateWheelRim = { _, _ -> },
                    onUpdateTireSize = {},
                    onUpdateFrameClearance = {},
                    onShareCard = {}
                )
            }
        }
        composeRule.onNodeWithText("INNER TUBE TO BUY").assertIsDisplayed()
        captureScreen("10-unified-bike-to-tube-dark.png")
    }

    @Test
    fun renderScanFlowStep2ValveLight() {
        val analysis = SidewallParser.analyze("37-622 700x35C")
        composeRule.setContent {
            SidewallTheme(darkTheme = false) {
                ScanFlowScreen(
                    step = dev.sidewall.core.ScanFlowStep.VALVE,
                    analysis = analysis,
                    rimAnalysis = null,
                    capturedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.PRESTA,
                    selectedRimInnerWidthMm = null,
                    selectedRimDepthMm = 40,
                    selectedStemLengthMm = 60,
                    hasCapableVlm = false,
                    isScanning = false,
                    isClassifyingValve = false,
                    valveAiHint = null,
                    preferredMeasurementSystem = dev.sidewall.core.MeasurementSystem.FRENCH,
                    onBack = {},
                    onRetakeTire = {},
                    onEditSizeText = {},
                    onUpdateValveAndStem = { _, _, _ -> },
                    onSnapValvePhoto = {},
                    onPickValvePhoto = {},
                    onUpdateRimInfo = { _, _ -> },
                    onScanRimPhoto = {},
                    onAdvance = {},
                    onSkipToSummary = {},
                    onOpenFullSizingGuide = {}
                )
            }
        }
        composeRule.onNodeWithText("Step 2 of 3 · Valve").assertIsDisplayed()
        captureScreen("09-scan-flow-step2-valve-light.png")
    }

    @Test
    fun renderShopOnlineSheet() {
        val bike = sampleBikes().first()
        val wheel = bike.wheels.first().copy(rimDepthMm = 40, preferredStemLengthMm = 60, innerRimWidthMm = 19)
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel, dev.sidewall.core.MeasurementSystem.FRENCH)
        composeRule.setContent {
            SidewallTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ShowMechanicScreen(
                        card = card,
                        photos = emptyList(),
                        onBack = {},
                        savedBike = bike,
                        savedWheel = wheel,
                        onSelectWheel = {},
                        onUpdateValveAndStem = { _, _, _ -> },
                        onUpdateWheelRim = { _, _ -> },
                        onUpdateTireSize = {},
                        onUpdateFrameClearance = {},
                        onShareCard = {}
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.36f)),
                        contentAlignment = androidx.compose.ui.Alignment.BottomCenter
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                topStart = 28.dp,
                                topEnd = 28.dp
                            ),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Box(modifier = Modifier.padding(top = 16.dp)) {
                                ShopOnlineSheetContent(
                                    card = card,
                                    countryCode = "US",
                                    onOpenUrl = {},
                                    onDismiss = {}
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("BikeTiresDirect").assertIsDisplayed()
        captureScreen("11-shop-online-sheet.png")
    }

    private fun sampleBikes(): List<BikeProfile> = listOf(
        BikeProfile(
            id = "bike-1",
            name = "Peter's bike",
            wheels = listOf(
                WheelSpecRecord(
                    id = "wheel-1",
                    label = "Road wheelset",
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 37,
                    bsdMm = 622,
                    widthConfirmed = true,
                    sourceMarking = "37-622 700x35C",
                    valveType = ValveType.PRESTA,
                    pressureSummary = "50–85 PSI (3.4–5.9 bar)"
                ),
                WheelSpecRecord(
                    id = "wheel-2",
                    label = "Gravel wheelset",
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 47,
                    bsdMm = 584,
                    widthConfirmed = true,
                    sourceMarking = "47-584 650x47B",
                    valveType = ValveType.PRESTA
                )
            ),
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_000_000L
        ),
        BikeProfile(
            id = "bike-2",
            name = "My green bike",
            wheels = listOf(
                WheelSpecRecord(
                    id = "wheel-3",
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 54,
                    bsdMm = 622,
                    widthConfirmed = true,
                    sourceMarking = "29x2.15 (54-622)",
                    valveType = ValveType.PRESTA
                )
            ),
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_000_000L
        )
    )
}
