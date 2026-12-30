package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BikeWheelTireModelTest {

    @Test
    fun `single scanned tire leaves rim and frame clearance empty with only inferred inner tube`() {
        val analysis = SidewallParser.analyze("35-622 700x35C")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            bikeName = "Green public townie"
        )

        assertNotNull(card.tubeBuyingGuide)
        assertNull(card.rimSummary, "Tire-only scan must not fabricate rim details")
        assertNull(card.frameClearanceSummary, "Tire-only scan must not fabricate frame clearance")
        assertNull(card.innerRimWidthMm)
        assertNull(card.rimDepthMm)
        assertNull(card.maxFrameClearanceMm)
        assertFalse(card.shopChecklistLines.any { it.contains("similar replacement widths", ignoreCase = true) })
        assertFalse(MechanicCardFormatter.buildShareText(card).contains("Replacement tire:", ignoreCase = true))
    }

    @Test
    fun `adding rim inner width and depth populates rim summary and auto-picks Presta stem length`() {
        val baseWheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 28,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "28-622",
            valveType = ValveType.PRESTA
        )
        val snapshot = BikeGarageSnapshot(
            bikes = listOf(
                BikeProfile(
                    id = "bike-1",
                    name = "Aero Road",
                    wheels = listOf(baseWheel),
                    createdAtEpochMs = 1L,
                    updatedAtEpochMs = 1L
                )
            )
        )

        val updated = requireNotNull(
            GarageStateEngine.updateWheelRim(
                snapshot = snapshot,
                bikeId = "bike-1",
                wheelId = "w-1",
                innerRimWidthMm = 21,
                rimDepthMm = 45,
                nowEpochMs = 2L
            )
        )
        val savedWheel = updated.bike.wheels.single()
        assertEquals(21, savedWheel.innerRimWidthMm)
        assertEquals(45, savedWheel.rimDepthMm)

        val card = MechanicCardFormatter.fromBikeWheel(updated.bike, savedWheel, MeasurementSystem.FRENCH)
        assertEquals(21, card.innerRimWidthMm)
        assertEquals(45, card.rimDepthMm)
        val rimSummary = requireNotNull(card.rimSummary)
        assertTrue(rimSummary.contains("622×21"), "Expected rim code in rimSummary: $rimSummary")
        assertTrue(rimSummary.contains("45 mm"), "Expected rim depth in rimSummary: $rimSummary")

        val guide = requireNotNull(card.tubeBuyingGuide)
        assertTrue(guide.askForLine.contains("60 mm stem"), "45 mm rim should recommend 60 mm stem: ${guide.askForLine}")
        assertTrue(guide.valveStemGuidance.contains("45 mm"), "Guidance should explain 45 mm rim fit: ${guide.valveStemGuidance}")
    }

    @Test
    fun `rim depth tiers map to 40-48mm 60mm 80mm and 80mm plus extender`() {
        assertEquals("40–48 mm stem", TubeBuyingGuideBuilder.recommendedPrestaStemLabel(null))
        assertEquals("40–48 mm stem", TubeBuyingGuideBuilder.recommendedPrestaStemLabel(24))
        assertEquals("60 mm stem", TubeBuyingGuideBuilder.recommendedPrestaStemLabel(40))
        assertEquals("80 mm stem", TubeBuyingGuideBuilder.recommendedPrestaStemLabel(58))
        assertEquals("80 mm stem + valve extender", TubeBuyingGuideBuilder.recommendedPrestaStemLabel(75))
    }

    @Test
    fun `bike frame clearance applies independently and combines with rim width when both exist`() {
        val wheel = WheelSpecRecord(
            id = "w-1",
            etrtoWidthMm = 35,
            bsdMm = 622,
            innerRimWidthMm = 19,
            widthConfirmed = true,
            sourceMarking = "35-622",
            valveType = ValveType.PRESTA
        )
        val bike = BikeProfile(
            id = "bike-1",
            name = "Commuter",
            maxFrameClearanceMm = 50,
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )

        val card = MechanicCardFormatter.fromBikeWheel(bike, wheel)
        assertEquals(50, card.maxFrameClearanceMm)
        assertNotNull(card.rimSummary)
        val clearanceSummary = requireNotNull(card.frameClearanceSummary)
        assertTrue(clearanceSummary.contains("50 mm"), "Expected measured gap in clearanceSummary: $clearanceSummary")
        assertTrue(clearanceSummary.contains("38") || clearanceSummary.contains("42"), "Expected safe max tire width: $clearanceSummary")
    }

    @Test
    fun `wheelset supports multiple tires and switching active tire preserves rim spec`() {
        val summer = TireMountRecord(
            id = "t-summer",
            label = "Summer",
            widthMm = 32,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "32-622",
            isMounted = true
        )
        val winter = TireMountRecord(
            id = "t-winter",
            label = "Winter studded",
            widthMm = 38,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "38-622",
            isMounted = false
        )
        val wheel = WheelSpecRecord(
            id = "w-1",
            etrtoWidthMm = 32,
            bsdMm = 622,
            innerRimWidthMm = 19,
            rimDepthMm = 24,
            widthConfirmed = true,
            sourceMarking = "32-622",
            valveType = ValveType.PRESTA,
            tires = listOf(summer)
        )
        val snapshot = BikeGarageSnapshot(
            bikes = listOf(
                BikeProfile(
                    id = "bike-1",
                    name = "All-Season",
                    wheels = listOf(wheel),
                    createdAtEpochMs = 1L,
                    updatedAtEpochMs = 1L
                )
            )
        )

        val added = requireNotNull(
            GarageStateEngine.addTireToWheel(
                snapshot = snapshot,
                bikeId = "bike-1",
                wheelId = "w-1",
                tire = winter,
                makeActive = true,
                nowEpochMs = 2L,
                idGenerator = { "gen-1" }
            )
        )
        val wAfterAdd = added.bike.wheels.single()
        assertEquals(2, wAfterAdd.effectiveTires.size)
        assertEquals(38, wAfterAdd.etrtoWidthMm)
        assertEquals("38-622", wAfterAdd.sourceMarking)
        assertEquals(19, wAfterAdd.innerRimWidthMm)
        assertEquals(24, wAfterAdd.rimDepthMm)

        val switched = requireNotNull(
            GarageStateEngine.selectActiveTire(
                snapshot = added.snapshot,
                bikeId = "bike-1",
                wheelId = "w-1",
                tireId = "t-summer",
                nowEpochMs = 3L
            )
        )
        val wAfterSwitch = switched.bike.wheels.single()
        assertEquals(32, wAfterSwitch.etrtoWidthMm)
        assertEquals("32-622", wAfterSwitch.sourceMarking)
        assertTrue(wAfterSwitch.effectiveTires.first { it.id == "t-summer" }.isMounted)
        assertFalse(wAfterSwitch.effectiveTires.first { it.id == "t-winter" }.isMounted)
    }

    @Test
    fun `legacy JSON snapshot without tires list migrates cleanly into effectiveTires`() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "bikes": [
                {
                  "id": "b1",
                  "name": "Legacy Bike",
                  "wheels": [
                    {
                      "id": "w1",
                      "position": "BOTH",
                      "etrtoWidthMm": 35,
                      "bsdMm": 622,
                      "widthConfirmed": true,
                      "sourceMarking": "35-622",
                      "valveType": "PRESTA"
                    }
                  ],
                  "photos": [],
                  "createdAtEpochMs": 1,
                  "updatedAtEpochMs": 1
                }
              ]
            }
        """.trimIndent()

        val decoded = GarageStateEngine.decodeSnapshot(legacyJson)
        val wheel = decoded.bikes.single().wheels.single()
        assertEquals(1, wheel.effectiveTires.size)
        assertEquals(35, wheel.activeTire?.widthMm)
        assertEquals(622, wheel.activeTire?.bsdMm)
        assertNull(wheel.innerRimWidthMm)
        assertNull(wheel.rimDepthMm)
    }

    @Test
    fun `YAML codec round-trips rim_depth_mm and multi-tire wheelset`() {
        val wheel = WheelSpecRecord(
            id = "w-1",
            label = "700c Set",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 32,
            bsdMm = 622,
            innerRimWidthMm = 21,
            rimDepthMm = 45,
            widthConfirmed = true,
            sourceMarking = "32-622",
            valveType = ValveType.PRESTA,
            tires = listOf(
                TireMountRecord(id = "t1", label = "Summer", widthMm = 32, bsdMm = 622, sourceMarking = "32-622", isMounted = true),
                TireMountRecord(id = "t2", label = "Gravel", widthMm = 40, bsdMm = 622, sourceMarking = "40-622", isMounted = false)
            )
        )
        val bike = BikeProfile(
            id = "b-1",
            name = "Gravel Bike",
            maxFrameClearanceMm = 54,
            wheels = listOf(wheel),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )

        val yaml = GarageYamlCodec.encode(listOf(bike))
        assertTrue(yaml.contains("rim_depth_mm: 45"), "Expected rim_depth_mm in YAML:\n$yaml")
        val decoded = GarageYamlCodec.decode(yaml).single()
        val decodedWheel = decoded.wheels.single()
        assertEquals(21, decodedWheel.innerRimWidthMm)
        assertEquals(45, decodedWheel.rimDepthMm)
        assertEquals(54, decoded.maxFrameClearanceMm)
        assertEquals(2, decodedWheel.effectiveTires.size)
        assertEquals(32, decodedWheel.activeTire?.widthMm)
    }

    @Test
    fun `removing active tire promotes next tire and removing last tire clears width`() {
        val t1 = TireMountRecord(id = "t1", widthMm = 32, bsdMm = 622, sourceMarking = "32-622", isMounted = true)
        val t2 = TireMountRecord(id = "t2", widthMm = 38, bsdMm = 622, sourceMarking = "38-622", isMounted = false)
        val wheel = WheelSpecRecord(
            id = "w1",
            etrtoWidthMm = 32,
            bsdMm = 622,
            innerRimWidthMm = 19,
            sourceMarking = "32-622",
            tires = listOf(t1, t2)
        )
        val snap = BikeGarageSnapshot(
            bikes = listOf(BikeProfile("b1", "Bike", wheels = listOf(wheel), createdAtEpochMs = 1L, updatedAtEpochMs = 1L))
        )

        val afterFirst = requireNotNull(GarageStateEngine.removeTireFromWheel(snap, "b1", "w1", "t1", nowEpochMs = 2L))
        val w1 = afterFirst.bike.wheels.single()
        assertEquals(1, w1.tires.size)
        assertEquals(38, w1.etrtoWidthMm)
        assertTrue(w1.tires.single().isMounted)

        val afterLast = requireNotNull(GarageStateEngine.removeTireFromWheel(afterFirst.snapshot, "b1", "w1", "t2", nowEpochMs = 3L))
        val w2 = afterLast.bike.wheels.single()
        assertTrue(w2.tires.isEmpty())
        assertNull(w2.etrtoWidthMm)
        assertFalse(w2.widthConfirmed)
    }

    @Test
    fun `Presta valveStemGuidance covers every rim depth tier and share text includes rim and clearance`() {
        assertTrue(TubeBuyingGuideBuilder.valveStemGuidance(ValveType.PRESTA, 24).contains("40–48"))
        assertTrue(TubeBuyingGuideBuilder.valveStemGuidance(ValveType.PRESTA, 42).contains("60 mm"))
        assertTrue(TubeBuyingGuideBuilder.valveStemGuidance(ValveType.PRESTA, 58).contains("80 mm"))
        assertTrue(TubeBuyingGuideBuilder.valveStemGuidance(ValveType.PRESTA, 75).contains("extender"))

        val depthOnlyWheel = WheelSpecRecord(
            id = "w-depth",
            etrtoWidthMm = 28,
            bsdMm = 622,
            rimDepthMm = 50,
            sourceMarking = "28-622",
            valveType = ValveType.PRESTA
        )
        assertTrue(depthOnlyWheel.hasRimDetails)
        assertEquals("Rim 50 mm tall", WheelRimDisplayPolicy.badgeText(depthOnlyWheel, hasRimPhoto = false))

        val bike = BikeProfile(
            id = "b-share",
            name = "Fast Road",
            maxFrameClearanceMm = 44,
            wheels = listOf(depthOnlyWheel.copy(innerRimWidthMm = 21)),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, bike.wheels.single())
        val shareText = MechanicCardFormatter.buildShareText(card, shoppingUrl = "https://example.com/tube")
        assertTrue(shareText.contains("Wheel rim:"))
        assertTrue(shareText.contains("Frame clearance:"))
        assertTrue(shareText.contains("https://example.com/tube"))
    }

    @Test
    fun `YAML codec round-trips multi-tire position pressure and marking fields`() {
        val wheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 35,
            bsdMm = 622,
            innerRimWidthMm = 19,
            rimDepthMm = 30,
            sourceMarking = "35-622",
            valveType = ValveType.SCHRADER,
            tires = listOf(
                TireMountRecord(
                    id = "t1",
                    label = "Front",
                    position = WheelPosition.FRONT,
                    widthMm = 35,
                    bsdMm = 622,
                    sourceMarking = "35-622",
                    pressureSummary = "60 PSI",
                    isMounted = true
                ),
                TireMountRecord(
                    id = "t2",
                    label = "Rear",
                    position = WheelPosition.REAR,
                    widthMm = 38,
                    bsdMm = 622,
                    sourceMarking = "38-622",
                    pressureSummary = "55 PSI",
                    isMounted = false
                )
            )
        )
        val yaml = GarageYamlCodec.encode(
            listOf(BikeProfile("b1", "Commuter", wheels = listOf(wheel), createdAtEpochMs = 1L, updatedAtEpochMs = 1L))
        )
        val decoded = GarageYamlCodec.decode(yaml).single().wheels.single()
        assertEquals(2, decoded.tires.size)
        assertEquals(WheelPosition.FRONT, decoded.tires[0].position)
        assertEquals("60 PSI", decoded.tires[0].pressureSummary)
        assertEquals(WheelPosition.REAR, decoded.tires[1].position)
        assertFalse(decoded.tires[1].isMounted)
    }

    @Test
    fun `stores independent frame clearance and fenders per wheelset for different wheel sizes`() {
        val wheel650b = WheelSpecRecord(
            id = "w-650b",
            label = "27.5\" touring",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 65,
            bsdMm = 584,
            sourceMarking = "65-584",
            valveType = ValveType.PRESTA
        )
        val wheel700c = WheelSpecRecord(
            id = "w-700c",
            label = "29\" / 700c road",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 55,
            bsdMm = 622,
            sourceMarking = "55-622",
            valveType = ValveType.PRESTA
        )
        val initial = BikeGarageSnapshot(
            bikes = listOf(
                BikeProfile(
                    id = "b-koga",
                    name = "KOGA WorldTraveller",
                    wheels = listOf(wheel650b, wheel700c),
                    createdAtEpochMs = 1L,
                    updatedAtEpochMs = 1L
                )
            )
        )

        val step1 = GarageStateEngine.updateWheelClearance(
            snapshot = initial,
            bikeId = "b-koga",
            wheelId = "w-650b",
            maxFrameClearanceMm = 80,
            hasFendersOrRack = true,
            nowEpochMs = 2L
        )!!
        val step2 = GarageStateEngine.updateWheelClearance(
            snapshot = step1.snapshot,
            bikeId = "b-koga",
            wheelId = "w-700c",
            maxFrameClearanceMm = 64,
            hasFendersOrRack = true,
            nowEpochMs = 3L
        )!!

        val bike = step2.bike
        val card650b = MechanicCardFormatter.fromBikeWheel(bike, bike.wheels[0])
        val card700c = MechanicCardFormatter.fromBikeWheel(bike, bike.wheels[1])

        assertEquals(80, card650b.maxFrameClearanceMm)
        assertTrue(card650b.hasFendersOrRack)
        val summary650b = requireNotNull(card650b.frameClearanceSummary)
        assertTrue(summary650b.contains("with fenders/rack"))
        assertTrue(summary650b.contains("72 mm"))

        assertEquals(64, card700c.maxFrameClearanceMm)
        assertTrue(card700c.hasFendersOrRack)
        assertTrue(requireNotNull(card700c.frameClearanceSummary).contains("56 mm"))
    }
}
