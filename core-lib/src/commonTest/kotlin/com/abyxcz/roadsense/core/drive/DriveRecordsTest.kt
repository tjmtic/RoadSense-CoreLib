package com.abyxcz.roadsense.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class DriveRecordsTest {
    // A window on Wilshire Blvd at 50 km/h (13.9 m/s), 25 m long, with a pothole in it.
    private val window =
        Window(
            id = "w-1",
            sessionId = "s-2026-12-17",
            tripId = "t-1",
            tStartMs = 1_797_500_000_000L,
            durationMs = 1_800,
            lat = 34.0611,
            lon = -118.2875,
            headingDeg = 268.5f,
            cell = "9q5ctr1b",
            headingBucket = 6,
            speedMps = 13.9f,
            gpsAccuracyM = 4.0f,
            distanceM = 25.0f,
            rmsVert = 0.42f,
            peakVert = 3.6f,
            crestFactor = 8.57f,
            band1 = 0.05f,
            band2 = 0.09f,
            band3 = 0.03f,
            band4 = 0.01f,
            rollRms = 1.2f,
            rollPeak = 6.5f,
            quality = 0,
            vehicleType = VehicleType.CAR,
            pipelineVersion = 1,
        )

    private val event =
        Event(
            id = "e-1",
            sessionId = "s-2026-12-17",
            tripId = "t-1",
            windowId = "w-1",
            tMs = 1_797_500_000_900L,
            lat = 34.0611,
            lon = -118.2876,
            headingDeg = 268.5f,
            cell = "9q5ctr1b",
            headingBucket = 6,
            speedMps = 13.9f,
            gpsAccuracyM = 4.0f,
            peakVert = 3.6f,
            durationMs = 40,
            rollPeak = 6.5f,
            side = Side.UNKNOWN,
            pipelineVersion = 1,
        )

    @Test
    fun recordsSurviveJson() {
        assertEquals(window, Json.decodeFromString<Window>(Json.encodeToString(window)))
        assertEquals(event, Json.decodeFromString<Event>(Json.encodeToString(event)))
    }

    @Test
    fun qualityBitsMatchTheReference() {
        // turbref/records.py: LOW_SPEED 1, POOR_GPS 2, HANDLED 4, LOOSE 8, UNMOUNTED 16.
        assertEquals(
            listOf(1, 2, 4, 8, 16),
            listOf(
                Quality.LOW_SPEED,
                Quality.POOR_GPS,
                Quality.HANDLED,
                Quality.LOOSE,
                Quality.UNMOUNTED,
            ),
        )
        val handledAndLoose = Quality.HANDLED or Quality.LOOSE
        assertTrue(Quality.has(handledAndLoose, Quality.LOOSE))
        assertFalse(Quality.has(handledAndLoose, Quality.POOR_GPS))
    }

    @Test
    fun onlyAWindowWithNoBitsIsUsable() {
        assertTrue(window.usable)
        assertFalse(window.copy(quality = Quality.LOW_SPEED).usable)
    }
}
