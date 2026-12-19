package com.abyxcz.roadsense.datajob.fetch

import java.net.URLEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * One paged query: the URL for the page that starts at an offset, and how many items a page holds.
 */
class PagedQuery(
    val pageSize: Int,
    val maxPages: Int,
    val urlFor: (offset: Int) -> String,
    val countIn: (body: String) -> Int,
)

/** Builds the paged queries of the three APIs the sources use. */
object Queries {
    const val DEFAULT_MAX_PAGES = 1000

    /** An ArcGIS FeatureServer layer query (`.../FeatureServer/<n>/query`) returning GeoJSON. */
    fun arcgis(query: String, params: List<Pair<String, String>>, pageSize: Int): PagedQuery =
        PagedQuery(
            pageSize,
            DEFAULT_MAX_PAGES,
            { offset ->
                url(
                    query,
                    params +
                        listOf("resultOffset" to "$offset", "resultRecordCount" to "$pageSize"),
                )
            },
            { body -> json.parseToJsonElement(body).jsonObject.array("features").size },
        )

    /** A CKAN `datastore_search` (data.ca.gov) of one resource, with exact-match [filtersJson]. */
    fun ckan(search: String, resourceId: String, filtersJson: String, pageSize: Int): PagedQuery =
        PagedQuery(
            pageSize,
            DEFAULT_MAX_PAGES,
            { offset ->
                val params =
                    listOf(
                        "resource_id" to resourceId,
                        "filters" to filtersJson,
                        "offset" to "$offset",
                        "limit" to "$pageSize",
                    )
                url(search, params)
            },
            { body ->
                json
                    .parseToJsonElement(body)
                    .jsonObject
                    .getValue("result")
                    .jsonObject
                    .array("records")
                    .size
            },
        )

    /**
     * A Socrata resource (`.../resource/<id>.json`) with SoQL [params]; [order] keeps pages stable.
     */
    fun socrata(
        resource: String,
        params: List<Pair<String, String>>,
        order: String,
        pageSize: Int,
    ): PagedQuery =
        PagedQuery(
            pageSize,
            DEFAULT_MAX_PAGES,
            { offset ->
                url(
                    resource,
                    params +
                        listOf(
                            "\$order" to order,
                            "\$limit" to "$pageSize",
                            "\$offset" to "$offset",
                        ),
                )
            },
            { body -> json.parseToJsonElement(body).jsonArray.size },
        )

    /**
     * [base] with [params] as a query string, each name and value percent-encoded (spaces as %20).
     */
    fun url(base: String, params: List<Pair<String, String>>): String =
        base +
            "?" +
            params.joinToString("&") { (name, value) -> "${encode(name)}=${encode(value)}" }

    private fun encode(text: String): String =
        URLEncoder.encode(text, Charsets.UTF_8).replace("+", "%20")

    private fun JsonObject.array(name: String): JsonArray =
        this[name]?.jsonArray ?: JsonArray(emptyList())

    private val json = Json { ignoreUnknownKeys = true }
}

/**
 * Fetches every page of [query], in order, stopping at the first page with fewer than a page's
 * items.
 */
fun fetchAll(http: HttpGet, query: PagedQuery): List<String> {
    val pages = mutableListOf<String>()
    var done = false
    while (!done) {
        check(pages.size < query.maxPages) {
            "more than ${query.maxPages} pages: refusing to cut the data short"
        }
        val body = http.get(query.urlFor(pages.size * query.pageSize))
        pages += body
        done = query.countIn(body) < query.pageSize
    }
    return pages
}
