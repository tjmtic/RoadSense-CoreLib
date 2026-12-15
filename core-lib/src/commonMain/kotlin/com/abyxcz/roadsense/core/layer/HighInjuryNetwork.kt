package com.abyxcz.roadsense.core.layer

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.Segment
import com.abyxcz.roadsense.core.street.StreetName
import com.abyxcz.roadsense.core.street.StreetSection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/** One stretch of LADOT's High Injury Network (2024, vehicle layer): a street name and its line. */
data class HinLine(val street: String, val points: List<LatLon>)

/**
 * LADOT Vision Zero's High Injury Network: the streets with the most deaths and serious injuries.
 * Read from its ArcGIS layer (`f=geojson&outSR=4326`); a section is on the network when it is on
 * the same street and its midpoint lies within [ON_NETWORK_METERS] of one of that street's lines.
 */
object HighInjuryNetwork {
    const val ON_NETWORK_METERS = 20.0

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(geoJson: String): List<HinLine> =
        json.decodeFromString<Collection>(geoJson).features.mapNotNull { feature ->
            val street = StreetName.normalize(feature.properties.name.orEmpty())
            val points = feature.geometry?.points().orEmpty()
            if (street.isEmpty() || points.size < 2) null else HinLine(street, points)
        }

    /** The ids of [sections] on the network. */
    fun sectionsOn(sections: List<StreetSection>, lines: List<HinLine>): Set<String> {
        val linesByStreet = lines.groupBy { it.street }
        return sections
            .filter { section ->
                val mid = midpoint(section.points)
                linesByStreet[section.street].orEmpty().any { line ->
                    line.points.zipWithNext().any { (a, b) ->
                        Segment.distanceMeters(mid, a, b) <= ON_NETWORK_METERS
                    }
                }
            }
            .map { it.id }
            .toSet()
    }

    /** The middle vertex of a line with an odd count, else the midpoint of the two middle ones. */
    private fun midpoint(points: List<LatLon>): LatLon {
        val a = points[(points.size - 1) / 2]
        val b = points[points.size / 2]
        return LatLon((a.lat + b.lat) / 2, (a.lon + b.lon) / 2)
    }

    private fun Geometry.points(): List<LatLon> {
        val lines =
            if (type == "MultiLineString") coordinates.jsonArray else JsonArray(listOf(coordinates))
        return lines.flatMap { line ->
            line.jsonArray.map { pair ->
                LatLon(
                    lat = pair.jsonArray[1].jsonPrimitive.double,
                    lon = pair.jsonArray[0].jsonPrimitive.double,
                )
            }
        }
    }

    @Serializable private class Collection(val features: List<Feature> = emptyList())

    @Serializable private class Feature(val properties: Properties, val geometry: Geometry? = null)

    @Serializable private class Geometry(val type: String, val coordinates: JsonElement)

    @Serializable private class Properties(@SerialName("str_name") val name: String? = null)
}
