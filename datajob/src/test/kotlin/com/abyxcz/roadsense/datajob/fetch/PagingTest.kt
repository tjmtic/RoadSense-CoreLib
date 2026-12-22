package com.abyxcz.roadsense.datajob.fetch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PagingTest {
    /** Canned pages by URL; any other URL fails the test. */
    private class FakeHttp(private val pages: Map<String, String>) : HttpGet {
        val asked = mutableListOf<String>()

        override fun get(url: String): String {
            asked += url
            return pages[url] ?: error("unexpected $url")
        }
    }

    private val arcgisBase = "https://example.test/FeatureServer/0/query"

    private fun features(n: Int) =
        """{"type":"FeatureCollection","features":[${List(n) { """{"type":"Feature"}""" }.joinToString(",")}]}"""

    @Test
    fun arcgisPagesUntilAShortPage() {
        val query =
            Queries.arcgis(arcgisBase, listOf("where" to "1=1", "f" to "geojson"), pageSize = 2)
        val http =
            FakeHttp(
                mapOf(
                    "$arcgisBase?where=1%3D1&f=geojson&resultOffset=0&resultRecordCount=2" to
                        features(2),
                    "$arcgisBase?where=1%3D1&f=geojson&resultOffset=2&resultRecordCount=2" to
                        features(2),
                    "$arcgisBase?where=1%3D1&f=geojson&resultOffset=4&resultRecordCount=2" to
                        features(1),
                )
            )
        assertEquals(THREE_PAGES, fetchAll(http, query).size)
        assertEquals(THREE_PAGES, http.asked.size)
    }

    @Test
    fun anEmptyLastPageEndsIt() {
        val query = Queries.arcgis(arcgisBase, listOf("f" to "geojson"), pageSize = 2)
        val http =
            FakeHttp(
                mapOf(
                    "$arcgisBase?f=geojson&resultOffset=0&resultRecordCount=2" to features(2),
                    "$arcgisBase?f=geojson&resultOffset=2&resultRecordCount=2" to features(0),
                )
            )
        assertEquals(2, fetchAll(http, query).size)
    }

    @Test
    fun ckanEncodesItsFiltersAndPagesByOffset() {
        val search = "https://data.ca.gov/api/3/action/datastore_search"
        val query = Queries.ckan(search, "abc", """{"NCIC Code":"1942"}""", pageSize = 1)
        val first = query.urlFor(0)
        assertEquals(
            "$search?resource_id=abc&filters=%7B%22NCIC%20Code%22%3A%221942%22%7D&offset=0&limit=1",
            first,
        )
        val http =
            FakeHttp(
                mapOf(
                    first to """{"success":true,"result":{"records":[{"_id":1}]}}""",
                    query.urlFor(1) to """{"success":true,"result":{"records":[]}}""",
                )
            )
        assertEquals(2, fetchAll(http, query).size)
    }

    @Test
    fun socrataOrdersAndPages() {
        val resource = "https://data.lacity.org/resource/k7nn-b2ep.json"
        val query =
            Queries.socrata(
                resource,
                listOf("\$where" to "date_occ >= '2025-09-01'"),
                "uniquenibrno",
                pageSize = 2,
            )
        assertEquals(
            "$resource?%24where=date_occ%20%3E%3D%20%272025-09-01%27&%24order=uniquenibrno&%24limit=2&%24offset=2",
            query.urlFor(2),
        )
        val http = FakeHttp(mapOf(query.urlFor(0) to """[{"a":1}]"""))
        assertEquals(1, fetchAll(http, query).size)
    }

    @Test
    fun tooManyPagesFailsInsteadOfCuttingTheDataShort() {
        val endless =
            PagedQuery(pageSize = 1, maxPages = THREE_PAGES, urlFor = { "u$it" }, countIn = { 1 })
        assertFailsWith<IllegalStateException> { fetchAll({ "[1]" }, endless) }
    }

    private companion object {
        const val THREE_PAGES = 3
    }
}
