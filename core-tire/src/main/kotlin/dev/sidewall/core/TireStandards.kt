package dev.sidewall.core

import kotlin.math.roundToInt

/**
 * Authoritative ISO 5775 / ETRTO bicycle bead-seat diameter registry and label formatter.
 */
object TireStandards {

    val byBsdMm: Map<Int, BeadSeatStandard> = listOf(
        BeadSeatStandard(
            bsdMm = 635,
            commonName = "28 × 1½ (700B Roadster)",
            frenchFamily = "700B",
            imperialFamily = "28 × 1½\"",
            typicalBikes = "Classic Dutch omafiets, vintage English roadsters, Indian/Chinese rod-brake bikes"
        ),
        BeadSeatStandard(
            bsdMm = 630,
            commonName = "27\" Vintage Road",
            frenchFamily = null,
            imperialFamily = "27\"",
            typicalBikes = "1970s–1980s ten-speed road and touring bikes (larger than 700C!)"
        ),
        BeadSeatStandard(
            bsdMm = 622,
            commonName = "700C / 29\" / 28\" Trekking",
            frenchFamily = "700C",
            imperialFamily = "28\" / 29\"",
            typicalBikes = "Modern road, gravel, hybrid, trekking, and 29er mountain bikes"
        ),
        BeadSeatStandard(
            bsdMm = 597,
            commonName = "26 × 1¼ / Schwinn S-6",
            frenchFamily = null,
            imperialFamily = "26 × 1¼\" (or Schwinn 26 × 1⅜\")",
            typicalBikes = "Vintage British club racers & vintage Schwinn S-6 lightweight rims"
        ),
        BeadSeatStandard(
            bsdMm = 590,
            commonName = "26 × 1⅜ (650A / EA3)",
            frenchFamily = "650A",
            imperialFamily = "26 × 1⅜\"",
            typicalBikes = "Classic English 3-speeds (Raleigh), Japanese mamachari, vintage commuters"
        ),
        BeadSeatStandard(
            bsdMm = 587,
            commonName = "700D (Vintage GT Hybrid)",
            frenchFamily = "700D",
            imperialFamily = "700D (rare GT 587 mm)",
            typicalBikes = "Early 1990s GT hybrid bikes (slightly larger than 650B/584 mm)"
        ),
        BeadSeatStandard(
            bsdMm = 584,
            commonName = "650B / 27.5\" (26 × 1½)",
            frenchFamily = "650B",
            imperialFamily = "27.5\" (or 26 × 1½\")",
            typicalBikes = "Modern 27.5\" MTB, 650B gravel/all-road, French randonneur & utility bikes"
        ),
        BeadSeatStandard(
            bsdMm = 571,
            commonName = "650C (or Schwinn S-7 26 × 1¾)",
            frenchFamily = "650C",
            imperialFamily = "26\" narrow / Schwinn 26 × 1¾\"",
            typicalBikes = "Triathlon & small-frame road bikes (650C); vintage Schwinn middleweights (S-7)"
        ),
        BeadSeatStandard(
            bsdMm = 559,
            commonName = "26\" Standard (MTB / Cruiser)",
            frenchFamily = null,
            imperialFamily = "26\" (decimal width)",
            typicalBikes = "Classic 26\" mountain bikes, beach cruisers, urban commuters, 26\" fat bikes"
        ),
        BeadSeatStandard(
            bsdMm = 547,
            commonName = "24\" Schwinn S-5 / S-6",
            frenchFamily = null,
            imperialFamily = "24 × 1¼\" / 24 × 1⅜\" (Schwinn)",
            typicalBikes = "Vintage Schwinn 24\" lightweight bikes"
        ),
        BeadSeatStandard(
            bsdMm = 540,
            commonName = "24 × 1⅜ (600A / E5)",
            frenchFamily = "600A",
            imperialFamily = "24 × 1⅜\"",
            typicalBikes = "Wheelchairs, vintage British juvenile bikes"
        ),
        BeadSeatStandard(
            bsdMm = 520,
            commonName = "24 × 1 / 24 × 1⅛ (Road / Terry)",
            frenchFamily = null,
            imperialFamily = "24 × 1\" / 24 × 1⅛\" (520 mm)",
            typicalBikes = "24\" racing, junior road, Terry front wheels (smaller than 540 mm!)"
        ),
        BeadSeatStandard(
            bsdMm = 507,
            commonName = "24\" Standard (MTB / Kids)",
            frenchFamily = null,
            imperialFamily = "24\" (decimal width)",
            typicalBikes = "24\" youth mountain bikes, BMX cruisers"
        ),
        BeadSeatStandard(
            bsdMm = 490,
            commonName = "22 × 1⅜ (550A)",
            frenchFamily = "550A",
            imperialFamily = "22 × 1⅜\"",
            typicalBikes = "European juvenile bikes and some wheelchairs"
        ),
        BeadSeatStandard(
            bsdMm = 457,
            commonName = "22\" Standard (Decimal)",
            frenchFamily = null,
            imperialFamily = "22 × 1.75\" / 22\" (decimal width)",
            typicalBikes = "22\" BMX and youth bikes"
        ),
        BeadSeatStandard(
            bsdMm = 451,
            commonName = "20 × 1⅜ (BMX Race / Recumbent)",
            frenchFamily = "500A",
            imperialFamily = "20 × 1⅛\" / 20 × 1⅜\"",
            typicalBikes = "BMX racing, fast folding bikes, minivelos, recumbents (larger than 406!)"
        ),
        BeadSeatStandard(
            bsdMm = 406,
            commonName = "20\" Standard (BMX / Folding)",
            frenchFamily = null,
            imperialFamily = "20\" (decimal width)",
            typicalBikes = "BMX, folding bikes (Dahon/Tern), cargo bikes, 20\" fat e-bikes"
        ),
        BeadSeatStandard(
            bsdMm = 369,
            commonName = "17 × 1¼ (Moulton)",
            frenchFamily = null,
            imperialFamily = "17 × 1¼\"",
            typicalBikes = "Alex Moulton small-wheel bicycles"
        ),
        BeadSeatStandard(
            bsdMm = 355,
            commonName = "18\" Standard",
            frenchFamily = null,
            imperialFamily = "18\" (decimal width)",
            typicalBikes = "18\" kids bikes, Birdy folding bikes"
        ),
        BeadSeatStandard(
            bsdMm = 349,
            commonName = "16 × 1⅜ (Brompton)",
            frenchFamily = null,
            imperialFamily = "16 × 1⅜\"",
            typicalBikes = "Brompton folding bikes, Moulton (larger than kids 305!)"
        ),
        BeadSeatStandard(
            bsdMm = 317,
            commonName = "16 × 1¾ (Schwinn S-7)",
            frenchFamily = null,
            imperialFamily = "16 × 1¾\" (Schwinn S-7)",
            typicalBikes = "Vintage Schwinn 16\" juvenile bikes (larger than standard 305 mm!)"
        ),
        BeadSeatStandard(
            bsdMm = 305,
            commonName = "16\" Standard (Kids / Trailer)",
            frenchFamily = null,
            imperialFamily = "16\" (decimal width)",
            typicalBikes = "16\" kids bikes, bike trailers, small folders"
        ),
        BeadSeatStandard(
            bsdMm = 254,
            commonName = "14\" Kids",
            frenchFamily = null,
            imperialFamily = "14\" (decimal width)",
            typicalBikes = "14\" kids bikes"
        ),
        BeadSeatStandard(
            bsdMm = 203,
            commonName = "12½\" Balance / Stroller",
            frenchFamily = null,
            imperialFamily = "12½\" / 12\"",
            typicalBikes = "Balance bikes, kids bikes, jogging strollers"
        )
    ).associateBy { it.bsdMm }

