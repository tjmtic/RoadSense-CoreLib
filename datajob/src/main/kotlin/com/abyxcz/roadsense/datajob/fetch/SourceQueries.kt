package com.abyxcz.roadsense.datajob.fetch

import com.abyxcz.roadsense.core.crime.CrimeKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** Where each public source lives (checked 2026-12-14), and the paged query that downloads it. */
object SourceQueries {
    const val STREETS_LAYER =
        "https://services5.arcgis.com/7nsPwEMP38bSkCjy/arcgis/rest/services/StreetsLA_Inventory/FeatureServer/0"
    const val HIN_LAYER =
        "https://services1.arcgis.com/tp9wqSVX1AitKgjd/arcgis/rest/services/" +
            "LA_Vision_Zero_High_Injury_Network_(2024)_Prioritization_Data_view/FeatureServer/2"
    const val CCRS_PACKAGE = "https://data.ca.gov/api/3/action/package_show?id=ccrs"
    const val CKAN_SEARCH = "https://data.ca.gov/api/3/action/datastore_search"
    const val CRIME_RESOURCE = "https://data.lacity.org/resource/k7nn-b2ep.json"

    /** LAPD's agency code in the crash data. */
    const val LAPD_NCIC = "1942"

    private const val ARCGIS_PAGE = 2000
    private const val CKAN_PAGE = 5000
    private const val SOCRATA_PAGE = 50_000

    private val json = Json { ignoreUnknownKeys = true }

    /** Every StreetsLA section, with only the fields the core reads. */
    fun streets(): PagedQuery =
        Queries.arcgis(
            "$STREETS_LAYER/query",
            geoJson("SECT_ID,ST_NAME,ST_FROM,ST_TO,PCI_STATUS"),
            ARCGIS_PAGE,
        )

    /** The vehicle layer of the High Injury Network (2024). */
    fun highInjuryNetwork(): PagedQuery =
        Queries.arcgis("$HIN_LAYER/query", geoJson("str_name"), ARCGIS_PAGE)

    /** LAPD's crashes in one yearly CCRS resource (find its id with [crashResourceIds]). */
    fun crashes(resourceId: String): PagedQuery =
        Queries.ckan(CKAN_SEARCH, resourceId, """{"NCIC Code":"$LAPD_NCIC"}""", CKAN_PAGE)

    /**
     * LAPD offenses of the driver-relevant kinds since [sinceDay] (an ISO date), oldest id first.
     */
    fun crime(sinceDay: String): PagedQuery {
        val codes =
            CrimeKind.entries.flatMap { it.nibrsCodes }.sorted().joinToString(",") { "'$it'" }
        val where = "date_occ >= '$sinceDay' AND nibr_code in ($codes)"
        val select = "uniquenibrno,date_occ,time_occ,nibr_code,premis_desc,hndrdth_lat,hndrdth_lon"
        return Queries.socrata(
            CRIME_RESOURCE,
            listOf("\$where" to where, "\$select" to select),
            "uniquenibrno",
            SOCRATA_PAGE,
        )
    }

    /**
     * CCRS resource ids by year, from a `package_show` response: its resources named
     * "Crashes_<year>".
     */
    fun crashResourceIds(packageShowBody: String, years: List<Int>): Map<Int, String> {
        val resources =
            json.parseToJsonElement(packageShowBody).jsonObject.getValue("result").jsonObject
        return resources
            .getValue("resources")
            .jsonArray
            .map { it.jsonObject }
            .mapNotNull { r ->
                val year =
                    r["name"]?.jsonPrimitive?.content?.removePrefix("Crashes_")?.toIntOrNull()
                val id = r["id"]?.jsonPrimitive?.content
                if (year == null || id == null || year !in years) null else year to id
            }
            .toMap()
    }

    /**
     * When a layer's data last changed (epoch ms), from its `?f=json` description; null if absent.
     */
    fun layerDataEditedMs(layerJsonBody: String): Long? {
        val info = json.parseToJsonElement(layerJsonBody).jsonObject["editingInfo"]?.jsonObject
        return info?.get("dataLastEditDate")?.jsonPrimitive?.longOrNull
    }

    private fun geoJson(fields: String): List<Pair<String, String>> =
        listOf(
            "where" to "1=1",
            "outFields" to fields,
            "outSR" to "4326",
            "orderByFields" to "OBJECTID",
            "f" to "geojson",
        )
}
