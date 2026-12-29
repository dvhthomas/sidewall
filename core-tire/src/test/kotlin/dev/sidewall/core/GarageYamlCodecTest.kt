package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GarageYamlCodecTest {

    @Test
    fun `round-trips bikes, multi-wheelsets, clearance, valves, and quoted names cleanly`() {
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

        val decoded = GarageYamlCodec.decode(yaml)
        assertEquals(2, decoded.size)

        val b1 = decoded[0]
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

        val b2 = decoded[1]
        assertEquals("Kids BMX", b2.name)
        assertNull(b2.maxFrameClearanceMm)
        assertEquals(ValveType.SCHRADER, b2.wheels.single().valveType)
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
    fun `rejects oversized YAML input safely`() {
        val huge = "a".repeat(GarageYamlCodec.MAX_IMPORT_CHARS + 1)
        assertFailsWith<IllegalArgumentException> {
            GarageYamlCodec.decode(huge)
        }
    }
}
