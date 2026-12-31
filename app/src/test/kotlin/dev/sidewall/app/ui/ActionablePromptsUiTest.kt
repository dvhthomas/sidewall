package dev.sidewall.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.MeasurementSystem
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.ScanFlowStep
import dev.sidewall.core.SidewallParser
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelPosition
import dev.sidewall.core.WheelSpecRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class ActionablePromptsUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun saveToBikeFormPromptsForValveAndCapturesSelection() {
        var selectedValve by mutableStateOf(ValveType.UNKNOWN)
        composeRule.setContent {
            SidewallTheme {
                SaveToBikeFormContent(
                    existingBikes = emptyList(),
                    selectedBikeId = null,
                    bikeName = "Orange townie",
                    targetBike = null,
                    selectedValve = selectedValve,
                    position = WheelPosition.BOTH,
                    wheelLabel = "",
                    addAsSeparateSet = false,
                    onSelectBike = {},
                    onBikeNameChange = {},
                    onSelectValve = { selectedValve = it },
                    onSelectPosition = {},
                    onWheelLabelChange = {},
                    onToggleSeparateSet = {}
                )
            }
        }
        composeRule.onNodeWithText("Check while you're by your bike", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Presta").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ValveType.PRESTA, selectedValve)
    }

    @Test
    fun showMechanicScreenAllowsSettingValveAndPrestaStemLengthAndShowsActionableWidthAndClearance() {
        val wheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = null,
            bsdMm = 622,
            innerRimWidthMm = 19,
            widthConfirmed = false,
            sourceMarking = "622x19C",
            valveType = ValveType.UNKNOWN
        )
        val bike = BikeProfile(
            id = "b-1",
            name = "Orange townie",
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel)
        var pickedValve: ValveType? = null
        var pickedRimDepth: Int? = null
        var pickedStemMm: Int? = null

        composeRule.setContent {
            SidewallTheme {
                ShowMechanicScreen(
                    card = card,
                    photos = emptyList(),
                    onBack = {},
                    savedBike = bike,
                    savedWheel = wheel,
                    onUpdateValveAndStem = { v, d, s ->
                        pickedValve = v
                        pickedRimDepth = d
                        pickedStemMm = s
                    },
                    onUpdateTireWidth = {},
                    onUpdateFrameClearance = {}
                )
            }
        }

        // Unconfirmed width CTA & per-wheelset frame clearance row are both actionable
        composeRule.onNodeWithText("Set width").assertIsDisplayed().assertHasClickAction()
        composeRule.onNodeWithText("Frame clearance (this wheel size)").assertIsDisplayed()

        // Valve & stem row opens interactive ValvePickerSheet and saves BOTH Presta + 60 mm stem!
        composeRule.onNodeWithText("Not set · tap to pick").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Valve & stem length").assertIsDisplayed()
        composeRule.onNodeWithText("Presta").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Deep rim").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save Presta (60 mm stem)").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ValveType.PRESTA, pickedValve)
        assertEquals(40, pickedRimDepth)
        assertEquals(60, pickedStemMm)
    }

    @Test
    fun bikeDetailScreenShowsScanButtonWhenEmpty() {
        var scanClicked = false
        val emptyBike = BikeProfile(
            id = "b-empty",
            name = "New Bike",
            wheels = emptyList(),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        composeRule.setContent {
            SidewallTheme {
                BikeDetailScreen(
                    bike = emptyBike,
                    photoFiles = emptyMap(),
                    statusToast = null,
                    onBack = {},
                    onRenameBike = {},
                    onDeleteBike = {},
                    onShowMechanic = {},
                    onAddPhoto = {},
                    onExportSample = {},
                    onScanTire = { scanClicked = true }
                )
            }
        }
        composeRule.onNodeWithText("Scan Tire").assertIsDisplayed().performClick()
        assertTrue(scanClicked)
    }

    @Test
    fun bikeDetailScreenAllowsSettingUnknownValveDirectly() {
        val wheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 37,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "37-622",
            valveType = ValveType.UNKNOWN
        )
        val bike = BikeProfile(
            id = "b-1",
            name = "Orange townie",
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        var pickedValve: ValveType? = null

        composeRule.setContent {
            SidewallTheme {
                BikeDetailScreen(
                    bike = bike,
                    photoFiles = emptyMap(),
                    statusToast = null,
                    onBack = {},
                    onRenameBike = {},
                    onDeleteBike = {},
                    onShowMechanic = {},
                    onAddPhoto = {},
                    onExportSample = {},
                    onUpdateWheelValve = { _, valve -> pickedValve = valve }
                )
            }
        }
        composeRule.onNodeWithText("Set valve").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Presta").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save Presta").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ValveType.PRESTA, pickedValve)
    }

    @Test
    fun garageScreenAllowsDirectValvePickingFromUnknownBadge() {
        val wheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 37,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "37-622",
            valveType = ValveType.UNKNOWN
        )
        val bike = BikeProfile(
            id = "b-1",
            name = "Orange townie",
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        var pickedValve: ValveType? = null

        composeRule.setContent {
            SidewallTheme {
                GarageScreen(
                    bikes = listOf(bike),
                    photoFiles = emptyMap(),
                    statusToast = null,
                    onBack = {},
                    onShowMechanic = { _, _ -> },
                    onAddPhotoToBike = { _, _ -> },
                    onExportSample = { _, _ -> },
                    onUpdateWheelValve = { _, _, valve -> pickedValve = valve }
                )
            }
        }

        composeRule.onNodeWithText("Set valve").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Valve & stem length").assertIsDisplayed()
        composeRule.onNodeWithText("Presta").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save Presta").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ValveType.PRESTA, pickedValve)
    }

    @Test
    fun resultScreenBestGuessPillOpensManualEntry() {
        val analysis = SidewallParser.analyze("MAXXIS 52-SS9 NYLON")
        var manualOpened = false

        composeRule.setContent {
            SidewallTheme {
                ResultScreen(
                    analysis = analysis,
                    rimAnalysis = null,
                    readResult = null,
                    capturedBitmap = null,
                    enhancedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.UNKNOWN,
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
                    onOpenManualEntry = { manualOpened = true },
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

        composeRule.onNodeWithText("Best guess · Fix").assertIsDisplayed().performClick()
        assertTrue(manualOpened)
    }

    @Test
    fun shopOnlineSheetSwitchesBetweenTubeAndTireAndLaunchesRegionalStore() {
        val wheel = WheelSpecRecord(
            id = "w-shop",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 37,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "37-622",
            valveType = ValveType.PRESTA,
            rimDepthMm = 40,
            preferredStemLengthMm = 60
        )
        val bike = BikeProfile(
            id = "b-shop",
            name = "Gravel Commuter",
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel)
        val openedUrls = mutableListOf<String>()

        composeRule.setContent {
            SidewallTheme {
                ShopOnlineSheet(
                    card = card,
                    countryCode = "US",
                    onOpenUrl = { openedUrls.add(it) },
                    onDismiss = {}
                )
            }
        }

        // Starts on Inner Tube with US regional stores visible
        composeRule.onNodeWithText("Shop Online").assertIsDisplayed()
        composeRule.onNodeWithText("Inner Tube").assertIsDisplayed()
        composeRule.onNodeWithText("Replacement Tire").assertIsDisplayed()
        composeRule.onNodeWithText("BikeTiresDirect").assertIsDisplayed()
        composeRule.onNodeWithText("REI").assertIsDisplayed()

        // Switch to Replacement Tire and tap BikeTiresDirect
        composeRule.onNodeWithText("Replacement Tire").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("BikeTiresDirect").performClick()
        composeRule.waitForIdle()

        assertEquals(1, openedUrls.size)
        assertTrue(openedUrls.first().startsWith("https://www.biketiresdirect.com/search?kw2="))
        assertTrue(openedUrls.first().contains("700+tire"))
    }

    @Test
    fun showMechanicScreenShowsInferredRimFromTireAndExtraCertaintyDialogActions() {
        val wheel = WheelSpecRecord(
            id = "w-koga",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 47,
            bsdMm = 622,
            innerRimWidthMm = null,
            rimDepthMm = null,
            widthConfirmed = true,
            sourceMarking = "47-622",
            valveType = ValveType.PRESTA
        )
        val bike = BikeProfile(
            id = "b-koga",
            name = "Touring Bike",
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel)
        var scannedRim = false
        var addedRimPhoto = false

        composeRule.setContent {
            SidewallTheme {
                ShowMechanicScreen(
                    card = card,
                    photos = emptyList(),
                    onBack = {},
                    savedBike = bike,
                    savedWheel = wheel,
                    onUpdateWheelRim = { _, _ -> },
                    onScanRimPhoto = { scannedRim = true },
                    onAddRimPhoto = { addedRimPhoto = true }
                )
            }
        }

        // Known rim diameter inferred from tire + extra-certainty suggestion are visible & clickable
        composeRule.onNodeWithText("622 mm rim (from tire)")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasClickAction()
        composeRule.onNodeWithText("Scan, photo, or type rim details to confirm")
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals(false, scannedRim)
        assertEquals(false, addedRimPhoto)
    }

    @Test
    fun wheelRimDetailsDialogContentShowsKnownInfoFromTireAndScanPhotoActions() {
        val inferred = dev.sidewall.core.WheelRimDisplayPolicy.inferFromTire(622)
        var scannedRim = false
        var addedRimPhoto = false

        composeRule.setContent {
            SidewallTheme {
                WheelRimDetailsDialogContent(
                    inferredRimInfo = inferred,
                    innerDraft = "",
                    depthDraft = "",
                    innerValid = true,
                    depthValid = true,
                    parsedDepth = null,
                    onInnerDraftChange = {},
                    onDepthDraftChange = {},
                    onScanRimPhoto = { scannedRim = true },
                    onAddRimPhoto = { addedRimPhoto = true }
                )
            }
        }

        composeRule.onNodeWithText("Known from tire: 622 mm", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Scan Rim Sticker").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Add Rim Photo").assertIsDisplayed().performClick()
        assertTrue(scannedRim)
        assertTrue(addedRimPhoto)
    }

    @Test
    fun scanFlowRimStepShowsKnownRimInfoInferredFromScannedTire() {
        val analysis = SidewallParser.analyze("47-622")
        composeRule.setContent {
            SidewallTheme {
                ScanFlowScreen(
                    step = ScanFlowStep.RIM,
                    analysis = analysis,
                    rimAnalysis = null,
                    capturedBitmap = null,
                    valveBitmap = null,
                    selectedValveType = ValveType.PRESTA,
                    selectedRimInnerWidthMm = null,
                    selectedRimDepthMm = null,
                    selectedStemLengthMm = null,
                    hasCapableVlm = false,
                    isScanning = false,
                    isClassifyingValve = false,
                    valveAiHint = null,
                    preferredMeasurementSystem = MeasurementSystem.ISO,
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

        composeRule.onNodeWithText("Known: 622 mm rim (from tire)").assertIsDisplayed()
        composeRule.onNodeWithText("Scan, photo, or type rim details to confirm").assertIsDisplayed()
    }
}
