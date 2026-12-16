package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.layer.HourlyCounts
import com.abyxcz.roadsense.core.layer.SectionSummary
import com.abyxcz.roadsense.core.source.Source
import java.io.File
import java.util.zip.GZIPOutputStream
import kotlin.math.roundToLong
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** One map layer: its name, the sources it is made from, and its items. */
data class MapLayer(val name: String, val sources: List<Source>, val items: List<JsonElement>)

/**
 * The map files the app ships with: one gzip JSON per layer (`<layer>.json.gz`) and an `index.json`
 * that lists them. Every file is stamped with the day it was made and the date each of its sources'
 * data runs to, so the app can always say how old a layer is.
 */
object MapFiles {
    private const val COORD_SCALE = 100_000.0 // 5 decimals: about a metre

    /** The four layers, from a pipeline run. */
    fun layers(result: PipelineResult): List<MapLayer> =
        listOf(
            MapLayer(
                "streets",
                listOf(Source.STREETS, Source.HIGH_INJURY_NETWORK),
                result.sections.map { s ->
                    buildJsonObject {
                        put("id", s.id)
                        put("street", s.street)
                        put("from", s.from)
                        put("to", s.to)
                        put("grade", s.grade.name)
                        put("hin", s.id in result.onHighInjuryNetwork)
                        put("points", JsonArray(s.points.map { point(it) }))
                    }
                },
            ),
            MapLayer(
                "crashes",
                listOf(Source.CRASHES, Source.STREETS),
                result.crashes.map { (c, at) ->
                    buildJsonObject {
                        put("id", c.id)
                        put("at", c.occurredAt)
                        put("point", point(at))
                        put("injured", c.injured)
                        put("killed", c.killed)
                        put("hitAndRun", c.hitAndRun)
                        put("type", c.collisionType)
                    }
                },
            ),
            MapLayer(
                "crime",
                listOf(Source.CRIME),
                result.crime.map { c ->
                    buildJsonObject {
                        put("id", c.id)
                        put("at", c.occurredAt)
                        put("kind", c.kind.name)
                        put("point", point(c.point))
                    }
                },
            ),
            MapLayer("sections", Source.entries, result.summaries.map { summary(it) }),
        )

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
            "${layer.name}.json.gz" to
                buildJsonObject {
                    put("layer", layer.name)
                    put("generatedOn", generatedOn)
                    put("dataDates", dates(layer, dataDates))
                    put("items", JsonArray(layer.items))
                }
        }
        val index = buildJsonObject {
            put("generatedOn", generatedOn)
            putJsonArray("layers") {
                layers.forEach { layer ->
                    add(
                        buildJsonObject {
                            put("layer", layer.name)
                            put("file", "${layer.name}.json.gz")
                            put("items", layer.items.size)
                            put("dataDates", dates(layer, dataDates))
                        }
                    )
                }
            }
        }
        return layerFiles + ("index.json" to index)
    }

    /** Writes [files] into [dir]: `.gz` names gzipped, the rest as plain text. */
    fun write(dir: File, files: Map<String, JsonObject>): List<File> {
        dir.mkdirs()
        return files.map { (name, json) ->
            val file = File(dir, name)
            val bytes = json.toString().toByteArray()
            if (name.endsWith(".gz")) {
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

    private fun point(p: LatLon): JsonArray = buildJsonArray {
        add(JsonPrimitive(round(p.lat)))
        add(JsonPrimitive(round(p.lon)))
    }

    private fun round(value: Double): Double = (value * COORD_SCALE).roundToLong() / COORD_SCALE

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
