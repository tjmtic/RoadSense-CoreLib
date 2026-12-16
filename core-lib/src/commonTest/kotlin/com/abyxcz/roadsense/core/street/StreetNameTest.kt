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
    fun spellingsOfOneStreetShareAStem() {
        // Right: road names of LAPD crashes (2024-2026) that matched no inventory name.
        // Left: the inventory's own spelling of the same street, with the same stem.
        assertEquals(StreetName.stem("BROADWAY"), StreetName.stem("7220 S BROADWAY"))
        assertEquals(StreetName.stem("MANCHESTER AV"), StreetName.stem("MANCHESTER"))
        assertEquals(StreetName.stem("HOOVER ST"), StreetName.stem("HOOVER AV"))
        assertEquals(StreetName.stem("80TH ST"), StreetName.stem("W 80TH ST"))
        assertEquals(StreetName.stem("105TH ST"), StreetName.stem("105 ST"))
        assertEquals(StreetName.stem("LINDLEY AV"), StreetName.stem("6904 LINDLEY AV"))
        assertEquals(StreetName.stem("LAUREL CANYON BL"), StreetName.stem("LAUREL CYN BL"))
        assertEquals(StreetName.stem("MARTIN LUTHER KING JR BL"), StreetName.stem("MLK BL"))
        assertEquals("BROADWAY", StreetName.stem("7220 S BROADWAY"))
        assertEquals("111TH", StreetName.stem("111 ST"))
        assertEquals("22ND", StreetName.stem("22 ST"))
        assertEquals("112TH", StreetName.stem("112 ST"))
        assertEquals("12345678901ST", StreetName.stem("12345678901"))
    }

    @Test
    fun emptyInputGivesEmptyName() {
        assertEquals("", StreetName.normalize(""))
        assertEquals("", StreetName.normalize(" . "))
    }
}
