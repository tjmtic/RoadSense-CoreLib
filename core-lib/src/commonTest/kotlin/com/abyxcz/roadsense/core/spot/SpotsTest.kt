package com.abyxcz.roadsense.core.spot

import com.abyxcz.roadsense.core.drive.Event
import com.abyxcz.roadsense.core.drive.Side
import com.abyxcz.roadsense.core.drive.VehicleType
import com.abyxcz.roadsense.core.drive.Window
import com.abyxcz.roadsense.core.geo.EastNorth
import com.abyxcz.roadsense.core.geo.Heading
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.LocalFrame
import kotlin.test.Test
import kotlin.test.assertEquals

class SpotsTest {
    private val frame = LocalFrame(LatLon(34.05, -118.25))
    private val day = 86_400_000L
    private val t0 = 1_797_000_000_000L

    private fun time(trip: Int, east: Double) = t0 + trip * day + ((east + 100) * 80).toLong()

    private fun window(trip: Int, east: Double, usable: Boolean): Window {
        val at = frame.toLatLon(EastNorth(east, 0.0))
        return Window(
            id = "t$trip-$east",
            sessionId = "s",
            tripId = "t$trip",
            tStartMs = time(trip, east),
            durationMs = 2000,
            lat = at.lat,
            lon = at.lon,
            headingDeg = 90f,
            cell = "",
            headingBucket = Heading.bucket(90.0),
            speedMps = 12.5f,
            gpsAccuracyM = 4f,
            distanceM = 25f,
            rmsVert = 0.3f,
            peakVert = 1f,
            crestFactor = 3f,
            band1 = 0f,
            band2 = 0f,
            band3 = 0f,
            band4 = 0f,
            rollRms = 0f,
            rollPeak = 0f,
            quality = if (usable) 0 else 4,
            vehicleType = VehicleType.CAR,
            pipelineVersion = 1,
        )
    }

    private fun event(
        trip: Int,
        place: EastNorth,
        peak: Double,
        accuracyM: Double = 4.0,
        bucket: Int = 2,
    ): Event {
        val at = frame.toLatLon(place)
        return Event(
            id = "e",
            sessionId = "s",
            tripId = "t$trip",
            windowId = "w",
            tMs = time(trip, place.east),
            lat = at.lat,
            lon = at.lon,
            headingDeg = 0f,
            cell = "",
            headingBucket = bucket,
            speedMps = 12.5f,
            gpsAccuracyM = accuracyM.toFloat(),
            peakVert = peak.toFloat(),
            durationMs = 40,
            rollPeak = 0f,
            side = Side.UNKNOWN,
            pipelineVersion = 1,
        )
    }

    // Ten trips east along one street, a window every 25 m from -100 to 100 m. Trip 7's windows by
    // the pothole are unusable. The pothole is hit on trips 0-4, the last of them weakly; then
    // missed. A strong single hit, a weak one, and the pothole from the other direction.
    private val windows =
        (0 until 10).flatMap { k ->
            (-100 until 100 step 25).map { x ->
                val east = x + 12.5
                window(k, east, usable = !(k == 7 && east > -20 && east < 20))
            }
        }

    private val events =
        listOf(
            event(0, EastNorth(0.5, 0.2), 6.0, 4.0),
            event(1, EastNorth(-1.0, 0.8), 7.0, 3.0),
            event(2, EastNorth(1.2, -0.5), 8.0, 6.0),
            event(3, EastNorth(-0.3, -0.9), 6.5, 4.0),
            event(4, EastNorth(0.8, 0.4), 2.0, 5.0),
            event(2, EastNorth(60.0, 3.0), 7.5),
            event(3, EastNorth(-60.0, 0.0), 4.0),
            event(8, EastNorth(0.3, 0.1), 5.5, bucket = 6),
            event(9, EastNorth(-0.4, 0.3), 5.0, bucket = 6),
        )

    @Test
    fun matchesTheReference() {
        // turbref/hotspots.py find_hotspots over the same trips.
        val spots = Spots.find(events, windows)
        assertEquals(
            listOf(
                listOf(2, 5, 9, SpotStatus.MAYBE_FIXED, true, false, 5),
                listOf(2, 1, 10, SpotStatus.ACTIVE, true, true, 1),
                listOf(2, 1, 10, SpotStatus.ACTIVE, false, true, 1),
                listOf(6, 2, 2, SpotStatus.ACTIVE, true, false, 2),
            ),
            spots.map {
                listOf(
                    it.headingBucket,
                    it.hits,
                    it.passes,
                    it.status,
                    it.shown,
                    it.lowConfidence,
                    it.eventCount,
                )
            },
        )
        val pothole = spots.first()
        assertEquals(34.050001398303415, pothole.lat, 1e-12)
        assertEquals(-118.25000118859961, pothole.lon, 1e-12)
        assertEquals(3.0, pothole.radiusM, 1e-12)
        assertEquals(5.0 / 9.0, pothole.hitRate, 1e-12)
        assertEquals(5.9, pothole.meanPeak, 1e-6)
        assertEquals(1_797_000_008_040L, pothole.firstSeenMs)
        assertEquals(1_797_345_608_064L, pothole.lastHitMs)
        assertEquals(34.05002697961091, spots[1].lat, 1e-12)
        assertEquals(-118.24934875059532, spots[1].lon, 1e-12)
        assertEquals(5.25, spots[3].meanPeak, 1e-6)
    }

    @Test
    fun noEventsNoSpots() {
        assertEquals(emptyList(), Spots.find(emptyList(), windows))
    }
}
