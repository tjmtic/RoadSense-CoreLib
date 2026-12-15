package com.abyxcz.roadsense.core.geo

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values computed independently in Python (haversine, R = 6,371,008.8 m).
class GeoTest {
    // Both ends of StreetsLA section 4050700 (W OLYMPIC BL, SCHUMACHER DR to LA CIENEGA BL).
    private val a = LatLon(34.0594945748754, -118.375789644511)
    private val b = LatLon(34.059466543261, -118.376186157692)

    @Test
    fun distanceIsHaversine() {
        assertEquals(36.659663, Geo.distanceMeters(a, b), 1e-5)
        assertEquals(
            23094.162,
            Geo.distanceMeters(LatLon(34.0522, -118.2437), LatLon(34.0195, -118.4912)),
            1e-3,
        )
        assertEquals(0.0, Geo.distanceMeters(a, a), 1e-9)
    }

    @Test
    fun offsetMovesByBearingAndDistance() {
        // A crash report's "S 147 F": 147 feet south of the intersection.
        val south = Geo.offset(a, 180.0, 147 * Geo.METERS_PER_FOOT)
        assertEquals(34.059091629, south.lat, 1e-8)
        assertEquals(-118.375789645, south.lon, 1e-8)
        val east = Geo.offset(a, 90.0, 100.0)
        assertEquals(34.059494575, east.lat, 1e-8)
        assertEquals(-118.374704107, east.lon, 1e-8)
        assertEquals(100.0, Geo.distanceMeters(a, east), 1e-3)
    }

    @Test
    fun segmentDistanceUsesTheNearestPointOfTheSegment() {
        val mid = LatLon((a.lat + b.lat) / 2 + 0.0001, (a.lon + b.lon) / 2)
        assertEquals(11.0792, Segment.distanceMeters(mid, a, b), 1e-3)
        val beyondB = LatLon(34.0594, -118.3765)
        assertEquals(29.8431, Segment.distanceMeters(beyondB, a, b), 1e-3)
        assertEquals(Geo.distanceMeters(beyondB, a), Segment.distanceMeters(beyondB, a, a), 0.05)
    }
}
