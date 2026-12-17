package com.abyxcz.roadsense.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals

class PortsTest {
    private class FakeMotion(private val samples: List<MotionSample>) : MotionSource {
        var running = false

        override fun start(onSample: (MotionSample) -> Unit) {
            running = true
            samples.forEach(onSample)
        }

        override fun stop() {
            running = false
        }
    }

    private class FakeLocation(private val fix: LocationFix) : LocationSource {
        val modes = mutableListOf<LocationMode>()

        override fun start(mode: LocationMode, onFix: (LocationFix) -> Unit) {
            modes += mode
            onFix(fix)
        }

        override fun stop() = Unit
    }

    @Test
    fun sourcesDeliverTheirReadings() {
        val flat = MotionSample(1_000L, Sensor.GRAVITY, 0.0, 0.0, CoreConvention.STANDARD_GRAVITY)
        val motion = FakeMotion(listOf(flat))
        val got = mutableListOf<MotionSample>()
        motion.start { got += it }
        assertEquals(listOf(flat), got)
        motion.stop()
        assertEquals(false, motion.running)

        // Unknown course is NaN; data classes still compare equal to themselves.
        val fix = LocationFix(2_000L, 1_797_500_000_000L, 34.0611, -118.2875, 13.9, Double.NaN, 4.0)
        val location = FakeLocation(fix)
        val fixes = mutableListOf<LocationFix>()
        location.start(LocationMode.DRIVING) { fixes += it }
        location.start(LocationMode.PAUSED) { fixes += it }
        assertEquals(listOf(LocationMode.DRIVING, LocationMode.PAUSED), location.modes)
        assertEquals(2, fixes.size)
        assertEquals(34.0611, fixes.first().lat, 0.0)
    }
}
