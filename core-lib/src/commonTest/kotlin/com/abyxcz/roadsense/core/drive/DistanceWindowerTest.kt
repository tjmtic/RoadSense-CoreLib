package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceWindowerTest {
    private fun cut(speeds: List<Double>): List<Stretch> {
        val out = mutableListOf<Stretch>()
        val windower = DistanceWindower { out += it }
        speeds.forEach(windower::add)
        return out
    }

    @Test
    fun matchesTheReference() {
        // turbref/signal.py extract over 30 s at 5 to 15 m/s: each window's samples and metres.
        val want =
            listOf(
                Stretch(0L, 188L, 25.043737181203205),
                Stretch(188L, 393L, 24.977836105849022),
                Stretch(393L, 746L, 25.05657681389541),
                Stretch(746L, 922L, 24.995939052159045),
                Stretch(922L, 1167L, 24.945355216400117),
                Stretch(1167L, 1485L, 25.041971697787716),
                Stretch(1485L, 1657L, 24.967182489324216),
                Stretch(1657L, 1964L, 25.007899660235466),
                Stretch(1964L, 2221L, 25.060511773861265),
                Stretch(2221L, 2396L, 25.013776285064807),
                Stretch(2396L, 2743L, 24.890277055392886),
                Stretch(2743L, 2955L, 25.099289759754356),
            )
        val got = cut(List(3000) { 10.0 + 5.0 * sin(2 * PI * it / 700) })
        assertEquals(want.map { it.first to it.end }, got.map { it.first to it.end })
        want.zip(got).forEach { (w, g) -> assertEquals(w.distanceM, g.distanceM, 1e-9) }
    }

    @Test
    fun standingStillMakesNoStretch() {
        assertEquals(emptyList(), cut(List(6000) { 0.0 }))
        assertEquals(emptyList(), cut(emptyList()))
    }
}
