package dev.sidewall.core

import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SidewallParserTest {

    @Test
    fun `parses clear ETRTO and French road markings`() {
        val result = SidewallParser.analyze("Continental GRAND PRIX 4 SEASON 28-622 / 700x28C Vectran")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(28, tire.widthMm)
        assertEquals(622, tire.bsdMm)
        assertEquals("28-622", tire.etrtoCode)
        assertEquals("700×28C", tire.equivalentLabels.french)
        assertTrue(result.tubeRecommendations.any { it.boxLabel.contains("25–32c") })
    }

    @Test
    fun `parses French 650B and links to 27_5 inch tubes`() {
        val result = SidewallParser.analyze("PANARACER GRAVELKING 650x48B")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(48, tire.widthMm)
        assertEquals(584, tire.bsdMm)
        assertTrue(tire.equivalentLabels.imperial.contains("27.5"))
        assertTrue(result.tubeRecommendations.any { it.boxLabel.contains("27.5 × 1.75–2.125") })
    }

    @Test
    fun `parses French 650C triathlon and warns against 650B confusion`() {
        val result = SidewallParser.analyze("650x23C")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(23, tire.widthMm)
        assertEquals(571, tire.bsdMm)
        assertTrue(result.warnings.any { it.title.contains("650C") })
        assertTrue(result.tubeRecommendations.any { it.boxLabel.contains("650C") })
    }

    @Test
    fun `distinguishes fractional 26x1_3_8 ISO 590 from decimal 26x1_75 ISO 559`() {
        val fractional = SidewallParser.analyze("26 x 1 3/8")
        val fracTire = assertNotNull(fractional.primaryTire)
        assertEquals(590, fracTire.bsdMm)
        assertEquals(37, fracTire.widthMm)
        assertTrue(fractional.warnings.any { it.title.contains("590") && it.title.contains("597") })
        assertTrue(fractional.tubeRecommendations.any { it.boxLabel.contains("26 × 1⅜") })

        val decimal = SidewallParser.analyze("26 x 1.75")
        val decTire = assertNotNull(decimal.primaryTire)
        assertEquals(559, decTire.bsdMm)
        assertEquals(44, decTire.widthMm)
        assertTrue(decimal.tubeRecommendations.any { it.boxLabel.contains("26 × 1.50–1.75") })
    }

    @Test
    fun `distinguishes Schwinn S-7 26x1_3_4 ISO 571 from decimal 26x1_75 ISO 559`() {
        val schwinn = SidewallParser.analyze("26 × 1¾")
        val tire = assertNotNull(schwinn.primaryTire)
        assertEquals(571, tire.bsdMm)
        assertTrue(schwinn.warnings.any { it.title.contains("Schwinn S-7") })
    }

    @Test
    fun `distinguishes 28x1_1_2 700B Roadster ISO 635 from 700C ISO 622`() {
        val roadster = SidewallParser.analyze("28 x 1½")
        val tire = assertNotNull(roadster.primaryTire)
        assertEquals(635, tire.bsdMm)
        assertEquals(40, tire.widthMm)
        assertTrue(roadster.warnings.any { it.title.contains("635") })
        assertTrue(roadster.tubeRecommendations.any { it.boxLabel.contains("635") })
        // Also recommends 700C stretch alias
        assertTrue(roadster.tubeRecommendations.any { it.fitQuality == TubeFitQuality.COMPATIBLE_ALIAS })
    }

    @Test
    fun `parses German 3-part fractional notation 28 x 1 5_8 x 1 3_8`() {
        val result = SidewallParser.analyze("28 x 1⅝ x 1⅜")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(37, tire.widthMm)
        assertEquals(622, tire.bsdMm)
    }

    @Test
    fun `parses vintage 27x1_1_4 ISO 630 and suggests 700C compatible tube`() {
        val result = SidewallParser.analyze("27 x 1 1/4 INFLATE TO 90 PSI")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(32, tire.widthMm)
        assertEquals(630, tire.bsdMm)
        assertEquals(90, result.pressure?.maxPsi)
        assertTrue(result.tubeRecommendations.any { it.boxLabel.contains("27 ×") })
        assertTrue(result.tubeRecommendations.any { it.fitQuality == TubeFitQuality.COMPATIBLE_ALIAS && it.boxLabel.contains("700") })
    }

    @Test
    fun `distinguishes Brompton 16x1_3_8 ISO 349 from kids 16x1_75 ISO 305`() {
        val brompton = SidewallParser.analyze("16 x 1 3/8")
        assertEquals(349, brompton.primaryTire?.bsdMm)
        assertTrue(brompton.warnings.any { it.title.contains("Brompton") })

        val kids = SidewallParser.analyze("16 x 1.75")
        assertEquals(305, kids.primaryTire?.bsdMm)
    }

    @Test
    fun `distinguishes BMX race 20x1_3_8 ISO 451 from standard 20x2_0 ISO 406`() {
        val race = SidewallParser.analyze("20 x 1 3/8")
        assertEquals(451, race.primaryTire?.bsdMm)
        assertTrue(race.warnings.any { it.title.contains("451") })

        val standard = SidewallParser.analyze("20 x 2.0")
        assertEquals(406, standard.primaryTire?.bsdMm)
    }

    @Test
    fun `handles Euro cyclocross hybrid notation 28x33`() {
        val result = SidewallParser.analyze("Challenge LIMUS 320 TPI 28\"x33 1.6-6 BAR 23-90 PSI")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(33, tire.widthMm)
        assertEquals(622, tire.bsdMm)
        assertEquals(23, result.pressure?.minPsi)
        assertEquals(90, result.pressure?.maxPsi)
    }

    @Test
    fun `handles OCR noise like O instead of 0`() {
        val result = SidewallParser.analyze("7OOx28C 28-622")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(28, tire.widthMm)
        assertEquals(622, tire.bsdMm)
    }

    @Test
    fun `does NOT hallucinate 29er from 29 PSI pressure trap`() {
        val result = SidewallParser.analyze("REC. PRESSURE: TUBETYPE 2.0 BAR (29 PSI) / TUBELESS 2.0 BAR (29 PSI)")
        assertNull(result.primaryTire, "Must not treat '29 PSI' as a 29-inch tire")
        assertEquals(29, result.pressure?.maxPsi)
        assertEquals(2.0, result.pressure?.maxBar)
    }

    @Test
    fun `ignores mold code UB-64-2 while parsing embossed 26 X 1_90`() {
        val result = SidewallParser.analyze("26 X 1.90 UB-64-2")
        val tire = assertNotNull(result.primaryTire)
        assertEquals(48, tire.widthMm)
        assertEquals(559, tire.bsdMm)
    }

    @Test
    fun `validates every canonical fixture in fixtures_sidewall_manifest`() {
        // Locate fixtures/sidewall/manifest.json relative to repo root or module dir
        val candidates = listOf(
            File("../fixtures/sidewall/manifest.json"),
            File("fixtures/sidewall/manifest.json")
        )
        val manifestFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not find fixtures/sidewall/manifest.json from ${File(".").absolutePath}")

        val fixtures = Json.decodeFromString<List<CanonicalFixture>>(manifestFile.readText())
        assertTrue(fixtures.size >= 14, "Expected at least 14 canonical fixtures")

        for (fixture in fixtures) {
            val imageFile = File(manifestFile.parentFile, fixture.file)
            assertTrue(imageFile.exists(), "Fixture image missing: ${imageFile.path}")

            val analysis = SidewallParser.analyze(fixture.visibleText)
            assertEquals(
                fixture.expectedIsoBsdMm,
                analysis.primaryTire?.bsdMm,
                "BSD mismatch for fixture ${fixture.id} ('${fixture.visibleText}')"
            )
            assertEquals(
                fixture.expectedIsoWidthMm,
                analysis.primaryTire?.widthMm,
                "Width mismatch for fixture ${fixture.id} ('${fixture.visibleText}')"
            )
            if (fixture.expectedPressurePsiMax != null) {
                assertEquals(
                    fixture.expectedPressurePsiMax,
                    analysis.pressure?.maxPsi,
                    "Max PSI mismatch for fixture ${fixture.id}"
                )
            }
            if (fixture.expectedIsoBsdMm != null) {
                assertTrue(
                    analysis.tubeRecommendations.isNotEmpty(),
                    "Expected inner tube recommendations for fixture ${fixture.id}"
                )
            }
        }
    }
}
