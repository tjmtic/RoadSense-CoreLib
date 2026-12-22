package com.abyxcz.roadsense.core.spot

import com.abyxcz.roadsense.core.drive.Event
import com.abyxcz.roadsense.core.drive.SpikeDetector
import com.abyxcz.roadsense.core.drive.Window
import com.abyxcz.roadsense.core.geo.EastNorth
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.LocalFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Finds the spots in everything stored: groups the events ([SpotClusters]), then counts, for each
 * spot, the trips that hit it and the trips whose usable windows drove past it. Run it again after
 * each trip; spots are derived, never edited. Matches the Python reference's `find_hotspots`
 * (`turbref/hotspots.py`).
 */
object Spots {
    private const val MIN_RADIUS_M = 3.0
    private const val STATUS_PEAK_FRACTION = 0.4
    private const val MIN_TRIPS_SHOWN = 2
    private const val STRONG_SINGLE = 2.0

    private class Pass(val window: Window, val from: EastNorth, val to: EastNorth)

    fun find(events: List<Event>, windows: List<Window>): List<Spot> {
        val first = events.firstOrNull() ?: return emptyList()
        val frame = LocalFrame(LatLon(first.lat, first.lon))
        val usable = windows.filter { it.usable }
        val passes = usable.map { pass(it, frame) }
        val tripStart = usable.groupBy { it.tripId }.mapValues { (_, w) -> w.minOf { it.tStartMs } }
        return SpotClusters.groups(events, frame).map { group ->
            spot(SpotClusters.core(group, frame), frame, passes, tripStart)
        }
    }

    private fun spot(
        core: List<Event>,
        frame: LocalFrame,
        passes: List<Pass>,
        tripStart: Map<String, Long>,
    ): Spot {
        val at = core.map { frame.toEastNorth(LatLon(it.lat, it.lon)) }
        val weights = core.map { 1.0 / max(it.gpsAccuracyM.toDouble(), 1.0).let { a -> a * a } }
        val east = at.indices.sumOf { weights[it] * at[it].east } / weights.sum()
        val north = at.indices.sumOf { weights[it] * at[it].north } / weights.sum()
        val spread =
            sqrt(
                at.sumOf {
                    (it.east - east).let { e -> e * e } + (it.north - north).let { n -> n * n }
                } / at.size
            )
        val bucket = core.groupingBy { it.headingBucket }.eachCount().maxBy { it.value }.key
        val hitTrips = core.map { it.tripId }.toSet()
        val floor = STATUS_PEAK_FRACTION * SpotClusters.median(core.map { it.peakVert.toDouble() })
        val statusHits = core.filter { it.peakVert >= floor }.map { it.tripId }.toSet()
        val centre = EastNorth(east, north)
        val drivenPast =
            passes
                .filter { SpotClusters.bucketDistance(it.window.headingBucket, bucket) <= 1 }
                .filter { distance(centre, it) <= SpotClusters.LINK_M }
                .map { it.window.tripId }
                .toSet() + hitTrips
        val order = drivenPast.sortedBy { tripStart[it] ?: 0L }
        val status = SpotStatus.of(order.map { it in statusHits })
        val strongSingle =
            hitTrips.size == 1 &&
                core.maxOf { it.peakVert } >= STRONG_SINGLE * SpikeDetector.THRESHOLD
        val place = frame.toLatLon(centre)
        return Spot(
            lat = place.lat,
            lon = place.lon,
            radiusM = max(MIN_RADIUS_M, 2.0 * spread),
            headingBucket = bucket,
            hits = hitTrips.size,
            passes = drivenPast.size,
            hitRate = hitTrips.size.toDouble() / drivenPast.size,
            meanPeak = core.sumOf { it.peakVert.toDouble() } / core.size,
            firstSeenMs = core.minOf { it.tMs },
            lastHitMs = core.maxOf { it.tMs },
            status = status,
            shown =
                (hitTrips.size >= MIN_TRIPS_SHOWN || strongSingle) && status != SpotStatus.RETIRED,
            lowConfidence = hitTrips.size < MIN_TRIPS_SHOWN,
            eventCount = core.size,
        )
    }

    /** A window's whole 25 m along its course, not just its middle. */
    private fun pass(w: Window, frame: LocalFrame): Pass {
        val middle = frame.toEastNorth(LatLon(w.lat, w.lon))
        val rad = w.headingDeg * PI / HALF_TURN_DEG
        val half = w.distanceM / 2.0
        val dx = sin(rad) * half
        val dy = cos(rad) * half
        return Pass(
            w,
            EastNorth(middle.east - dx, middle.north - dy),
            EastNorth(middle.east + dx, middle.north + dy),
        )
    }

    private fun distance(p: EastNorth, pass: Pass): Double {
        val dx = pass.to.east - pass.from.east
        val dy = pass.to.north - pass.from.north
        val length2 = dx * dx + dy * dy
        val t =
            if (length2 == 0.0) 0.0
            else
                (((p.east - pass.from.east) * dx + (p.north - pass.from.north) * dy) / length2)
                    .coerceIn(0.0, 1.0)
        return hypot(p.east - (pass.from.east + t * dx), p.north - (pass.from.north + t * dy))
    }

    private const val HALF_TURN_DEG = 180.0
}
