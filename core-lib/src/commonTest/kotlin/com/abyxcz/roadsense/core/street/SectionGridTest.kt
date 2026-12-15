package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.Geo
import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SectionGridTest {
    // Real StreetsLA sections at Olympic Bl and Western Av (the same four as StreetIndexTest).
    private val sections =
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
    private val grid = SectionGrid(sections)
    private val corner = LatLon(34.0526395643726, -118.309065078785)

    @Test
    fun aPointBesideAStreetAttachesToItsSection() {
        // Halfway along Olympic between Western and Manhattan Pl, 10 m north of the line.
        val onOlympic = Geo.offset(LatLon(34.0526393764, -118.309600821), 0.0, 10.0)
        assertEquals("4044400", grid.nearest(onOlympic)?.id)
        // 40 m south of the corner, 10 m east of Western (40 m from Olympic): Western's section
        // south of Olympic.
        val onWestern = Geo.offset(Geo.offset(corner, 180.0, 40.0), 90.0, 10.0)
        assertEquals("5890500", grid.nearest(onWestern)?.id)
    }

    @Test
    fun aPointTooFarFromEverySectionAttachesToNothing() {
        val farAway = Geo.offset(corner, 45.0, 200.0)
        assertNull(grid.nearest(farAway))
        assertNull(
            grid.nearest(Geo.offset(corner, 0.0, 40.0).let { Geo.offset(it, 270.0, 40.0) }, 30.0)
        )
    }

    @Test
    fun aTieGoesToTheLowestSectionId() {
        assertEquals("4044300", grid.nearest(corner)?.id)
    }

    @Test
    fun aWiderDistanceReachesFurther() {
        // 60 m south of the corner and 45 m east: 45 m from Western, 60 m from Olympic.
        val near = Geo.offset(Geo.offset(corner, 180.0, 60.0), 90.0, 45.0)
        assertNull(grid.nearest(near))
        assertEquals("5890500", grid.nearest(near, maxMeters = 50.0)?.id)
    }
}
