package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StreetIndexTest {
    // Real StreetsLA sections at Olympic Bl and Western Av: two of Olympic naming Western as a
    // cross
    // street, two of Western naming Olympic. All four end on the same point.
    private fun features(vararg ids: String) =
        """
        {"type":"FeatureCollection","features":[
        {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309065078785,34.0526395643726],[-118.310136563232,34.0526391884399]]},"properties":{"SECT_ID":"4044400","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"WESTERN AV","ST_TO":"MANHATTAN PL","PCI_STATUS":"Poor","ST_LENGTH":310,"ST_SURFACE":"AS"}},
        {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.307430426476,34.0526477053514],[-118.309065078785,34.0526395643726]]},"properties":{"SECT_ID":"4044300","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"OXFORD AV","ST_TO":"WESTERN AV","PCI_STATUS":"Poor","ST_LENGTH":495,"ST_SURFACE":"AS"}},
        {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309068323251,34.0535465987773],[-118.309065078785,34.0526395643726]]},"properties":{"SECT_ID":"5890400","ST_DIR":"S","ST_NAME":"WESTERN AV","ST_TYPE":"SE","ST_FROM":"MONETTE PL","ST_TO":"OLYMPIC BL","PCI_STATUS":"Fair","ST_LENGTH":315,"ST_SURFACE":"AS"}},
        {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309065078785,34.0526395643726],[-118.309061827787,34.0517325020768]]},"properties":{"SECT_ID":"5890500","ST_DIR":"S","ST_NAME":"WESTERN AV","ST_TYPE":"SE","ST_FROM":"OLYMPIC BL","ST_TO":"CONNECTICUT ST","PCI_STATUS":"Poor","ST_LENGTH":325,"ST_SURFACE":"AS"}}
        ]}
        """
            .let { json -> StreetsLaParser.parse(json).filter { ids.isEmpty() || it.id in ids } }

    private val corner = LatLon(34.0526395643726, -118.309065078785)

    @Test
    fun twoStreetsMeetWhereTheirSectionsEnd() {
        val index = StreetIndex(features())
        assertEquals(corner, index.intersection("OLYMPIC BL", "WESTERN AV"))
        assertEquals(corner, index.intersection("WESTERN AV", "OLYMPIC BL"))
    }

    @Test
    fun oneStreetsSectionsAreEnoughWhenTheyShareAnEnd() {
        val index = StreetIndex(features("4044400", "4044300"))
        assertEquals(corner, index.intersection("OLYMPIC BL", "WESTERN AV"))
    }

    @Test
    fun noIntersectionWithoutSectionsNamingTheCrossStreet() {
        val index = StreetIndex(features())
        assertNull(index.intersection("OLYMPIC BL", "MONETTE PL"))
        assertNull(index.intersection("OLYMPIC BL", "NOWHERE ST"))
        assertNull(StreetIndex(features("4044400")).intersection("OLYMPIC BL", "WESTERN AV"))
    }

    @Test
    fun aCrashReportsSpellingMeetsTheInventorysStreet() {
        // LAPD crash 5232878 (CCRS) names its roads "WESTERN AV" and "OLYMPIC".
        val index = StreetIndex(features())
        assertNull(index.intersection("WESTERN AV", "OLYMPIC"))
        assertEquals(corner, index.meet("WESTERN AV", "OLYMPIC"))
        assertEquals(corner, index.meet("S WESTERN", "W OLYMPIC BLVD"))
        assertEquals(corner, index.meet("OLYMPIC BL", "WESTERN AV"))
        assertNull(index.meet("OLYMPIC BL", "MONETTE PL"))
    }

    @Test
    fun sectionsAreFoundByStreet() {
        val index = StreetIndex(features())
        assertEquals(
            setOf("4044400", "4044300"),
            index.sectionsOf("OLYMPIC BL").map { it.id }.toSet(),
        )
        assertEquals(emptyList(), index.sectionsOf("UNKNOWN ST"))
    }
}
