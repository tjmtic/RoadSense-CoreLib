package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.layer.Windows
import com.abyxcz.roadsense.core.source.Source
import java.util.zip.GZIPInputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MapFilesTest {
    // The pipeline test's pages (pipeline-fixture.json): real sections, network lines and crashes.
    private val fixture =
        Json.parseToJsonElement(
                requireNotNull(javaClass.getResource("/pipeline-fixture.json")).readText()
            )
            .jsonObject

    private val windows = Windows(endDay = "2026-12-15")

    private val result =
        Pipeline.run(
            SourcePages(
                streets = listOf(fixture.getValue("streets").toString()),
                highInjuryNetwork = listOf(fixture.getValue("highInjuryNetwork").toString()),
                crashes = fixture.getValue("crashes").jsonArray.map { it.toString() },
                crime = listOf(fixture.getValue("crime").toString()),
            ),
            windows,
        )

    private val dataDates =
        mapOf(
            Source.STREETS to "2026-11-20",
            Source.HIGH_INJURY_NETWORK to "2025-01-15",
            Source.CRASHES to "2026-12-10",
            Source.CRIME to "2026-12-01",
        )

    private val files = MapFiles.files(MapFiles.layers(result, windows), dataDates, "2026-12-15")

    @Test
    fun everyLayerIsStampedWithItsSourcesDates() {
        val crashes = files.getValue("crashes.geojson")
        assertEquals("2026-12-15", crashes.getValue("generatedOn").jsonPrimitive.content)
        assertEquals(
            mapOf("ccrs" to "2026-12-10", "streetsla-inventory" to "2026-11-20"),
            crashes.getValue("dataDates").jsonObject.mapValues { it.value.jsonPrimitive.content },
        )
        val index = files.getValue("index.json").getValue("layers").jsonArray
        assertEquals(
            listOf("streets" to 4, "crashes" to 1, "crime" to 1, "sections" to 2),
            index.map {
                it.jsonObject.getValue("layer").jsonPrimitive.content to
                    it.jsonObject.getValue("items").jsonPrimitive.content.toInt()
            },
        )
    }

    @Test
    fun drawnLayersAreGeoJsonFeaturesWithWhatTheMapShows() {
        assertEquals("FeatureCollection", files.getValue("streets.geojson").text("type"))
        val street = features("streets.geojson").first { it.property("id") == "4044300" }
        assertEquals("LineString", street.getValue("geometry").jsonObject.text("type"))
        assertEquals("POOR", street.property("grade"))
        assertEquals("true", street.property("hin"))
        val crash = features("crashes.geojson").single()
        assertEquals("5026939", crash.property("id"))
        assertEquals(
            crash.property("at").substring(11, 13).toInt().toString(),
            crash.property("hour"),
        )
        // Longitude first, as GeoJSON writes it, rounded to 5 decimals.
        val (lon, lat) =
            crash.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.map {
                it.jsonPrimitive.content
            }
        assertEquals(true, lon.startsWith("-118."), lon)
        assertEquals(true, lat.startsWith("34.") && lat.substringAfter('.').length <= 5, lat)
    }

    @Test
    fun drawnLayersKeepOnlyTheCurrentWindows() {
        val later = Windows(endDay = "2028-12-15")
        val layers = MapFiles.layers(result, later).associateBy { it.name }
        assertEquals(1, features("crashes.geojson").size)
        assertEquals(0, layers.getValue("crashes").items.size)
        assertEquals(0, layers.getValue("crime").items.size)
        // The streets and the section table do not depend on the windows.
        assertEquals(4, layers.getValue("streets").items.size)
        assertEquals(result.summaries.size, layers.getValue("sections").items.size)
    }

    @Test
    fun theSectionTableKeepsItsItems() {
        val section =
            files
                .getValue("sections.json.gzip")
                .getValue("items")
                .jsonArray
                .map { it.jsonObject }
                .first { it.text("id") == "5890500" }
        assertEquals(listOf("VEHICLE_THEFT"), section.getValue("crime").jsonObject.keys.toList())
    }

    @Test
    fun noFileIsNamedGz() {
        // Android's asset packaging unzips a `.gz` file and drops the extension from its name.
        assertEquals(emptyList(), files.keys.filter { it.endsWith(".gz") })
    }

    @Test
    fun anUndatedSourceIsRefused() {
        assertFailsWith<IllegalArgumentException> {
            MapFiles.files(MapFiles.layers(result, windows), dataDates - Source.CRIME, "2026-12-15")
        }
    }

    @Test
    fun writesGeoJsonLayersAGzipTableAndAPlainIndex() {
        val dir = createTempDirectory("map-files").toFile()
        val written = MapFiles.write(dir, files)
        assertEquals(
            listOf(
                "crashes.geojson",
                "crime.geojson",
                "index.json",
                "sections.json.gzip",
                "streets.geojson",
            ),
            written.map { it.name }.sorted(),
        )
        val back =
            GZIPInputStream(dir.resolve("sections.json.gzip").inputStream()).use {
                it.readBytes().decodeToString()
            }
        assertEquals(files.getValue("sections.json.gzip"), Json.parseToJsonElement(back))
        assertEquals(
            files.getValue("crime.geojson"),
            Json.parseToJsonElement(dir.resolve("crime.geojson").readText()),
        )
        dir.deleteRecursively()
    }

    private fun features(file: String): List<JsonObject> =
        files.getValue(file).getValue("features").jsonArray.map { it.jsonObject }

    private fun JsonObject.property(key: String): String =
        getValue("properties").jsonObject.text(key)

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
}
