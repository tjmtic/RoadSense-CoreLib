package com.abyxcz.roadsense.core.crash

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.street.StreetIndex
import com.abyxcz.roadsense.core.street.StreetsLaParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CrashLocatorTest {
    // Real StreetsLA sections at Olympic Bl and Western Av.
    private val locator =
        CrashLocator(
            StreetIndex(
                StreetsLaParser.parse(
                    """
                    {"type":"FeatureCollection","features":[
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309065078785,34.0526395643726],[-118.310136563232,34.0526391884399]]},"properties":{"SECT_ID":"4044400","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"WESTERN AV","ST_TO":"MANHATTAN PL","PCI_STATUS":"Poor","ST_LENGTH":310,"ST_SURFACE":"AS"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.307430426476,34.0526477053514],[-118.309065078785,34.0526395643726]]},"properties":{"SECT_ID":"4044300","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"OXFORD AV","ST_TO":"WESTERN AV","PCI_STATUS":"Poor","ST_LENGTH":495,"ST_SURFACE":"AS"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309068323251,34.0535465987773],[-118.309065078785,34.0526395643726]]},"properties":{"SECT_ID":"5890400","ST_DIR":"S","ST_NAME":"WESTERN AV","ST_TYPE":"SE","ST_FROM":"MONETTE PL","ST_TO":"OLYMPIC BL","PCI_STATUS":"Fair","ST_LENGTH":315,"ST_SURFACE":"AS"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309065078785,34.0526395643726],[-118.309061827787,34.0517325020768]]},"properties":{"SECT_ID":"5890500","ST_DIR":"S","ST_NAME":"WESTERN AV","ST_TYPE":"SE","ST_FROM":"OLYMPIC BL","ST_TO":"CONNECTICUT ST","PCI_STATUS":"Poor","ST_LENGTH":325,"ST_SURFACE":"AS"}}
                    ]}
                    """
                )
            )
        )

    private fun crash(
        primary: String = "OLYMPIC BL",
        secondary: String = "WESTERN AV",
        offset: CrashOffset? = null,
        reported: LatLon? = null,
    ) =
        Crash(
            "1",
            "2026-01-11T01:15",
            primary,
            secondary,
            offset,
            "REAR END",
            0,
            0,
            false,
            reported,
        )

    @Test
    fun aRealCrashIsPlacedFromItsRoadsAndOffset() {
        // CCRS 5026939 (LAPD): OLYMPIC BLVD at WESTERN AVE., E 50 F. Expected point computed in
        // Python: the corner moved 15.24 m east.
        val placed =
            assertIs<CrashPlace.Located>(locator.place(crash(offset = CrashOffset(Compass.E, 50))))
        assertEquals(CrashPlace.How.OFFSET, placed.how)
        assertEquals(34.0526395644, placed.point.lat, 1e-9)
        assertEquals(-118.3088996563, placed.point.lon, 1e-9)
    }

    @Test
    fun southOffsetsMoveSouth() {
        val placed =
            assertIs<CrashPlace.Located>(locator.place(crash(offset = CrashOffset(Compass.S, 147))))
        assertEquals(34.0522366185, placed.point.lat, 1e-9)
        assertEquals(-118.3090650788, placed.point.lon, 1e-9)
    }

    @Test
    fun noOffsetMeansTheIntersection() {
        val placed =
            assertIs<CrashPlace.Located>(
                locator.place(crash(primary = "WESTERN AV", secondary = "OLYMPIC BL"))
            )
        assertEquals(CrashPlace.How.INTERSECTION, placed.how)
        assertEquals(LatLon(34.0526395643726, -118.309065078785), placed.point)
    }

    @Test
    fun aReportedPointWins() {
        val point = LatLon(34.0571, -118.3091)
        assertEquals(
            CrashPlace.Located(point, CrashPlace.How.REPORTED),
            locator.place(crash(primary = "", reported = point)),
        )
    }

    @Test
    fun unplacedCrashesSayWhy() {
        assertEquals(
            CrashPlace.Unplaced(CrashPlace.Reason.NO_ROADS),
            locator.place(crash(secondary = "")),
        )
        // LAPD wrote "MELOROSE AVE" for Melrose: misspelled roads don't meet in the inventory.
        assertEquals(
            CrashPlace.Unplaced(CrashPlace.Reason.NO_INTERSECTION),
            locator.place(crash(secondary = "MELOROSE AV")),
        )
    }
}
