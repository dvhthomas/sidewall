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
import dev.sidewall.core.MechanicCardFormatter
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
    fun showMechanicScreenAllowsSettingUnknownValveAndShowsActionableWidthAndClearance() {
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

        composeRule.setContent {
            SidewallTheme {
                ShowMechanicScreen(
                    card = card,
                    photos = emptyList(),
                    onBack = {},
                    savedBike = bike,
                    savedWheel = wheel,
                    onUpdateValve = { pickedValve = it },
                    onUpdateTireWidth = {},
                    onUpdateFrameClearance = {}
                )
            }
        }

        // Unconfirmed width pill & frame clearance CTA are both actionable
        composeRule.onNodeWithText("CHECK WIDTH · Set").assertIsDisplayed().assertHasClickAction()
        composeRule.onNodeWithText("Add clearance").performScrollTo().assertIsDisplayed().assertHasClickAction()

        // Valve prompt opens ValvePickerSheet and saves selection
        composeRule.onNodeWithText("Tap to pick Presta or Schrader").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pick your valve stem").assertIsDisplayed()
        composeRule.onNodeWithText("Schrader").performClick()
        composeRule.waitForIdle()
        assertEquals(ValveType.SCHRADER, pickedValve)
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
        composeRule.onNodeWithText("Pick your valve stem").assertIsDisplayed()
        composeRule.onNodeWithText("Presta").performClick()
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
}
