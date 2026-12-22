package com.abyxcz.roadsense.core.spot

import com.abyxcz.roadsense.core.drive.Event
import com.abyxcz.roadsense.core.drive.Side
import com.abyxcz.roadsense.core.geo.EastNorth
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.LocalFrame
import kotlin.test.Test
import kotlin.test.assertEquals

class SpotClustersTest {
    private val frame = LocalFrame(LatLon(34.05, -118.25))
    private var n = 0

    private fun ev(lat: Double, lon: Double, bucket: Int) =
        Event(
            id = "e${n++}",
            sessionId = "s",
            tripId = "t$n",
            windowId = "w",
            tMs = 0L,
            lat = lat,
            lon = lon,
            headingDeg = bucket * 45f,
            cell = "",
            headingBucket = bucket,
            speedMps = 12f,
            gpsAccuracyM = 4f,
            peakVert = 5f,
            durationMs = 40,
            rollPeak = 0f,
            side = Side.UNKNOWN,
            pipelineVersion = 1,
        )

    // A pothole hit five times, three spikes chained off it east, the other direction of the same
    // street, a turn across two buckets, and one far away. From metres in the reference's frame.
    private val events =
        listOf(
            ev(34.05, -118.25, 2),
            ev(34.05000719456291, -118.24998371876488, 2),
            ev(34.05000359728145, -118.25001302498809, 2),
            ev(34.049990107476, -118.24999348750595, 3),
            ev(34.05000179864072, -118.24985346888394, 2),
            ev(34.05000269796109, -118.24997720627084, 2),
            ev(34.05, -118.24973950023812, 2),
            ev(34.05, -118.24961467743556, 2),
            ev(34.050004496601815, -118.24999457292162, 6),
            ev(34.05000179864072, -118.2499956583373, 6),
            ev(34.05044966018186, -118.24782916865107, 0),
            ev(34.050467646589134, -118.24779660618083, 7),
            ev(34.05, -118.24457292162766, 4),
            ev(34.05000899320363, -118.24972864608138, 1),
        )

    private fun ids(list: List<Event>) = list.map { it.id.drop(1).toInt() }

    @Test
    fun groupsAndCoresMatchTheReference() {
        // turbref/hotspots.py _clusters and _core over the same events.
        val groups = SpotClusters.groups(events, frame)
        assertEquals(
            listOf(listOf(0, 1, 2, 3, 4, 5, 6, 7, 13), listOf(8, 9), listOf(10, 11), listOf(12)),
            groups.map(::ids),
        )
        assertEquals(
            listOf(listOf(0, 1, 2, 3, 5), listOf(8, 9), listOf(10, 11), listOf(12)),
            groups.map { ids(SpotClusters.core(it, frame)) },
        )
    }

    @Test
    fun bucketsWrapAround() {
        assertEquals(1, SpotClusters.bucketDistance(0, 7))
        assertEquals(4, SpotClusters.bucketDistance(2, 6))
        assertEquals(0, SpotClusters.bucketDistance(5, 5))
        assertEquals(emptyList(), SpotClusters.groups(emptyList(), frame))
    }

    @Test
    fun theFrameRoundTrips() {
        val p = frame.toLatLon(EastNorth(1.5, 0.8))
        assertEquals(34.05000719456291, p.lat, 1e-12)
        assertEquals(-118.24998371876488, p.lon, 1e-12)
        val back = frame.toEastNorth(p)
        assertEquals(1.5, back.east, 1e-9)
        assertEquals(0.8, back.north, 1e-9)
    }
}
