package com.abyxcz.roadsense.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals

class CoreConventionTest {
    @Test
    fun iosFlatFaceUpReadsLikeAndroid() {
        // A phone flat and face up at rest: iOS gravity z = -1 g, Android +9.80665 m/s².
        assertEquals(9.80665, CoreConvention.iosGToCore(-1.0), 1e-12)
        assertEquals(-4.903325, CoreConvention.iosGToCore(0.5), 1e-12)
        assertEquals(0.0, CoreConvention.iosGToCore(0.0), 1e-12)
    }

    @Test
    fun secondsSinceBootBecomeNanoseconds() {
        assertEquals(12_500_000_000L, CoreConvention.secondsToNanos(12.5))
        assertEquals(1L, CoreConvention.secondsToNanos(1e-9))
        assertEquals(0L, CoreConvention.secondsToNanos(0.0))
    }

    @Test
    fun wallTimeLandsOnTheMotionClock() {
        // Anchor taken at start: uptime 5 s, wall 1797500000000 ms. A fix 1.5 s later.
        assertEquals(
            6_500_000_000L,
            CoreConvention.wallToMotionNanos(
                1_797_500_001_500L,
                1_797_500_000_000L,
                5_000_000_000L,
            ),
        )
        assertEquals(
            4_000_000_000L,
            CoreConvention.wallToMotionNanos(
                1_797_499_999_000L,
                1_797_500_000_000L,
                5_000_000_000L,
            ),
        )
    }
}
