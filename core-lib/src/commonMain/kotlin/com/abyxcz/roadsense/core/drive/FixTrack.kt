package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Where the car was at one moment, between two fixes. Degrees, metres per second and metres. */
data class TrackPoint(
    val lat: Double,
    val lon: Double,
    val speedMps: Double,
    val courseDeg: Double,
    val accuracyM: Double,
)

/**
 * Turns one location fix a second into a place, speed and course for any moment between fixes, by
 * linear interpolation. Times are nanoseconds on the motion clock. Matches how the Python reference
 * reads fixes (`turbref/drive_io.py`) and puts them on the motion grid (`turbref/signal.py`):
 * - a fix without a speed is dropped, and one no later than the fix before it
 * - an unknown course keeps the last known one; phones report none while standing still
 * - an unknown accuracy, and everything across a gap of more than 5 s, reads as 999 m, so the
 *   windows there are marked [Quality.POOR_GPS]
 */
class FixTrack {
    private class Knot(val timeNs: Long, val point: TrackPoint)

    private val knots = ArrayDeque<Knot>()
    private var courseDeg = 0.0

    /** Time of the newest fix: [at] can answer up to here. Null before the first. */
    val lastNs: Long?
        get() = knots.lastOrNull()?.timeNs

    fun add(fix: LocationFix) {
        val before = knots.lastOrNull()
        if (fix.speedMps.isNaN() || (before != null && fix.timeNs <= before.timeNs)) return
        if (!fix.courseDeg.isNaN()) courseDeg = fix.courseDeg
        val accuracy = if (fix.accuracyM.isNaN()) UNUSABLE_ACCURACY_M else fix.accuracyM
        val point = TrackPoint(fix.lat, fix.lon, fix.speedMps, courseDeg, accuracy)
        if (before != null && fix.timeNs - before.timeNs > MAX_GAP_NS) {
            // Two stand-ins just inside the gap make everything between them read as poor GPS.
            val gone = before.point.copy(accuracyM = UNUSABLE_ACCURACY_M)
            knots.addLast(Knot(before.timeNs + GAP_EDGE_NS, gone))
            val back = point.copy(accuracyM = UNUSABLE_ACCURACY_M)
            knots.addLast(Knot(fix.timeNs - GAP_EDGE_NS, back))
        }
        knots.addLast(Knot(fix.timeNs, point))
    }

    /**
     * The point at [timeNs], or null outside the fixes so far. Ask in order of time: fixes that are
     * behind are let go.
     */
    fun at(timeNs: Long): TrackPoint? {
        while (knots.size > 1 && knots[1].timeNs <= timeNs) knots.removeFirst()
        val from = knots.firstOrNull()
        val to = knots.getOrNull(1)
        return when {
            from == null || timeNs < from.timeNs -> null
            timeNs == from.timeNs -> from.point
            to == null -> null
            else -> between(from, to, timeNs)
        }
    }

    private fun between(from: Knot, to: Knot, timeNs: Long): TrackPoint {
        val f = (timeNs - from.timeNs).toDouble() / (to.timeNs - from.timeNs)
        fun mix(a: Double, b: Double) = a + (b - a) * f
        val a = from.point
        val b = to.point
        val fromRad = a.courseDeg * PI / HALF_TURN_DEG
        val toRad = b.courseDeg * PI / HALF_TURN_DEG
        // Through sine and cosine, so 350° to 10° passes north and not south.
        val courseRad = atan2(mix(sin(fromRad), sin(toRad)), mix(cos(fromRad), cos(toRad)))
        return TrackPoint(
            lat = mix(a.lat, b.lat),
            lon = mix(a.lon, b.lon),
            speedMps = mix(a.speedMps, b.speedMps),
            courseDeg = (courseRad * HALF_TURN_DEG / PI).mod(2 * HALF_TURN_DEG),
            accuracyM = mix(a.accuracyM, b.accuracyM),
        )
    }

    companion object {
        /** Reads as no usable position at all. */
        const val UNUSABLE_ACCURACY_M = 999.0

        private const val MAX_GAP_NS = 5_000_000_000L
        private const val GAP_EDGE_NS = 100_000_000L
        private const val HALF_TURN_DEG = 180.0
    }
}