    fun isKnownBicycleBsd(bsdMm: Int): Boolean = bsdMm in byBsdMm

    fun buildEquivalentLabels(widthMm: Int, bsdMm: Int): EquivalentLabels {
        val standard = byBsdMm[bsdMm]
        val etrto = "$widthMm-$bsdMm"
        val inchesWidth = widthMm / 25.4
        val roundedInches = formatInchesWidth(inchesWidth)

        val french: String? = when (bsdMm) {
            622 -> "700×${widthMm}C"
            635 -> "700×${widthMm}B"
            587 -> "700×${widthMm}D"
            584 -> "650×${widthMm}B"
            590 -> "650×${widthMm}A"
            571 -> "650×${widthMm}C"
            540 -> "600×${widthMm}A"
            490 -> "550×${widthMm}A"
            451 -> "500×${widthMm}A"
            else -> null
        }

        val imperial: String = when (bsdMm) {
            622 -> when {
                widthMm >= 48 -> "29 × $roundedInches\" (same 622mm rim as 700C)"
                widthMm >= 35 -> "28 × $roundedInches\" (or 700C hybrid)"
                else -> "28\" / 700C (~$roundedInches\" wide)"
            }
            635 -> "28 × 1½\" (Roadster)"
            630 -> when {
                widthMm <= 26 -> "27 × 1\""
                widthMm <= 29 -> "27 × 1⅛\""
                widthMm <= 33 -> "27 × 1¼\""
                else -> "27 × 1⅜\""
            }
            597 -> "26 × 1¼\" (or Schwinn S-6 26 × 1⅜\")"
            590 -> "26 × 1⅜\" (standard EA3)"
            587 -> "700D (587 mm GT hybrid)"
            584 -> "27.5 × $roundedInches\" (650B)"
            571 -> if (widthMm >= 40) "26 × 1¾\" (Schwinn S-7)" else "650C (~26 × $roundedInches\")"
            559 -> "26 × $roundedInches\""
            547 -> "24 × 1¼\" (Schwinn S-5)"
            540 -> "24 × 1⅜\""
            520 -> "24 × 1\" / 24 × 1⅛\" (520 mm)"
            507 -> "24 × $roundedInches\""
            490 -> "22 × 1⅜\" (550A)"
            457 -> "22 × $roundedInches\""
            451 -> "20 × 1⅜\" (or 20 × 1⅛\")"
            406 -> "20 × $roundedInches\""
            369 -> "17 × 1¼\" (Moulton)"
            355 -> "18 × $roundedInches\""
            349 -> "16 × 1⅜\" (Brompton)"
            317 -> "16 × 1¾\" (Schwinn S-7)"
            305 -> "16 × $roundedInches\""
            254 -> "14 × $roundedInches\""
            203 -> "12½ × $roundedInches\""
            else -> "$widthMm mm × $bsdMm mm BSD"
        }

        return EquivalentLabels(
            etrto = etrto,
            french = french,
            imperial = imperial,
            wheelClass = standard?.commonName ?: "ISO $bsdMm mm"
        )
    }

