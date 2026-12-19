package com.abyxcz.roadsense.datajob.fetch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceQueriesTest {
    @Test
    fun streetsAskForTheFieldsTheCoreReads() {
        val url = SourceQueries.streets().urlFor(0)
        assertEquals(
            SourceQueries.STREETS_LAYER +
                "/query?where=1%3D1&outFields=SECT_ID%2CST_NAME%2CST_FROM%2CST_TO%2CPCI_STATUS&outSR=4326" +
                "&orderByFields=OBJECTID&f=geojson&resultOffset=0&resultRecordCount=2000",
            url,
        )
    }

    @Test
    fun crashesAreLapdsOnly() {
        val url = SourceQueries.crashes("abc").urlFor(5000)
        assertEquals(
            SourceQueries.CKAN_SEARCH +
                "?resource_id=abc&filters=%7B%22NCIC%20Code%22%3A%221942%22%7D&offset=5000&limit=5000",
            url,
        )
    }

    @Test
    fun crimeIsFilteredToDriverRelevantCodesOnTheServer() {
        val url = SourceQueries.crime("2025-09-01").urlFor(0)
        assertTrue(url.startsWith(SourceQueries.CRIME_RESOURCE + "?%24where="), url)
        // date_occ >= '2025-09-01' AND nibr_code in ('120','13A','13B','23F','23G','240')
        assertTrue(
            url.contains(
                "date_occ%20%3E%3D%20%272025-09-01%27%20AND%20nibr_code%20in%20" +
                    "%28%27120%27%2C%2713A%27%2C%2713B%27%2C%2723F%27%2C%2723G%27%2C%27240%27%29"
            ),
            url,
        )
        assertTrue(url.endsWith("&%24order=uniquenibrno&%24limit=50000&%24offset=0"), url)
    }

    @Test
    fun crashResourceIdsComeFromTheYearlyResources() {
        // Trimmed from data.ca.gov package_show?id=ccrs (2026-12-15): real names and ids.
        val body =
            """
            {"success":true,"result":{"name":"ccrs","resources":[
            {"name":"Raw Data Template","id":"1ec4c13e-0000"},
            {"name":"Crashes_2025","id":"9f4fc839-122d-4595-a146-43bc4ed16f46"},
            {"name":"Parties_2025","id":"07701a08-0000"},
            {"name":"Crashes_2024","id":"f775df59-b89b-4f82-bd3d-8807fa3a22a0"},
            {"name":"Crashes_2023","id":"436642c0-cd04-4a4c-b45e-564b66437476"}
            ]}}
            """
        assertEquals(
            mapOf(
                2025 to "9f4fc839-122d-4595-a146-43bc4ed16f46",
                2024 to "f775df59-b89b-4f82-bd3d-8807fa3a22a0",
            ),
            SourceQueries.crashResourceIds(body, listOf(2024, 2025, 2026)),
        )
    }

    @Test
    fun layerEditTimeComesFromEditingInfo() {
        // From the High Injury Network layer's ?f=json (2026-12-15).
        val layer =
            """{"name":"x","editingInfo":{"lastEditDate":1767832356882,"schemaLastEditDate":1767832356882,
               "dataLastEditDate":1767829007212}}"""
        assertEquals(1767829007212L, SourceQueries.layerDataEditedMs(layer))
        assertNull(SourceQueries.layerDataEditedMs("""{"name":"x"}"""))
    }
}
