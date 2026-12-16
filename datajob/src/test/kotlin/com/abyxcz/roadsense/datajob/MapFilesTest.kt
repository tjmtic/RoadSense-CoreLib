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

    private val result =
        Pipeline.run(
            SourcePages(
                streets = listOf(fixture.getValue("streets").toString()),
                highInjuryNetwork = listOf(fixture.getValue("highInjuryNetwork").toString()),
                crashes = fixture.getValue("crashes").jsonArray.map { it.toString() },
                crime = listOf(fixture.getValue("crime").toString()),
            ),
            Windows(endDay = "2026-12-15"),
        )

    private val dataDates =
        mapOf(
            Source.STREETS to "2026-11-20",
            Source.HIGH_INJURY_NETWORK to "2025-01-15",
            Source.CRASHES to "2026-12-10",
            Source.CRIME to "2026-12-01",
        )

    private val files = MapFiles.files(MapFiles.layers(result), dataDates, "2026-12-15")

    @Test
    fun everyLayerIsStampedWithItsSourcesDates() {
        val crashes = files.getValue("crashes.json.gz")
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
    fun itemsCarryWhatTheMapShows() {
        val street = items("streets.json.gz").first { it.text("id") == "4044300" }
        assertEquals("OLYMPIC BL", street.text("street"))
        assertEquals("true", street.text("hin"))
        val crash = items("crashes.json.gz").single()
        assertEquals("5026939", crash.text("id"))
        // The point is rounded to 5 decimals.
        val lat = crash.getValue("point").jsonArray[0].jsonPrimitive.content
        assertEquals(true, lat.substringAfter('.').length <= 5, lat)
        val section = items("sections.json.gz").first { it.text("id") == "5890500" }
        assertEquals(listOf("VEHICLE_THEFT"), section.getValue("crime").jsonObject.keys.toList())
    }

    @Test
    fun anUndatedSourceIsRefused() {
        assertFailsWith<IllegalArgumentException> {
            MapFiles.files(MapFiles.layers(result), dataDates - Source.CRIME, "2026-12-15")
        }
    }

    @Test
    fun writesGzipLayersAndAPlainIndex() {
        val dir = createTempDirectory("map-files").toFile()
        val written = MapFiles.write(dir, files)
        assertEquals(
            listOf(
                "crashes.json.gz",
                "crime.json.gz",
                "index.json",
                "sections.json.gz",
                "streets.json.gz",
            ),
            written.map { it.name }.sorted(),
        )
        val back =
            GZIPInputStream(dir.resolve("crime.json.gz").inputStream()).use {
                it.readBytes().decodeToString()
            }
        assertEquals(files.getValue("crime.json.gz"), Json.parseToJsonElement(back))
        dir.deleteRecursively()
    }

    private fun items(file: String): List<JsonObject> =
        files.getValue(file).getValue("items").jsonArray.map { it.jsonObject }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
}
