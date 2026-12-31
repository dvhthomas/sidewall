package dev.sidewall.core

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GarageAndMechanicCardTest {

    @Test
    fun `formats Show Mechanic card from tire scan with shopping query and valve`() {
        val analysis = SidewallParser.analyze("37-622 700x35C 50-85 PSI")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            bikeName = "Peter's bike"
        )
        assertEquals("Peter's bike", card.title)
        assertEquals("37-622", card.primaryHeadline)
        assertTrue(card.secondaryLabel.contains("700"))
        assertTrue(card.widthConfirmed)
        assertEquals("Presta (SV)", card.valveLabel)
        assertTrue(card.tubeBoxLabels.isNotEmpty())
        assertEquals("700x35-45c Presta bike inner tube", card.shoppingSearchQuery)
        assertTrue(card.shopChecklistLines.any { it.contains("37-622") })
        assertNull(card.rimSummary)
        assertNull(card.frameClearanceSummary)
    }

    @Test
    fun `formats Show Mechanic card from wheel rim fallback with unconfirmed width warning`() {
        val rimAnalysis = RimMarkingParser.analyze("ETRTO 622x19C")
        val card = MechanicCardFormatter.fromRimAnalysis(
            rimAnalysis = rimAnalysis,
            valveType = ValveType.SCHRADER,
            bikeName = "My green bike"
        )
        assertEquals("My green bike", card.title)
        assertTrue(card.primaryHeadline.contains("622"))
        assertFalse(card.widthConfirmed)
        assertTrue(card.warnings.any { it.title.contains("width", ignoreCase = true) })
        assertTrue(card.replacementTireGuidance.contains("28"))
        assertEquals("700C Schrader bike inner tube", card.shoppingSearchQuery)
        assertTrue(card.shopChecklistLines.any { it.contains("622") })
    }

    @Test
    fun `formats Show Mechanic card from saved BikeProfile wheel record`() {
        val wheel = WheelSpecRecord(
            position = WheelPosition.REAR,
            etrtoWidthMm = 47,
            bsdMm = 559,
            widthConfirmed = true,
            sourceMarking = "47-559",
            valveType = ValveType.SCHRADER,
            pressureSummary = "45–70 PSI"
        )
        val bike = BikeProfile(
            id = "bike-1",
            name = "Kid's Trail Bike",
            wheels = listOf(wheel),
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 2000L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel)
        assertEquals("Kid's Trail Bike — Rear Wheel", card.title)
        assertEquals("47-559", card.primaryHeadline)
        assertTrue(card.tubeBoxLabels.any { it.contains("26") })
        assertTrue(card.shopChecklistLines.any { it.contains("45–70 PSI") })
    }

    @Test
    fun `sanitizes unsafe filenames against path traversal`() {
        assertEquals("peters_bike", GarageNaming.sanitizeFileComponent("Peter's bike"))
        assertEquals("safe_name", GarageNaming.sanitizeFileComponent("../../safe/name"))
        assertEquals("bike", GarageNaming.sanitizeFileComponent("   ///...  "))
    }

    @Test
    fun `serializes sync-ready BikeGarageSnapshot and privacy-safe TrainingSampleSidecar`() {
        val snapshot = BikeGarageSnapshot(
            schemaVersion = 1,
            bikes = listOf(
                BikeProfile(
                    id = "uuid-123",
                    name = "Peter's bike",
                    wheels = listOf(
                        WheelSpecRecord(
                            position = WheelPosition.BOTH,
                            etrtoWidthMm = 37,
                            bsdMm = 622,
                            sourceMarking = "37-622",
                            valveType = ValveType.PRESTA
                        )
                    ),
                    photos = listOf(
                        BikePhotoRecord(
                            id = "photo-1",
                            kind = BikePhotoKind.SIDEWALL,
                            relativeFileName = "photo-1.jpg",
                            capturedAtEpochMs = 1700000000000L,
                            parsedRawText = "37-622"
                        )
                    ),
                    createdAtEpochMs = 1700000000000L,
                    updatedAtEpochMs = 1700000005000L
                )
            )
        )
        val encoded = Json.encodeToString(BikeGarageSnapshot.serializer(), snapshot)
        val decoded = Json.decodeFromString(BikeGarageSnapshot.serializer(), encoded)
        assertEquals(snapshot, decoded)

        val sidecar = TrainingSampleSidecar(
            photoKind = BikePhotoKind.TUBE_BOX,
            etrtoCode = "37-622",
            bsdMm = 622,
            widthConfirmed = true,
            rawText = "700x35-43c",
            valveType = ValveType.PRESTA,
            exportedAtEpochMs = 1700000009000L
        )
        assertNull(sidecar.bikeLabel)
    }

    @Test
    fun `handles unparsed sidewall unparsed rim and rim-only saved bike wheel cleanly`() {
        val emptySidewall = MechanicCardFormatter.fromSidewallAnalysis(
            SidewallParser.analyze("CONTINENTAL MAX 80 PSI"),
            ValveType.UNKNOWN
        )
        assertEquals("Tire & Tube Card", emptySidewall.title)
        assertFalse(emptySidewall.widthConfirmed)
        assertTrue(emptySidewall.pressureLabel?.contains("80 PSI") == true)

        val emptyRim = MechanicCardFormatter.fromRimAnalysis(RimMarkingParser.analyze("NO RIM HERE"))
        assertEquals("Wheel Rim Card", emptyRim.title)
        assertFalse(emptyRim.widthConfirmed)

        val rimBike = BikeProfile(
            id = "bike-rim",
            name = "Commuter",
            wheels = listOf(
                WheelSpecRecord(
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = null,
                    bsdMm = 622,
                    innerRimWidthMm = 19,
                    widthConfirmed = false,
                    sourceMarking = "622x19C",
                    valveType = ValveType.PRESTA
                )
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val rimCard = MechanicCardFormatter.fromBikeWheel(rimBike, rimBike.wheels.first())
        assertEquals("Commuter", rimCard.title)
        assertFalse(rimCard.widthConfirmed)
        assertTrue(rimCard.primaryHeadline.contains("622"))
    }

    @Test
    fun `provides structured FieldGuidance tips including wet finger other tire and rim fallback`() {
        val tips = FieldGuidance.huntTips
        assertTrue(tips.size >= 4)
        assertTrue(tips.any { it.detail.contains("wet finger", ignoreCase = true) })
        assertTrue(tips.any { it.detail.contains("other tire", ignoreCase = true) })
        assertTrue(tips.any { it.detail.contains("rim", ignoreCase = true) })
        assertEquals(2, FieldGuidance.visualExamples.size)
    }

    @Test
    fun `carries ValveType on MechanicCardModel and respects confirmed width override on diameter-only wheel`() {
        val unknownCard = MechanicCardFormatter.fromSidewallAnalysis(
            SidewallParser.analyze("37-622"),
            ValveType.UNKNOWN
        )
        assertEquals(ValveType.UNKNOWN, unknownCard.valveType)

        val prestaCard = MechanicCardFormatter.fromRimAnalysis(
            RimMarkingParser.analyze("622x19C"),
            ValveType.PRESTA
        )
        assertEquals(ValveType.PRESTA, prestaCard.valveType)

        val confirmedWheel = WheelSpecRecord(
            id = "w-29er",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 42,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "29er",
            valveType = ValveType.SCHRADER
        )
        val bike = BikeProfile(
            id = "b-29er",
            name = "Commuter 29",
            wheels = listOf(confirmedWheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, confirmedWheel)
        assertEquals("42-622", card.primaryHeadline)
        assertTrue(card.widthConfirmed)
        assertEquals(ValveType.SCHRADER, card.valveType)
    }

    @Test
    fun `hides or marks inferred rim info unless rim width or rim photo validates it`() {
        val tireOnlyWheel = WheelSpecRecord(
            id = "w-tire",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 35,
            bsdMm = 622,
            innerRimWidthMm = null,
            widthConfirmed = true,
            sourceMarking = "35-622",
            valveType = ValveType.PRESTA
        )
        // Tire-only without rim photo: no rim badge on wheelset card, mechanic card marks rim inferred
        assertEquals(null, WheelRimDisplayPolicy.badgeText(tireOnlyWheel, hasRimPhoto = false))
        assertFalse(WheelRimDisplayPolicy.isRimValidated(tireOnlyWheel, hasRimPhoto = false))

        // With a saved rim photo: rim badge shown and mechanic card marks rim validated
        assertEquals("Rim 622 mm", WheelRimDisplayPolicy.badgeText(tireOnlyWheel, hasRimPhoto = true))
        assertTrue(WheelRimDisplayPolicy.isRimValidated(tireOnlyWheel, hasRimPhoto = true))

        // With measured internal rim width: validated even without rim photo
        val measuredRimWheel = tireOnlyWheel.copy(innerRimWidthMm = 19)
        assertEquals("Rim 622×19", WheelRimDisplayPolicy.badgeText(measuredRimWheel, hasRimPhoto = false))
        assertTrue(WheelRimDisplayPolicy.isRimValidated(measuredRimWheel, hasRimPhoto = false))

        // Diameter-only clue without confirmed tire width or rim photo: explicitly labeled inferred
        val diameterOnlyWheel = WheelSpecRecord(
            id = "w-diam",
            position = WheelPosition.BOTH,
            etrtoWidthMm = null,
            bsdMm = 622,
            innerRimWidthMm = null,
            widthConfirmed = false,
            sourceMarking = "29er"
        )
        assertEquals("Rim 622 mm (inferred)", WheelRimDisplayPolicy.badgeText(diameterOnlyWheel, hasRimPhoto = false))

        // MechanicCardFormatter marks rimValidated=false and says "Inferred" for tire-only bike
        val tireOnlyBike = BikeProfile(
            id = "b-tire",
            name = "Green public townie",
            wheels = listOf(tireOnlyWheel),
            photos = listOf(
                BikePhotoRecord(
                    id = "p-sidewall",
                    kind = BikePhotoKind.SIDEWALL,
                    relativeFileName = "townie_sidewall.jpg",
                    capturedAtEpochMs = 1L
                )
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val inferredCard = MechanicCardFormatter.fromBikeWheel(tireOnlyBike, tireOnlyWheel)
        assertFalse(inferredCard.rimValidated)
        assertNull(inferredCard.rimSummary)

        val bikeWithRimPhoto = tireOnlyBike.copy(
            photos = tireOnlyBike.photos + BikePhotoRecord(
                id = "p-rim",
                kind = BikePhotoKind.RIM,
                relativeFileName = "townie_rim.jpg",
                capturedAtEpochMs = 2L
            )
        )
        val validatedCard = MechanicCardFormatter.fromBikeWheel(bikeWithRimPhoto, tireOnlyWheel)
        assertTrue(validatedCard.rimValidated)
    }

    @Test
    fun inferFromTireExposesKnownRimDiameterAndExtraCertaintySuggestionWithoutFabricatingWidth() {
        val inferred622 = WheelRimDisplayPolicy.inferFromTire(622)
        assertEquals(622, inferred622.bsdMm)
        assertTrue(inferred622.wheelClass.contains("700C"))
        assertTrue(inferred622.summaryLine.contains("622 mm"))
        assertTrue(inferred622.summaryLine.contains("from tire", ignoreCase = true))
        assertTrue(inferred622.detailLine.contains("700C"))
        assertTrue(inferred622.addDetailsSuggestion.contains("scan", ignoreCase = true))
        assertTrue(inferred622.addDetailsSuggestion.contains("photo", ignoreCase = true))
        assertTrue(inferred622.addDetailsSuggestion.contains("type", ignoreCase = true))

        val inferredUnknown = WheelRimDisplayPolicy.inferFromTire(500)
        assertEquals(500, inferredUnknown.bsdMm)
        assertEquals("ISO 500 mm", inferredUnknown.wheelClass)

        // Tire-only analysis carries inferredRimInfo + bsdMm while keeping rimSummary null
        val analysis = SidewallParser.analyze("47-622")
        val tireCard = MechanicCardFormatter.fromSidewallAnalysis(analysis)
        assertEquals(622, tireCard.bsdMm)
        assertNotNull(tireCard.inferredRimInfo)
        assertEquals(622, tireCard.inferredRimInfo.bsdMm)
        assertNull(tireCard.rimSummary)
        assertFalse(tireCard.rimValidated)

        // Direct rim scan sets bsdMm and does not mark rim as merely inferred
        val rimAnalysis = RimMarkingParser.analyze("622x19C")
        val rimCard = MechanicCardFormatter.fromRimAnalysis(rimAnalysis)
        assertEquals(622, rimCard.bsdMm)
        assertNull(rimCard.inferredRimInfo)
        assertTrue(rimCard.rimValidated)
    }
}
