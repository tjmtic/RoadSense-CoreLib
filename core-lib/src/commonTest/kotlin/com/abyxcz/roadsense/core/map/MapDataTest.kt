package com.abyxcz.roadsense.core.map

import com.abyxcz.roadsense.core.crime.CrimeKind
import com.abyxcz.roadsense.core.source.Source
import kotlin.test.Test
import kotlin.test.assertEquals

class MapDataTest {
    // The data job's run on the live sources (2026-12-16): three of the four sections at Olympic Bl
    // and Western Av from the section table, and the index as written.
    private val sections =
        """{"layer":"sections","generatedOn":"2026-12-16","dataDates":{"streetsla-i""" +
            """nventory":"2026-11-19","ccrs":"2026-12-14","hin-2024":"2026-01-07","lapd""" +
            """-nibrs-offenses":"2026-11-28"},"items":[{"id":"4044300","crashes":{"curr""" +
            """ent":[0,1,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,1,0,0,0],"yearEarlier":[0,""" +
            """0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,1,0,0,0,1]},"injuryCrashes":{"curren""" +
            """t":[0,1,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,1,0,0,0],"yearEarlier":[0,0,""" +
            """0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,1]},"crime":{}},{"id":"589040""" +
            """0","crashes":{"current":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,1""" +
            """],"yearEarlier":[0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0]},"inju""" +
            """ryCrashes":{"current":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1]""" +
            ""","yearEarlier":[0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0]},"crim""" +
            """e":{}},{"id":"5890500","crashes":{"current":[0,0,0,0,0,0,0,0,0,0,0,0,0,0""" +
            """,0,0,0,0,0,0,0,0,0,0],"yearEarlier":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0""" +
            """,0,0,0,0,0,0]},"injuryCrashes":{"current":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0""" +
            """,0,0,0,0,0,0,0,0,0],"yearEarlier":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0""" +
            """,0,0,0,0,0]},"crime":{"FROM_VEHICLE":{"current":[0,0,0,0,0,0,0,0,0,0,0,0""" +
            """,0,0,0,0,0,0,0,0,0,0,0,0],"yearEarlier":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1""" +
            """,1,0,0,0,0,1,0,0]}}}]}"""

    private val index =
        """{"generatedOn":"2026-12-16","layers":[{"layer":"streets","file":"streets""" +
            """.geojson","items":69250,"dataDates":{"streetsla-inventory":"2026-11-1""" +
            """9","hin-2024":"2026-01-07"}},{"layer":"crashes","file":"crashes.geojso""" +
            """n","items":10486,"dataDates":{"ccrs":"2026-12-14","streetsla-inventor""" +
            """y":"2026-11-19"}},{"layer":"crime","file":"crime.geojson","items":9578""" +
            ""","dataDates":{"lapd-nibrs-offenses":"2026-11-28"}},{"layer":"section""" +
            """s","file":"sections.json.gzip","items":27687,"dataDates":{"streetsla-inven""" +
            """tory":"2026-11-19","ccrs":"2026-12-14","hin-2024":"2026-01-07","lapd-nib""" +
            """rs-offenses":"2026-11-28"}}]}"""

    @Test
    fun theSectionTableIsReadWithItsDates() {
        val table = MapData.sections(sections)
        assertEquals("2026-12-14", table.dataDate(Source.CRASHES))
        assertEquals(listOf("4044300", "5890400", "5890500"), table.items.map { it.id })
        val olympic = table.items.first()
        assertEquals(3, olympic.crashes.hourly.currentTotal)
        assertEquals(3, olympic.injuryCrashes.hourly.currentTotal)
        assertEquals(emptyMap(), olympic.crime)
    }

    @Test
    fun theSectionsAroundAnAddressAddUpHourByHour() {
        val table = MapData.sections(sections).items
        val area = MapData.sum("Olympic and Western", table)
        assertEquals(5, area.crashes.hourly.currentTotal)
        assertEquals(4, area.crashes.hourly.yearEarlierTotal)
        assertEquals(
            table.sumOf { it.crashes.current[17] },
            area.crashes.current[17],
        )
        assertEquals(setOf(CrimeKind.FROM_VEHICLE), area.crime.keys)
        assertEquals(3, area.crime.getValue(CrimeKind.FROM_VEHICLE).hourly.yearEarlierTotal)
        assertEquals(0, MapData.sum("nothing", emptyList()).crashes.hourly.currentTotal)
    }

    @Test
    fun theIndexNamesEachLayersFileAndDates() {
        val index = MapData.index(index)
        assertEquals("crime.geojson", index.layer("crime")?.file)
        assertEquals("sections.json.gzip", index.layer("sections")?.file)
        assertEquals("2026-11-28", index.layer("crime")?.dataDate(Source.CRIME))
        assertEquals(null, index.layer("crime")?.dataDate(Source.STREETS))
    }
}
