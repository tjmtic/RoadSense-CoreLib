package com.abyxcz.roadsense.core.map

import com.abyxcz.roadsense.core.crime.CrimeKind
import com.abyxcz.roadsense.core.layer.HourlyCounts
import com.abyxcz.roadsense.core.source.Source
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The map files' `index.json`: the day they were made, and each layer's file, size and dates. */
@Serializable
data class MapIndex(val generatedOn: String, val layers: List<MapIndexEntry>) {
    fun layer(name: String): MapIndexEntry? = layers.firstOrNull { it.layer == name }
}

/** One layer in [MapIndex]. [dataDates] maps a source's id to the day its data runs to. */
@Serializable
data class MapIndexEntry(
    val layer: String,
    val file: String,
    val items: Int,
    val dataDates: Map<String, String>,
) {
    fun dataDate(source: Source): String? = dataDates[source.id]
}

/** The section table (`sections.json.gzip`): every section with anything counted, and its dates. */
@Serializable
data class MapSections(
    val layer: String,
    val generatedOn: String,
    val dataDates: Map<String, String>,
    val items: List<MapSection>,
) {
    fun dataDate(source: Source): String? = dataDates[source.id]
}

/**
 * A section's counts by hour of day, in the window and a year earlier; crime only by kinds seen.
 */
@Serializable
data class MapSection(
    val id: String,
    val crashes: MapCounts,
    val injuryCrashes: MapCounts,
    val crime: Map<CrimeKind, MapCounts> = emptyMap(),
)

/** 24 counts, one per hour of day (local time), now and a year earlier. */
@Serializable
data class MapCounts(val current: List<Int>, val yearEarlier: List<Int>) {
    val hourly: HourlyCounts
        get() = HourlyCounts(current, yearEarlier)

    operator fun plus(other: MapCounts) =
        MapCounts(
            current.zip(other.current, Int::plus),
            yearEarlier.zip(other.yearEarlier, Int::plus),
        )

    companion object {
        private const val HOURS = 24
        val NONE = MapCounts(List(HOURS) { 0 }, List(HOURS) { 0 })
    }
}

/** Reads the map files' index and section table (after [gunzip] for `sections.json.gzip`). */
object MapData {
    private val json = Json { ignoreUnknownKeys = true }

    fun index(text: String): MapIndex = json.decodeFromString(text)

    fun sections(text: String): MapSections = json.decodeFromString(text)

    /**
     * The counts of several sections added up hour by hour, under [id]: the area around an address.
     * Sections with nothing counted are not in the table, and add nothing.
     */
    fun sum(id: String, sections: List<MapSection>): MapSection =
        MapSection(
            id = id,
            crashes = sections.fold(MapCounts.NONE) { acc, s -> acc + s.crashes },
            injuryCrashes = sections.fold(MapCounts.NONE) { acc, s -> acc + s.injuryCrashes },
            crime =
                CrimeKind.entries
                    .associateWith { kind ->
                        sections.fold(MapCounts.NONE) { acc, s ->
                            acc + (s.crime[kind] ?: MapCounts.NONE)
                        }
                    }
                    .filterValues { it.hourly.currentTotal + it.hourly.yearEarlierTotal > 0 },
        )
}
