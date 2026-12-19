package com.abyxcz.roadsense.core.drive

import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FixTrackTest {
    private fun fix(
        second: Long,
        at: LatLon,
        speedMps: Double,
        course: Double,
        accuracyM: Double,
    ) =
        LocationFix(
            timeNs = second * 1_000_000_000L,
            epochMs = second * 1_000L,
            lat = at.lat,
            lon = at.lon,
            speedMps = speedMps,
            courseDeg = course,
            accuracyM = accuracyM,
        )

    private fun track(vararg fixes: LocationFix) = FixTrack().apply { fixes.forEach(::add) }

    private fun assertPoint(want: TrackPoint, got: TrackPoint?) {
        assertNotNull(got)
        assertEquals(want.lat, got.lat, 1e-9)
        assertEquals(want.lon, got.lon, 1e-9)
        assertEquals(want.speedMps, got.speedMps, 1e-9)
        assertEquals(want.accuracyM, got.accuracyM, 1e-9)
        // 0° and 360° are the same course.
        val turn = abs(want.courseDeg - got.courseDeg).mod(360.0)
        assertEquals(0.0, minOf(turn, 360.0 - turn), 1e-9)
    }

    @Test
    fun matchesTheReference() {
        // turbref: drive_io._gps then numpy interp, as signal.prepare_trip does. The third fix has
        // no course or accuracy, and 12 s pass without one before the fourth.
        val track =
            track(
                fix(0, LatLon(34.0500, -118.2500), 10.0, 350.0, 4.0),
                fix(1, LatLon(34.0501, -118.2500), 12.0, 10.0, 5.0),
                fix(2, LatLon(34.0502, -118.2501), 11.0, Double.NaN, Double.NaN),
                fix(14, LatLon(34.0512, -118.2510), 9.0, 90.0, 6.0),
                fix(15, LatLon(34.0512, -118.2511), 8.0, 100.0, 6.0),
            )
        val want =
            listOf(
                0L to TrackPoint(34.05, -118.25, 10.0, 350.0, 4.0),
                250_000_000L to TrackPoint(34.050025, -118.25, 10.5, 354.9616312267025, 4.25),
                500_000_000L to TrackPoint(34.05005, -118.25, 11.0, 0.0, 4.5),
                1_500_000_000L to TrackPoint(34.05015, -118.25005, 11.5, 10.0, 502.0),
                2_000_000_000L to TrackPoint(34.0502, -118.2501, 11.0, 10.0, 999.0),
                2_050_000_000L to TrackPoint(34.0502, -118.2501, 11.0, 10.0, 999.0),
                8_000_000_000L to TrackPoint(34.0507, -118.25055, 10.0, 50.0, 999.0),
                13_950_000_000L to TrackPoint(34.0512, -118.251, 9.0, 90.0, 502.5),
                14_500_000_000L to TrackPoint(34.0512, -118.25105, 8.5, 95.0, 6.0),
                15_000_000_000L to TrackPoint(34.0512, -118.2511, 8.0, 100.0, 6.0),
            )
        want.forEach { (timeNs, point) -> assertPoint(point, track.at(timeNs)) }
    }

    @Test
    fun knowsNothingOutsideItsFixes() {
        val track = track(fix(1, LatLon(34.05, -118.25), 10.0, 90.0, 4.0))
        assertNull(FixTrack().lastNs)
        assertNull(FixTrack().at(0L))
        assertEquals(1_000_000_000L, track.lastNs)
        assertNull(track.at(999_999_999L))
        assertNull(track.at(1_000_000_001L))
        assertEquals(10.0, track.at(1_000_000_000L)?.speedMps)
    }

    @Test
    fun dropsFixesWithoutASpeedAndLateOnes() {
        val track =
            track(
                fix(0, LatLon(34.05, -118.25), 10.0, 90.0, 4.0),
                fix(1, LatLon(35.0, -119.0), Double.NaN, 90.0, 4.0),
                fix(0, LatLon(35.0, -119.0), 99.0, 90.0, 4.0),
                fix(2, LatLon(34.05, -118.25), 20.0, 90.0, 4.0),
            )
        assertPoint(TrackPoint(34.05, -118.25, 15.0, 90.0, 4.0), track.at(1_000_000_000L))
    }
}
