package com.abyxcz.roadsense.core.street

import kotlin.test.Test
import kotlin.test.assertEquals

class StreetNameTest {
    @Test
    fun crashReportSpellingsMatchStreetsLa() {
        // Left: PrimaryRoad / SecondaryRoad as LAPD wrote them in the crash data (2026).
        // Right: ST_NAME as the StreetsLA inventory writes the same street.
        assertEquals("WESTERN AV", StreetName.normalize("WESTERN AVE."))
        assertEquals("WESTERN AV", StreetName.normalize("WESTERN AV"))
        assertEquals("LA BREA AV", StreetName.normalize("LA BREA AV."))
        assertEquals("OLYMPIC BL", StreetName.normalize("OLYMPIC BLVD"))
        assertEquals("SANTA MONICA BL", StreetName.normalize("SANTA MONICA BLVD"))
        assertEquals("PICKFORD ST", StreetName.normalize("PICKFORD ST."))
        assertEquals("MANHATTAN PL", StreetName.normalize("MANHATTAN PLACE"))
        assertEquals("HAROLD WY", StreetName.normalize("HAROLD WAY"))
        assertEquals("26TH ST", StreetName.normalize("26TH ST"))
    }

    @Test
    fun caseAndSpacingDoNotMatter() {
        assertEquals("COUNTRY CLUB DR", StreetName.normalize("  country   club drive "))
    }

    @Test
    fun onlyTheLastWordIsASuffix() {
        assertEquals("PARK AV", StreetName.normalize("Park Avenue"))
        assertEquals("BROADWAY", StreetName.normalize("BROADWAY"))
    }

    @Test
    fun typosAreLeftAlone() {
        assertEquals("MELOROSE AV", StreetName.normalize("MELOROSE AVE"))
    }

    @Test
    fun emptyInputGivesEmptyName() {
        assertEquals("", StreetName.normalize(""))
        assertEquals("", StreetName.normalize(" . "))
    }
}
