package com.abyxcz.roadsense.core.geo

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A point in WGS84 degrees: [lat] north, [lon] east (Los Angeles lon is negative). */
data class LatLon(val lat: Double, val lon: Double)

/** Distances in metres; angles in degrees. Mean Earth radius, good to ~0.3% over a city. */
object Geo {
    const val EARTH_RADIUS_M = 6_371_008.8
    const val METERS_PER_FOOT = 0.3048
    private const val DEG_TO_RAD = PI / 180.0
    private const val HALF = 0.5

    /** Great-circle (haversine) distance between [a] and [b], in metres. */
    fun distanceMeters(a: LatLon, b: LatLon): Double {
        val p1 = a.lat * DEG_TO_RAD
        val p2 = b.lat * DEG_TO_RAD
        val dp = p2 - p1
        val dl = (b.lon - a.lon) * DEG_TO_RAD
        val h =
            sin(dp * HALF) * sin(dp * HALF) + cos(p1) * cos(p2) * sin(dl * HALF) * sin(dl * HALF)
        return 2 * EARTH_RADIUS_M * asin(sqrt(h))
    }

    /**
     * The point [meters] from [from] toward [bearingDeg] (0 = north, 90 = east), on a flat local
     * map.
     */
    fun offset(from: LatLon, bearingDeg: Double, meters: Double): LatLon {
        val b = bearingDeg * DEG_TO_RAD
        val north = meters * cos(b)
        val east = meters * sin(b)
        val lat = from.lat + north / EARTH_RADIUS_M / DEG_TO_RAD
        val lon = from.lon + east / (EARTH_RADIUS_M * cos(from.lat * DEG_TO_RAD)) / DEG_TO_RAD
        return LatLon(lat, lon)
    }
}
