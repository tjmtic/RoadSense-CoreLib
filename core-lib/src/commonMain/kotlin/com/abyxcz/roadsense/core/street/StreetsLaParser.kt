package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.LatLon
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads the StreetsLA inventory as its ArcGIS service returns it with `f=geojson&outSR=4326`: a
 * FeatureCollection of LineStrings whose coordinates are [lon, lat]. A feature without an id, a
 * street name or at least two points is skipped.
 */
object StreetsLaParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(geoJson: String): List<StreetSection> =
        json.decodeFromString<FeatureCollection>(geoJson).features.mapNotNull { it.toSection() }

    private fun Feature.toSection(): StreetSection? {
        val id = properties.sectId
        val points = geometry?.points().orEmpty()
        val street = StreetName.normalize(properties.name.orEmpty())
        if (id == null || street.isEmpty() || points.size < 2) return null
        return StreetSection(
            id = id,
            street = street,
            from = StreetName.normalize(properties.from.orEmpty()),
            to = StreetName.normalize(properties.to.orEmpty()),
            grade = PavementGrade.of(properties.pciStatus),
            points = points,
        )
    }

    /** A LineString's points, or every part of a MultiLineString one after another. */
    private fun Geometry.points(): List<LatLon> {
        val lines =
            if (type == "MultiLineString") coordinates.jsonArray else JsonArray(listOf(coordinates))
        return lines.flatMap { line -> line.jsonArray.map { it.toLatLon() } }
    }

    private fun JsonElement.toLatLon(): LatLon {
        val pair = jsonArray
        return LatLon(lat = pair[1].jsonPrimitive.double, lon = pair[0].jsonPrimitive.double)
    }

    @Serializable private class FeatureCollection(val features: List<Feature> = emptyList())

    @Serializable private class Feature(val properties: Properties, val geometry: Geometry? = null)

    @Serializable private class Geometry(val type: String, val coordinates: JsonElement)

    @Serializable
    private class Properties(
        @SerialName("SECT_ID") val sectId: String? = null,
        @SerialName("ST_NAME") val name: String? = null,
        @SerialName("ST_FROM") val from: String? = null,
        @SerialName("ST_TO") val to: String? = null,
        @SerialName("PCI_STATUS") val pciStatus: String? = null,
    )
}
