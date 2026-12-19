package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class SpikeDetectorTest {
    // Bumps as (seconds, m/s²) on 20 s of road texture. Some are under 0.3 s apart, one is under
    // the threshold, one is negative and one ends with the trip.
    private val bumps =
        listOf(
            1.0 to 5.0,
            1.2 to 7.5,
            2.5 to 6.0,
            2.7 to 4.0,
            4.0 to 3.3,
            5.5 to 9.0,
            6.1 to 2.0,
            8.0 to 4.5,
            8.25 to 5.0,
            8.5 to 5.5,
            11.0 to 12.0,
            14.0 to 3.05,
            16.0 to -8.0,
            19.95 to 6.0,
        )

    private fun road(i: Int): Double {
        val t = i / 100.0
        val texture = 0.4 * sin(2 * PI * 9 * t) + 0.2 * sin(2 * PI * 23 * t)
        return texture +
            bumps.sumOf { (at, size) ->
                val d = (t - at) / 0.06
                size * exp(-d * d) * cos(2 * PI * 6 * (t - at))
            }
    }

    private fun detect(signal: List<Double>): List<Spike> {
        val out = mutableListOf<Spike>()
        val detector = SpikeDetector({ out += it })
        signal.forEach(detector::add)
        detector.finish()
        return out
    }

    @Test
    fun matchesTheReference() {
        // turbref/signal.py detect_spikes over the same 2000 samples.
        val want =
            listOf(
                Spike(120L, 7.002043434841402, 50),
                Spike(250L, 6.000018473454373, 50),
                Spike(401L, 3.3969594087994843, 50),
                Spike(550L, 9.000000000000018, 50),
                Spike(850L, 5.49999985574355, 50),
                Spike(1100L, 11.999999999999964, 50),
                Spike(1401L, 3.1708832155763833, 40),
                Spike(1600L, 8.000000000000055, 50),
                Spike(1995L, 5.714589803375045, 50),
            )
        val got = detect(List(2000, ::road))
        assertEquals(want.map { it.index to it.durationMs }, got.map { it.index to it.durationMs })
        want.zip(got).forEach { (w, g) -> assertEquals(w.peak, g.peak, 1e-9) }
    }

    @Test
    fun aPlateauCountsOnceAndATripsEdgesDoNot() {
        assertEquals(listOf(Spike(2L, 5.0, 30)), detect(listOf(0.0, 1.0, 5.0, 5.0, 5.0, 0.0)))
        assertEquals(emptyList(), detect(listOf(9.0, 1.0, 0.0, 1.0, 9.0)))
        assertEquals(emptyList(), detect(emptyList()))
    }

    @Test
    fun aSpikeIsReportedOneSecondAfterItsPeak() {
        val out = mutableListOf<Spike>()
        val detector = SpikeDetector({ out += it })
        val signal = List(200) { if (it == 50) -4.0 else 0.0 }
        signal.take(150).forEach(detector::add)
        assertEquals(emptyList(), out)
        detector.add(signal[150])
        assertEquals(listOf(Spike(50L, 4.0, 10)), out)
    }
}
