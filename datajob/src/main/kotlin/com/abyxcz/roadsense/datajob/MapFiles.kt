package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.layer.HourlyCounts
import com.abyxcz.roadsense.core.layer.IsoDay
import com.abyxcz.roadsense.core.layer.SectionSummary
import com.abyxcz.roadsense.core.layer.Windows
import com.abyxcz.roadsense.core.source.Source
import java.io.File
import java.util.zip.GZIPOutputStream
import kotlin.math.roundToLong
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * One map layer: its name, the sources it is made from, and its items. A [drawn] layer's items are
 * GeoJSON features, which the app hands to the map as they are: it is written as plain
 * `<name>.geojson`. The others are read by the app itself and written as gzip JSON,
 * `<name>.json.gzip`: never `.gz`, which Android's asset packaging unzips and drops from the name,
 * so the app would not find the file there.
 */
data class MapLayer(
    val name: String,
    val sources: List<Source>,
    val items: List<JsonElement>,
    val drawn: Boolean = false,
) {
    val file: String
        get() = if (drawn) "$name.geojson" else "$name.json.gzip"
}

/**
 * The map files the app ships with: the drawn layers as GeoJSON (`streets`, `crashes`, `crime`),
 * the per-section table as gzip JSON (`sections.json.gzip`), and an `index.json` that lists them.
 * Every file is stamped with the day it was made and the date each of its sources' data runs to, so
 * the app can always say how old a layer is. The map reads GeoJSON natively; read in Kotlin first,
 * 51 MB of layers took ~10 s and ~1 GB on iOS.
 */
object MapFiles {
    private const val HOUR_AT = 11 // "2026-03-18T06:00": the hour starts at index 11
    private const val SIMPLIFY_METERS = 1.0

    /**
     * The four layers, from a pipeline run. The map shows each layer's window, so the drawn crash
     * and crime layers keep only the [windows]' current ones (crashes 12 months, crime 90 days);
     * the year-earlier counts live in the section table. Street lines are simplified at 1 m and
     * carry what the map draws: grade and the High Injury Network.
     */
    fun layers(result: PipelineResult, windows: Windows): List<MapLayer> {
        val end =
            requireNotNull(IsoDay.epochDay(windows.endDay)) { "bad end day ${windows.endDay}" }
        fun current(at: String, days: Int): Boolean {
            val day = IsoDay.epochDay(at) ?: return false
            return end - day in 0 until days
        }
        return listOf(
            MapLayer(
                "streets",
                listOf(Source.STREETS, Source.HIGH_INJURY_NETWORK),
                result.sections.map { s ->
                    GeoJson.feature(
                        GeoJson.line(LineSimplifier.simplify(s.points, SIMPLIFY_METERS))
                    ) {
                        put("id", s.id)
                        put("grade", s.grade.name)
                        put("hin", s.id in result.onHighInjuryNetwork)
                    }
                },
                drawn = true,
            ),
            MapLayer(
                "crashes",
                listOf(Source.CRASHES, Source.STREETS),
                result.crashes
                    .filter { current(it.first.occurredAt, windows.crashDays) }
                    .map { (c, at) ->
                        GeoJson.feature(GeoJson.point(at)) {
                            put("id", c.id)
                            put("at", c.occurredAt)
                            put("hour", hour(c.occurredAt))
                            put("injured", c.injured)
                            put("killed", c.killed)
                            put("hitAndRun", c.hitAndRun)
                            put("type", c.collisionType)
                        }
                    },
                drawn = true,
            ),
            MapLayer(
                "crime",
                listOf(Source.CRIME),
                result.crime
                    .filter { current(it.occurredAt, windows.crimeDays) }
                    .map { c ->
                        GeoJson.feature(GeoJson.point(c.point)) {
                            put("id", c.id)
                            put("at", c.occurredAt)
                            put("hour", hour(c.occurredAt))
                            put("kind", c.kind.name)
                        }
                    },
                drawn = true,
            ),
            MapLayer("sections", Source.entries, result.summaries.map { summary(it) }),
        )
    }

