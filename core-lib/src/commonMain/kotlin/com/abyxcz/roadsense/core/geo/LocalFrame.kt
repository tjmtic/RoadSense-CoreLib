package com.abyxcz.roadsense.core.geo

import kotlin.math.PI
import kotlin.math.cos

/** A point in metres east and north of a [LocalFrame]'s origin. */
data class EastNorth(val east: Double, val north: Double)

/**
 * Flat metres around an origin, for distances within a few kilometres: good to about 0.1% over 10
 * km. Matches the Python reference's `LocalFrame` (`turbref/geo.py`).
 */
class LocalFrame(private val origin: LatLon) {
    private val metresPerDegLat = EARTH_RADIUS_M * PI / HALF_TURN_DEG
    private val metresPerDegLon = metresPerDegLat * cos(origin.lat * PI / HALF_TURN_DEG)

    fun toEastNorth(p: LatLon): EastNorth =
        EastNorth((p.lon - origin.lon) * metresPerDegLon, (p.lat - origin.lat) * metresPerDegLat)

    fun toLatLon(p: EastNorth): LatLon =
        LatLon(origin.lat + p.north / metresPerDegLat, origin.lon + p.east / metresPerDegLon)

    private companion object {
        const val EARTH_RADIUS_M = 6_371_008.8
        const val HALF_TURN_DEG = 180.0
    }
}
