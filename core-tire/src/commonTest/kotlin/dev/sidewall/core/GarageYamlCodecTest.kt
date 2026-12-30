package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GarageYamlCodecTest {

    @Test
    fun `round-trips bikes multi-wheelsets clearance valves and quoted names cleanly`() {
        val bikes = listOf(
            BikeProfile(
                id = "b1",
                name = "Peter's bike: #1",
                notes = "Commuter & weekend gravel",
                maxFrameClearanceMm = 52,
                wheels = listOf(
                    WheelSpecRecord(
                        id = "w1",
                        label = "Road wheelset",
                        position = WheelPosition.BOTH,
                        etrtoWidthMm = 37,
                        bsdMm = 622,
                        innerRimWidthMm = 19,
                        widthConfirmed = true,
                        sourceMarking = "37-622",
                        valveType = ValveType.PRESTA,
                        pressureSummary = "50-85 PSI"
                    ),
                    WheelSpecRecord(
                        id = "w2",
                        label = "Gravel wheelset",
                        position = WheelPosition.FRONT,
                        etrtoWidthMm = 47,
                        bsdMm = 584,
                        widthConfirmed = false,
                        sourceMarking = "650B x 47",
                        valveType = ValveType.PRESTA
                    )
                ),
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 2L
            ),
            BikeProfile(
                id = "b2",
                name = "Kids BMX",
                wheels = listOf(
                    WheelSpecRecord(
                        id = "w3",
                        position = WheelPosition.BOTH,
                        etrtoWidthMm = 50,
                        bsdMm = 406,
                        sourceMarking = "50-406",
                        valveType = ValveType.SCHRADER
                    )
                ),
                createdAtEpochMs = 3L,
                updatedAtEpochMs = 4L
            )
        )

        val yaml = GarageYamlCodec.encode(bikes)
        assertTrue(yaml.contains("version: 1"))
        assertTrue(yaml.contains("frame_clearance_mm: 52"))
        assertTrue(yaml.contains("tire: 37-622"))
        assertTrue(yaml.contains("valve: presta"))

        val result = GarageYamlCodec.decodeDetailed(yaml)
        assertEquals(1, result.schemaVersion)
        assertTrue(result.warnings.isEmpty())
        assertEquals(2, result.bikes.size)

        val b1 = result.bikes[0]
        assertEquals("Peter's bike: #1", b1.name)
        assertEquals("Commuter & weekend gravel", b1.notes)
        assertEquals(52, b1.maxFrameClearanceMm)
        assertEquals(2, b1.wheels.size)

        val w1 = b1.wheels[0]
        assertEquals("Road wheelset", w1.label)
        assertEquals(WheelPosition.BOTH, w1.position)
        assertEquals(37, w1.etrtoWidthMm)
        assertEquals(622, w1.bsdMm)
        assertEquals(19, w1.innerRimWidthMm)
        assertTrue(w1.widthConfirmed)
        assertEquals(ValveType.PRESTA, w1.valveType)
        assertEquals("50-85 PSI", w1.pressureSummary)

        val w2 = b1.wheels[1]
        assertEquals("Gravel wheelset", w2.label)
        assertEquals(WheelPosition.FRONT, w2.position)
        assertEquals(47, w2.etrtoWidthMm)
        assertEquals(584, w2.bsdMm)
        assertFalse(w2.widthConfirmed)
        assertEquals("650B x 47", w2.sourceMarking)

        val b2 = result.bikes[1]
        assertEquals("Kids BMX", b2.name)
        assertNull(b2.maxFrameClearanceMm)
        assertEquals(ValveType.SCHRADER, b2.wheels.single().valveType)
    }

    @Test
    fun `handles BOM CRLF leading tabs inline comments and 0-space or 4-space reformatted YAML`() {
        val messyYaml = "\uFEFFversion: 1 # exported from notes\r\n" +
            "bikes:\r\n" +
            "- name: 'Mom''s #1 Commuter' # favorite\r\n" +
            "  frame_clearance_mm: 46 # ruler gap\r\n" +
            "  unknown_future_key: ignored\r\n" +
            "  wheelsets:\r\n" +
            "  - position: both\r\n" +
            "    tire: 35-622 # Schwalbe\r\n" +
            "    valve: presta\r\n" +
            "- name: \"Gravel: Rig\"\r\n" +
            "\twheelsets:\r\n" +
            "\t\t- label: \"Winter #2\"\r\n" +
            "\t\t  position: rear\r\n" +
            "\t\t  rim_mm: 584\r\n" +
            "\t\t  inner_rim_width_mm: 23\r\n" +
            "\t\t  valve: schrader\r\n"

        val result = GarageYamlCodec.decodeDetailed(messyYaml)
        assertEquals(2, result.bikes.size)
        assertEquals("Mom's #1 Commuter", result.bikes[0].name)
        assertEquals(46, result.bikes[0].maxFrameClearanceMm)
        assertEquals(35, result.bikes[0].wheels.single().etrtoWidthMm)
        assertEquals(622, result.bikes[0].wheels.single().bsdMm)

        assertEquals("Gravel: Rig", result.bikes[1].name)
        val w = result.bikes[1].wheels.single()
        assertEquals("Winter #2", w.label)
        assertEquals(WheelPosition.REAR, w.position)
        assertEquals(584, w.bsdMm)
        assertEquals(23, w.innerRimWidthMm)
        assertEquals(ValveType.SCHRADER, w.valveType)
    }

    @Test
    fun `reports warnings for malformed entries while still importing valid bikes`() {
        val partialYaml = """
            version: 1
            bikes:
              - name: Good Bike
                frame_clearance_mm: 999
                wheelsets:
                  - position: both
                    tire: 37-622
                    valve: presta
                  - position: front
                    valve: presta
        """.trimIndent()

        val result = GarageYamlCodec.decodeDetailed(partialYaml)
        assertEquals(1, result.bikes.size)
        assertNull(result.bikes.single().maxFrameClearanceMm)
        assertEquals(1, result.bikes.single().wheels.size)
        assertTrue(result.warnings.size >= 2)
    }

    @Test
    fun `encodes and decodes empty garage and rim-only wheelsets`() {
        val emptyYaml = GarageYamlCodec.encode(emptyList())
        assertTrue(emptyYaml.contains("bikes: []"))
        assertTrue(GarageYamlCodec.decode(emptyYaml).isEmpty())

        val rimOnly = listOf(
            BikeProfile(
                id = "b3",
                name = "Bare Rim Project",
                wheels = listOf(
                    WheelSpecRecord(
                        id = "w4",
                        position = WheelPosition.REAR,
                        etrtoWidthMm = null,
                        bsdMm = 622,
                        innerRimWidthMm = 21,
                        widthConfirmed = false,
                        sourceMarking = "622x21",
                        valveType = ValveType.UNKNOWN
                    )
                ),
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        )
        val decoded = GarageYamlCodec.decode(GarageYamlCodec.encode(rimOnly))
        assertEquals(1, decoded.size)
        val w = decoded.single().wheels.single()
        assertNull(w.etrtoWidthMm)
        assertEquals(622, w.bsdMm)
        assertEquals(21, w.innerRimWidthMm)
    }

    @Test
    fun `rejects oversized binary or unsupported future version files safely`() {
        val huge = "a".repeat(GarageYamlCodec.MAX_IMPORT_CHARS + 1)
        assertFailsWith<IllegalArgumentException> { GarageYamlCodec.decode(huge) }

        assertFailsWith<IllegalArgumentException> { GarageYamlCodec.decode("version: 1\u0000binary") }

        assertFailsWith<IllegalArgumentException> {
            GarageYamlCodec.decode("version: 99\nbikes: []\n")
        }
    }

    @Test
    fun `builds backup import preview with per-bike summaries existing matches and selective filtering`() {
        val yaml = """
            version: 1
            bikes:
              - name: Commuter
                wheelsets:
                  - position: both
                    tire: 37-622
                    rim_mm: 622
                    valve: presta
              - name: Cargo Bike
                wheelsets:
                  - position: front
                    rim_mm: 406
                    inner_rim_width_mm: 25
                    valve: schrader
                  - position: rear
                    tire: 55-559
                    rim_mm: 559
                    valve: schrader
              - name: Frame Only
                wheelsets: []
        """.trimIndent()

        val existing = listOf(
            BikeProfile(
                id = "b-existing",
                name = "  commuter ",
                wheels = emptyList(),
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        )

        val preview = GarageYamlCodec.previewImport(yaml, existing, sourceLabel = "backup.yaml")
        assertEquals(3, preview.totalBikes)
        assertEquals(3, preview.totalWheels)
        assertEquals(1, preview.existingMatchesCount)
        assertEquals("3 bikes · 3 wheelsets", preview.summaryHeadline())
        assertEquals("backup.yaml", preview.sourceLabel)

        val commuter = preview.items[0]
        assertTrue(commuter.alreadyInGarage)
        assertEquals(1, commuter.wheelCount)
        assertEquals("37-622", commuter.sizeSummary)

        val cargo = preview.items[1]
        assertFalse(cargo.alreadyInGarage)
        assertEquals(2, cargo.wheelCount)
        assertEquals("406 mm rim, 55-559", cargo.sizeSummary)

        val frameOnly = preview.items[2]
        assertFalse(frameOnly.alreadyInGarage)
        assertEquals(0, frameOnly.wheelCount)
        assertEquals("No wheels saved", frameOnly.sizeSummary)

        val selected = preview.selectedBikes(setOf(1))
        assertEquals(1, selected.size)
        assertEquals("Cargo Bike", selected.single().name)
        assertTrue(preview.selectedBikes(emptySet()).isEmpty())
    }
}