    /**
     * Each layer as its file's JSON. [dataDates] holds the day each source's data runs to; a layer
     * whose source has no date is refused, because an undated layer is never shipped.
     */
    fun files(
        layers: List<MapLayer>,
        dataDates: Map<Source, String>,
        generatedOn: String,
    ): Map<String, JsonObject> {
        val layerFiles = layers.associate { layer ->
            layer.file to
                buildJsonObject {
                    if (layer.drawn) put("type", "FeatureCollection")
                    put("layer", layer.name)
                    put("generatedOn", generatedOn)
                    put("dataDates", dates(layer, dataDates))
                    put(if (layer.drawn) "features" else "items", JsonArray(layer.items))
                }
        }
        val index = buildJsonObject {
            put("generatedOn", generatedOn)
            putJsonArray("layers") {
                layers.forEach { layer ->
                    add(
                        buildJsonObject {
                            put("layer", layer.name)
                            put("file", layer.file)
                            put("items", layer.items.size)
                            put("dataDates", dates(layer, dataDates))
                        }
                    )
                }
            }
        }
        return layerFiles + ("index.json" to index)
    }

    /** Writes [files] into [dir]: `.gzip` names gzipped, the rest as plain text. */
    fun write(dir: File, files: Map<String, JsonObject>): List<File> {
        dir.mkdirs()
        return files.map { (name, json) ->
            val file = File(dir, name)
            val bytes = json.toString().toByteArray()
            if (name.endsWith(".gzip")) {
                GZIPOutputStream(file.outputStream()).use { it.write(bytes) }
            } else {
                file.writeBytes(bytes)
            }
            file
        }
    }

    private fun dates(layer: MapLayer, dataDates: Map<Source, String>): JsonObject =
        buildJsonObject {
            layer.sources.forEach { source ->
                val day =
                    requireNotNull(dataDates[source]) {
                        "layer ${layer.name} needs the data date of ${source.id}"
                    }
                put(source.id, day)
            }
        }

    /** The hour of day of a local time ("2026-03-18T06:00" -> 6), for the time-of-day filter. */
    private fun hour(localTime: String): Int? = localTime.drop(HOUR_AT).take(2).toIntOrNull()

    private fun summary(s: SectionSummary): JsonObject = buildJsonObject {
        put("id", s.sectionId)
        put("crashes", counts(s.crashes))
        put("injuryCrashes", counts(s.injuryCrashes))
        putJsonObject("crime") {
            s.crime
                .filterValues { it.currentTotal + it.yearEarlierTotal > 0 }
                .forEach { (kind, c) -> put(kind.name, counts(c)) }
        }
    }

    private fun counts(c: HourlyCounts): JsonObject = buildJsonObject {
        put("current", JsonArray(c.current.map { JsonPrimitive(it) }))
        put("yearEarlier", JsonArray(c.yearEarlier.map { JsonPrimitive(it) }))
    }
}

/** GeoJSON geometry for the drawn layers. */
private object GeoJson {
    private const val COORD_SCALE = 100_000.0 // 5 decimals: about a metre

    fun feature(
        geometry: JsonObject,
        properties: JsonObjectBuilder.() -> Unit,
    ): JsonObject = buildJsonObject {
        put("type", "Feature")
        put("geometry", geometry)
        putJsonObject("properties", properties)
    }

    fun point(p: LatLon): JsonObject = buildJsonObject {
        put("type", "Point")
        put("coordinates", position(p))
    }

    fun line(points: List<LatLon>): JsonObject = buildJsonObject {
        put("type", "LineString")
        put("coordinates", JsonArray(points.map { position(it) }))
    }

    // GeoJSON writes longitude first.
    private fun position(p: LatLon): JsonArray = buildJsonArray {
        add(JsonPrimitive(round(p.lon)))
        add(JsonPrimitive(round(p.lat)))
    }

    private fun round(value: Double): Double = (value * COORD_SCALE).roundToLong() / COORD_SCALE
}
