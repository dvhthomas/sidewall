package dev.sidewall.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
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
import java.io.File
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class SearchAndAlignmentUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val sampleWheel = WheelSpecRecord(
        id = "w-conti",
        label = "Continentals",
        position = WheelPosition.BOTH,
        etrtoWidthMm = 35,
        bsdMm = 622,
        innerRimWidthMm = null,
        sourceMarking = "35-622",
        valveType = ValveType.PRESTA
    )

    private val sampleBike = BikeProfile(
        id = "b-1",
        name = "My Bike",
        notes = "Daily commuter",
        maxFrameClearanceMm = 45,
        wheels = listOf(sampleWheel),
        photos = listOf(
            BikePhotoRecord(
                id = "p-1",
                kind = BikePhotoKind.SIDEWALL,
                relativeFileName = "sidewall.jpg",
                caption = "Rear tire",
                capturedAtEpochMs = 1_000L,
                parsedRawText = "CONTINENTAL 35-622"
            )
        ),
        createdAtEpochMs = 1_000L,
        updatedAtEpochMs = 2_000L
    )

    @Test
    @Config(sdk = [34], qualifiers = "w720dp-h720dp-xxhdpi")
    fun bikeDetailWheelPillsAreVerticallyAligned() {
        val validatedRimBike = sampleBike.copy(
            wheels = listOf(sampleWheel.copy(innerRimWidthMm = 19))
        )
        composeRule.setContent {
            SidewallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BikeDetailScreen(
                        bike = validatedRimBike,
                        photoFiles = emptyMap(),
                        statusToast = "Updated My Bike to 35-622",
                        onBack = {},
                        onRenameBike = {},
                        onDeleteBike = {},
                        onShowMechanic = {},
                        onAddPhoto = {},
                        onExportSample = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Capture a visual verification PNG in build/reports/ui-previews before asserting
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(decorView.width, decorView.height, Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread { decorView.draw(Canvas(bitmap)) }
        val outDir = File("build/reports/ui-previews").apply { mkdirs() }
        File(outDir, "verify-bike-detail-aligned.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()

        val tireBounds = composeRule.onNodeWithText("Tire 35-622", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val valveBounds = composeRule.onNodeWithText("Presta", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val rimBounds = composeRule.onNodeWithText("Rim 622×19", useUnmergedTree = true).getUnclippedBoundsInRoot()

        val tireCenterY = (tireBounds.top.value + tireBounds.bottom.value) / 2f
        val valveCenterY = (valveBounds.top.value + valveBounds.bottom.value) / 2f
        val rimCenterY = (rimBounds.top.value + rimBounds.bottom.value) / 2f

        assertTrue(
            "Expected Tire ($tireBounds, cY=$tireCenterY) and Presta ($valveBounds, cY=$valveCenterY) to be vertically centered on the same line (Rim=$rimBounds)",
            abs(tireCenterY - valveCenterY) <= 1.5f
        )
        assertTrue(
            "Expected Rim ($rimBounds, cY=$rimCenterY) and Presta ($valveBounds, cY=$valveCenterY) to be vertically centered on the same line",
            abs(rimCenterY - valveCenterY) <= 1.5f
        )
    }

    @Test
    fun wheelsetHidesInferredRimBadgeWhenOnlyTireWasScannedAndAllowsMovingToAnotherBike() {
        val otherBike = BikeProfile(
            id = "b-2",
            name = "Orange townie",
            wheels = emptyList(),
            createdAtEpochMs = 1_000L,
            updatedAtEpochMs = 2_000L
        )
        var movedTargetId: String? = null
        var movedPhotos: Boolean? = null

        composeRule.setContent {
            SidewallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BikeDetailScreen(
                        bike = sampleBike,
                        photoFiles = emptyMap(),
                        statusToast = null,
                        onBack = {},
                        onRenameBike = {},
                        onDeleteBike = {},
                        onShowMechanic = {},
                        onAddPhoto = {},
                        onExportSample = {},
                        otherBikes = listOf(otherBike),
                        onMoveWheelToBike = { _, targetId, movePhotos ->
                            movedTargetId = targetId
                            movedPhotos = movePhotos
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Tire badge is shown, but unvalidated inferred "Rim 622 mm" badge is NOT shown
        composeRule.onNodeWithText("Tire 35-622", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Rim 622 mm", useUnmergedTree = true).assertDoesNotExist()

        // Open Move dialog from the wheelset card
        composeRule.onNodeWithContentDescription("Move Continentals · Both Wheels to another bike").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Move to Another Bike").assertIsDisplayed()
        composeRule.onNodeWithText("Orange townie").assertIsDisplayed()
        composeRule.onNodeWithText("Also move 1 saved photo").assertIsDisplayed()
        composeRule.onNodeWithText("Move").performClick()
        composeRule.waitForIdle()

        assertEquals("b-2", movedTargetId)
        assertEquals(true, movedPhotos)
    }

    @Test
    fun showMechanicScreenMovesWheelToAnotherBikeAndMarksInferredRim() {
        val otherBike = BikeProfile(
            id = "b-2",
            name = "Orange townie",
            wheels = emptyList(),
            createdAtEpochMs = 1_000L,
            updatedAtEpochMs = 2_000L
        )
        val card = dev.sidewall.core.MechanicCardFormatter.fromBikeWheel(sampleBike, sampleWheel)
        var movedTargetId: String? = null
        var movedPhotos: Boolean? = null

        composeRule.setContent {
            SidewallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ShowMechanicScreen(
                        card = card,
                        photos = emptyList(),
                        onBack = {},
                        savedBike = sampleBike,
                        savedWheel = sampleWheel,
                        otherBikes = listOf(otherBike),
                        onMoveWheelToBike = { targetId, movePhotos ->
                            movedTargetId = targetId
                            movedPhotos = movePhotos
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Tire-only bike should not claim "RIM & REPLACEMENT TIRE"
        composeRule.onNodeWithText("RIM & REPLACEMENT TIRE").assertDoesNotExist()

        // Open overflow menu and choose "Move to another bike"
        composeRule.onNodeWithContentDescription("Manage saved bike").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Move to another bike").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Move to Another Bike").assertIsDisplayed()
        composeRule.onNodeWithText("Move").performClick()
        composeRule.waitForIdle()

        assertEquals("b-2", movedTargetId)
        assertEquals(true, movedPhotos)
    }

    @Test
    fun garageSearchFindsBikesWheelsStandardsGuidesAndHandlesNoMatches() {
        var openedBikeId: String? = null
        var openedMechanicWheelId: String? = null
        var lookedUpSize: String? = null
        var helpOpened = false

        composeRule.setContent {
            SidewallTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    GarageScreen(
                        bikes = listOf(sampleBike),
                        photoFiles = emptyMap(),
                        statusToast = null,
                        onBack = {},
                        onOpenBike = { openedBikeId = it.id },
                        onOpenHelp = { helpOpened = true },
                        onShowMechanic = { _, w -> openedMechanicWheelId = w.id },
                        onAddPhotoToBike = { _, _ -> },
                        onExportSample = { _, _ -> },
                        onLookupSize = { lookedUpSize = it }
                    )
                }
            }
        }

        // Open search from top bar
        composeRule.onNodeWithContentDescription("Search all data").performClick()
        composeRule.waitForIdle()

        // Search across bikes, wheelsets, and standards
        composeRule.onNodeWithText("Search bikes, tires, rims, valves, photos, sizes…")
            .performTextInput("35-622")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Bikes & Wheelsets (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Continentals · Both Wheels").performClick()
        assertEquals("w-conti", openedMechanicWheelId)

        // Tap bike card header to open bike detail
        composeRule.onNodeWithText("My Bike").performClick()
        assertEquals("b-1", openedBikeId)

        // Clear search and query a sizing guide topic
        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search bikes, tires, rims, valves, photos, sizes…")
            .performTextInput("dash code")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sizing Guide (1)").assertIsDisplayed()
        composeRule.onNodeWithText("The Two Numbers on Your Tire").performClick()
        assertTrue(helpOpened)

        // Clear search and query a non-existent string
        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search bikes, tires, rims, valves, photos, sizes…")
            .performTextInput("99-999")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("No matches for \"99-999\"").assertIsDisplayed()
        composeRule.onNodeWithText("Look up as size").performClick()
        assertEquals("99-999", lookedUpSize)
    }
}
