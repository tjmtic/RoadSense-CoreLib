package com.abyxcz.roadsense.core.drive

import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WindowMathTest {
    private val label = WindowLabel("t1-w0", "s1", "t1", 1_797_699_600_000L, 1_990, VehicleType.CAR)

    private fun sample(i: Int) =
        DriveSample(
            point =
                TrackPoint(
                    lat = 34.05 + i * 1e-6,
                    lon = -118.25 - i * 1e-6,
                    speedMps = 12.6,
                    courseDeg = (355 + i * 0.1) % 360.0,
                    accuracyM = 10 + i * 0.06,
                ),
            vertical = 3 * sin(i / 7.0),
            bands = List(4) { k -> sin(i / (k + 2.0)) * (k + 1) / 4 },
            tiltRadPerS = 0.02 * (1 + sin(i / 9.0)),
            quality = if (i in 50 until 60) Quality.HANDLED else 0,
        )

    @Test
    fun matchesTheReference() {
        // turbref/signal.py extract: the first window, 199 samples, of the same signal.
        val w = WindowMath.measure(label, List(199, ::sample), 25.074)
        assertEquals(34.050099, w.lat, 1e-9)
        assertEquals(-118.250099, w.lon, 1e-9)
        assertEquals("9q5ctnsu", w.cell)
        assertEquals(4.9f, w.headingDeg, 1e-4f)
        assertEquals(0, w.headingBucket)
        assertEquals(12.6f, w.speedMps, 1e-5f)
        assertEquals(15.94f, w.gpsAccuracyM, 1e-5f)
        assertEquals(25.074f, w.distanceM, 1e-5f)
        assertEquals(2.1155615964f, w.rmsVert, 1e-5f)
        assertEquals(2.9999994004f, w.peakVert, 1e-5f)
        assertEquals(1.4180628942f, w.crestFactor, 1e-5f)
        assertEquals(0.0312611885f, w.band1, 1e-6f)
        assertEquals(0.1243241525f, w.band2, 1e-6f)
        assertEquals(0.2832805050f, w.band3, 1e-6f)
        assertEquals(0.5035366780f, w.band4, 1e-6f)
        assertEquals(1.4843737194f, w.rollRms, 1e-5f)
        assertEquals(2.2916980958f, w.rollPeak, 1e-5f)
        assertEquals(Quality.POOR_GPS or Quality.HANDLED, w.quality)
        assertEquals(label.tStartMs, w.tStartMs)
    }

    @Test
    fun aSlowStillWindowIsMarkedAndDoesNotDivideByZero() {
        val still =
            DriveSample(TrackPoint(34.05, -118.25, 4.0, 90.0, 5.0), 0.0, List(4) { 0.0 }, 0.0, 0)
        val w = WindowMath.measure(label, List(625) { still }, 25.0)
        assertEquals(Quality.LOW_SPEED, w.quality)
        assertEquals(0f, w.crestFactor)
        assertFailsWith<IllegalArgumentException> { WindowMath.measure(label, emptyList(), 0.0) }
    }
}
