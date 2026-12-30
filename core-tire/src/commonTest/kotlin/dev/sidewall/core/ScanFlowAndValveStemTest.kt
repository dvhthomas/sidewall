package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScanFlowAndValveStemTest {

    @Test
    fun `dunlop valve formats tube buying guide and DV brand codes`() {
        val analysis = HeuristicTireTextInterpreter().interpret("37-622")
        val tire = assertNotNull(analysis.primaryTire)
        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.DUNLOP
        )
        assertTrue(guide.askForLine.contains("Dunlop", ignoreCase = true))
        assertTrue(guide.valveStemGuidance.contains("Dunlop", ignoreCase = true))
        assertTrue(guide.commonCodes.any { it.contains("DV") })
    }

    @Test
    fun `preferred presta stem length overrides default range in buying guide and search query`() {
        val analysis = HeuristicTireTextInterpreter().interpret("28-622")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.FRENCH,
            rimDepthMm = 40,
            preferredStemLengthMm = 60
        )
        val guide = assertNotNull(card.tubeBuyingGuide)
        assertTrue(guide.askForLine.contains("60 mm stem"))
        assertTrue(card.shoppingSearchQuery.contains("60mm"))
        assertEquals(60, card.preferredStemLengthMm)
    }

    @Test
    fun `rim depth tier maps representative depth and stem lengths cleanly`() {
        assertEquals(RimDepthTier.STANDARD, RimDepthTier.fromRimDepthMm(22))
        assertEquals(RimDepthTier.DEEP, RimDepthTier.fromRimDepthMm(42))
        assertEquals(RimDepthTier.VERY_TALL, RimDepthTier.fromRimDepthMm(60))
        assertNull(RimDepthTier.fromRimDepthMm(null))
        assertEquals(48, RimDepthTier.STANDARD.recommendedStemMm)
        assertEquals(60, RimDepthTier.DEEP.recommendedStemMm)
        assertEquals(80, RimDepthTier.VERY_TALL.recommendedStemMm)
    }

    @Test
    fun `valve classification parser recognizes presta schrader dunlop and unknown`() {
        assertEquals(ValveType.PRESTA, ValveClassificationParser.parse("VALVE: PRESTA\nRIM: STANDARD").valveType)
        assertEquals(RimDepthTier.STANDARD, ValveClassificationParser.parse("VALVE: PRESTA\nRIM: STANDARD").suggestedRimDepthTier)
        assertEquals(ValveType.SCHRADER, ValveClassificationParser.parse("Schrader valve (car style)").valveType)
        assertEquals(ValveType.DUNLOP, ValveClassificationParser.parse("Dunlop / Woods valve").valveType)
        assertEquals(ValveType.UNKNOWN, ValveClassificationParser.parse("NO_VALVE_VISIBLE").valveType)
        assertEquals(RimDepthTier.DEEP, ValveClassificationParser.parse("PRESTA\nRIM: DEEP").suggestedRimDepthTier)
        assertEquals(RimDepthTier.VERY_TALL, ValveClassificationParser.parse("PRESTA\nRIM: VERY_TALL").suggestedRimDepthTier)
    }

    @Test
    fun `garage state engine updates valve type rim depth and stem length atomically`() {
        val initial = GarageStateEngine.saveBikeWheel(
            snapshot = BikeGarageSnapshot(),
            bikeId = null,
            bikeName = "Green Koga",
            wheel = WheelSpecRecord(
                id = "w1",
                position = WheelPosition.BOTH,
                etrtoWidthMm = 55,
                bsdMm = 622,
                sourceMarking = "55-622",
                valveType = ValveType.PRESTA
            ),
            nowEpochMs = 1000L,
            idGenerator = { "b1" }
        )

        val updated = assertNotNull(
            GarageStateEngine.updateWheelValveAndStem(
                snapshot = initial.snapshot,
                bikeId = "b1",
                wheelId = "w1",
                valveType = ValveType.PRESTA,
                rimDepthMm = 40,
                preferredStemLengthMm = 60,
                nowEpochMs = 2000L,
                idGenerator = { "gen" }
            )
        )
        val wheel = updated.bike.wheels.single()
        assertEquals(ValveType.PRESTA, wheel.valveType)
        assertEquals(40, wheel.rimDepthMm)
        assertEquals(60, wheel.preferredStemLengthMm)
    }

    @Test
    fun `garage state engine allows editing confirmed tire size`() {
        val initial = GarageStateEngine.saveBikeWheel(
            snapshot = BikeGarageSnapshot(),
            bikeId = null,
            bikeName = "Commuter",
            wheel = WheelSpecRecord(
                id = "w1",
                position = WheelPosition.BOTH,
                etrtoWidthMm = 35,
                bsdMm = 622,
                widthConfirmed = true,
                sourceMarking = "35-622",
                valveType = ValveType.PRESTA
            ),
            nowEpochMs = 1000L,
            idGenerator = { "b1" }
        )

        val updated = assertNotNull(
            GarageStateEngine.updateWheelTireSize(
                snapshot = initial.snapshot,
                bikeId = "b1",
                wheelId = "w1",
                widthMm = 37,
                bsdMm = 622,
                sourceMarking = "37-622",
                nowEpochMs = 2000L,
                idGenerator = { "gen" }
            )
        )
        val wheel = updated.bike.wheels.single()
        assertEquals(37, wheel.etrtoWidthMm)
        assertEquals(622, wheel.bsdMm)
        assertEquals("37-622", wheel.sourceMarking)
        assertTrue(wheel.widthConfirmed)
    }

    @Test
    fun `yaml codec round-trips dunlop valve and preferred stem length`() {
        val bike = BikeProfile(
            id = "b1",
            name = "Dutch Bike",
            wheels = listOf(
                WheelSpecRecord(
                    id = "w1",
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 47,
                    bsdMm = 622,
                    rimDepthMm = 40,
                    preferredStemLengthMm = 60,
                    sourceMarking = "47-622",
                    valveType = ValveType.DUNLOP
                )
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val yaml = GarageYamlCodec.encode(listOf(bike))
        val decoded = GarageYamlCodec.decode(yaml)
        val wheel = decoded.single().wheels.single()
        assertEquals(ValveType.DUNLOP, wheel.valveType)
        assertEquals(40, wheel.rimDepthMm)
        assertEquals(60, wheel.preferredStemLengthMm)
    }

    @Test
    fun `scan flow transitions through tire valve rim and allows quick skip to summary`() {
        val s0 = ScanFlowState()
        assertEquals(ScanFlowStep.TIRE, s0.step)

        val s1 = s0.advanceFromTire()
        assertEquals(ScanFlowStep.VALVE, s1.step)

        val s2 = s1.advanceFromValve()
        assertEquals(ScanFlowStep.RIM, s2.step)

        val s3 = s2.advanceFromRim()
        assertEquals(ScanFlowStep.SUMMARY, s3.step)

        // Back steps cleanly through wizard
        assertEquals(ScanFlowStep.RIM, s3.stepBack().step)
        assertEquals(ScanFlowStep.VALVE, s2.stepBack().step)
        assertEquals(ScanFlowStep.TIRE, s1.stepBack().step)

        // Quick 1-photo skip straight to summary
        val skipped = s0.skipToSummary()
        assertEquals(ScanFlowStep.SUMMARY, skipped.step)
    }
}
