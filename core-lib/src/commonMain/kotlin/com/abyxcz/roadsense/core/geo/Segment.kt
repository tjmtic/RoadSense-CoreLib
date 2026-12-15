package com.abyxcz.roadsense.core.geo

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

/** Distance from a point to a line segment, on a flat local map centred on the point. */
object Segment {
    private const val DEG_TO_RAD = PI / 180.0
    private const val METERS_PER_DEGREE = Geo.EARTH_RADIUS_M * DEG_TO_RAD

    /** Shortest distance in metres from [p] to the segment [a]–[b] (to an end if past it). */
    fun distanceMeters(p: LatLon, a: LatLon, b: LatLon): Double {
        val xScale = METERS_PER_DEGREE * cos(p.lat * DEG_TO_RAD)
        val ax = (a.lon - p.lon) * xScale
        val ay = (a.lat - p.lat) * METERS_PER_DEGREE
        val dx = (b.lon - a.lon) * xScale
        val dy = (b.lat - a.lat) * METERS_PER_DEGREE
        val lengthSquared = dx * dx + dy * dy
        val t =
            if (lengthSquared == 0.0) 0.0
            else (-(ax * dx + ay * dy) / lengthSquared).coerceIn(0.0, 1.0)
        return hypot(ax + t * dx, ay + t * dy)
    }
}
