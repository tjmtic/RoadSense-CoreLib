package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.Segment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LineSimplifierTest {
    // Real StreetsLA sections (lat, lon to 5 decimals, as the map files write them).
    // Sunburst St 5158600: ten points on one straight line.
    private val sunburst =
        listOf(
                -118.48945,
                -118.48993,
                -118.48997,
                -118.49001,
                -118.49003,
                -118.49024,
                -118.49026,
                -118.4903,
                -118.49036,
                -118.49058,
            )
            .map { LatLon(34.23474, it) }

    // Grand View Dr 2318800: a hillside curve.
    private val grandView =
        listOf(
            LatLon(34.10259, -118.37487),
            LatLon(34.10268, -118.3754),
            LatLon(34.10295, -118.37541),
            LatLon(34.10321, -118.37569),
            LatLon(34.10331, -118.37586),
            LatLon(34.10349, -118.37614),
            LatLon(34.10357, -118.37653),
        )

    @Test
    fun aStraightLineKeepsOnlyItsEnds() {
        assertEquals(
            listOf(sunburst.first(), sunburst.last()),
            LineSimplifier.simplify(sunburst, 1.0),
        )
    }

    @Test
    fun aCurveKeepsItsEndsAndStaysWithinTheTolerance() {
        val simple = LineSimplifier.simplify(grandView, 1.0)
        assertEquals(grandView.first(), simple.first())
        assertEquals(grandView.last(), simple.last())
        assertTrue(simple.size in 3 until grandView.size, "$simple")
        grandView.forEach { p ->
            val nearest = simple.zipWithNext().minOf { (a, b) -> Segment.distanceMeters(p, a, b) }
            assertTrue(nearest <= 1.0, "$p is $nearest m off the simplified line")
        }
    }

    @Test
    fun aShortLineIsLeftAlone() {
        assertEquals(grandView.take(2), LineSimplifier.simplify(grandView.take(2), 1.0))
        assertEquals(grandView, LineSimplifier.simplify(grandView, 0.0))
    }
}