    internal fun frenchToBsd(nominal: Int, letter: String): Int? = when ("$nominal${letter.uppercase()}") {
        "700C" -> 622
        "700B" -> 635
        "700D" -> 587
        "650A" -> 590
        "650B" -> 584
        "650C" -> 571
        "600A" -> 540
        "550A" -> 490
        "500A" -> 451
        else -> null
    }

    private fun formatInchesWidth(inches: Double): String {
        val hundredths = ((inches * 20.0).roundToInt()) * 5
        val whole = hundredths / 100
        val frac = hundredths % 100
        return when {
            frac == 0 -> "$whole.0"
            frac % 10 == 0 -> "$whole.${frac / 10}"
            frac < 10 -> "$whole.0$frac"
            else -> "$whole.$frac"
        }
    }

    val valveGuide: List<ValveGuideItem> = listOf(
        ValveGuideItem(
            name = "Presta (SV)",
            aliases = "French valve, Sclaverand",
            rimHoleMm = "6 mm (narrow)",
            howToSpot = "Skinny metal stem (~6 mm) with a tiny unscrewable locknut at the very tip.",
            tip = "Check your rim depth: standard stems are 42–48 mm; deep aero rims need 60 mm or 80 mm."
        ),
        ValveGuideItem(
            name = "Schrader (AV)",
            aliases = "American / Auto valve",
            rimHoleMm = "8 mm (wider)",
            howToSpot = "Thicker stem (~8 mm) identical to a car tire, with a recessed center pin inside.",
            tip = "A Schrader stem will NOT fit through a narrow Presta rim hole (though a Presta tube can fit a Schrader rim with a grommet)."
        ),
        ValveGuideItem(
            name = "Dunlop / Woods (DV)",
            aliases = "English / Dutch / Blitz valve",
            rimHoleMm = "8 mm (same as Schrader)",
            howToSpot = "Thick base like Schrader with a knurled collar nut and narrow top neck; common on Dutch and Japanese city bikes.",
            tip = "Schrader tubes use the same 8 mm rim hole and are an easy drop-in replacement if Dunlop tubes aren't sold locally."
        )
    )
}
