package dev.sidewall.core

import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CanonicalFixtureParityTest {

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
