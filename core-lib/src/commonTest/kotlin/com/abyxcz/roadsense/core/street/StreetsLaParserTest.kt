package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.test.Test
import kotlin.test.assertEquals

class StreetsLaParserTest {
    // Two real features from the StreetsLA inventory (layer Streets_Public_20260701,
    // f=geojson, outSR=4326), with the collection's own header.
    private val inventory =
        """
        {"type":"FeatureCollection","crs":{"type":"name","properties":{"name":"EPSG:4326"}},
         "properties":{"exceededTransferLimit":true},"features":[
        {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.375789644511,34.0594945748754],[-118.376186157692,34.059466543261]]},"properties":{"SECT_ID":"4050700","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"SCHUMACHER DR","ST_TO":"LA CIENEGA BL","PCI_STATUS":"Poor","ST_LENGTH":200,"ST_SURFACE":"OV"}},
        {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.274190679526,34.049198440386],[-118.274781479563,34.0494647583171],[-118.275365375145,34.0497250272222],[-118.275392641339,34.049737183489]]},"properties":{"SECT_ID":"4041300","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"UNION AV","ST_TO":"BEACON AV","PCI_STATUS":"Good","ST_LENGTH":410,"ST_SURFACE":"AS"}}
        ]}
        """
            .trimIndent()

    @Test
    fun realFeaturesBecomeSections() {
        val sections = StreetsLaParser.parse(inventory)
        assertEquals(2, sections.size)
        val first = sections[0]
        assertEquals("4050700", first.id)
        assertEquals("OLYMPIC BL", first.street)
        assertEquals("SCHUMACHER DR", first.from)
        assertEquals("LA CIENEGA BL", first.to)
        assertEquals(PavementGrade.POOR, first.grade)
        assertEquals(LatLon(34.0594945748754, -118.375789644511), first.points.first())
        assertEquals(4, sections[1].points.size)
        assertEquals(PavementGrade.GOOD, sections[1].grade)
    }

    @Test
    fun gradesAreReadInAnyCase() {
        assertEquals(PavementGrade.FAIR, PavementGrade.of(" fair "))
        assertEquals(PavementGrade.UNKNOWN, PavementGrade.of(null))
        assertEquals(PavementGrade.UNKNOWN, PavementGrade.of("Excellent"))
    }

    @Test
    fun featuresMissingAnIdANameOrALineAreSkipped() {
        val broken =
            """
            {"type":"FeatureCollection","features":[
            {"type":"Feature","geometry":null,"properties":{"SECT_ID":"1","ST_NAME":"A ST"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.0,34.0],[-118.1,34.1]]},"properties":{"ST_NAME":"B ST"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.0,34.0],[-118.1,34.1]]},"properties":{"SECT_ID":"3","ST_NAME":" "}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.0,34.0]]},"properties":{"SECT_ID":"4","ST_NAME":"D ST"}}
            ]}
            """
                .trimIndent()
        assertEquals(emptyList(), StreetsLaParser.parse(broken))
    }

    @Test
    fun multiLineStringPartsAreJoinedInOrder() {
        val multi =
            """
            {"type":"FeatureCollection","features":[
            {"type":"Feature","geometry":{"type":"MultiLineString","coordinates":[[[-118.0,34.0],[-118.1,34.1]],[[-118.2,34.2],[-118.3,34.3]]]},"properties":{"SECT_ID":"9","ST_NAME":"E STREET","PCI_STATUS":"Fair"}}
            ]}
            """
                .trimIndent()
        val section = StreetsLaParser.parse(multi).single()
        assertEquals("E ST", section.street)
        assertEquals(listOf(34.0, 34.1, 34.2, 34.3), section.points.map { it.lat })
    }
}
