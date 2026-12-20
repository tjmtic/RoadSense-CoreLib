package com.abyxcz.roadsense.core.drive

import com.abyxcz.roadsense.core.geo.Geohash
import com.abyxcz.roadsense.core.geo.Heading
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** What a window is called and when it was, before it is measured. Times are epoch milliseconds. */
data class WindowLabel(
    val id: String,
    val sessionId: String,
    val tripId: String,
    val tStartMs: Long,
    val durationMs: Int,
    val vehicleType: VehicleType,
)

/**
 * Measures a stretch of road from its samples. Matches the Python reference (`extract` in
 * `turbref/signal.py`): the place is the middle sample's, the rest are means over the stretch, and
 * any handled or loose sample marks the whole window.
 */
object WindowMath {
    /** Goes up whenever the measurements change, so stored windows say how they were made. */
    const val PIPELINE_VERSION = 1

    private const val MAX_ACCURACY_M = 15.0
    private const val DEG_PER_RAD = 180.0 / PI

    fun measure(label: WindowLabel, samples: List<DriveSample>, distanceM: Double): Window {
        require(samples.isNotEmpty()) { "window ${label.id} has no samples" }
        val middle = samples[samples.size / 2].point
        val heading = meanCourseDeg(samples)
        val speed = samples.meanOf { it.point.speedMps }
        val accuracy = samples.meanOf { it.point.accuracyM }
        val rms = sqrt(samples.meanOf { it.vertical * it.vertical })
        val peak = samples.maxOf { abs(it.vertical) }
        // Mean squares, in the bands' order.
        val bands =
            DriveFilters.BANDS_HZ.indices
                .map { b -> samples.meanOf { it.bands[b] * it.bands[b] } }
                .iterator()
        return Window(
            id = label.id,
            sessionId = label.sessionId,
            tripId = label.tripId,
            tStartMs = label.tStartMs,
            durationMs = label.durationMs,
            lat = middle.lat,
            lon = middle.lon,
            headingDeg = heading.toFloat(),
            cell = Geohash.encode(middle.lat, middle.lon),
            headingBucket = Heading.bucket(heading),
            speedMps = speed.toFloat(),
            gpsAccuracyM = accuracy.toFloat(),
            distanceM = distanceM.toFloat(),
            rmsVert = rms.toFloat(),
            peakVert = peak.toFloat(),
            crestFactor = (if (rms > 0.0) peak / rms else 0.0).toFloat(),
            band1 = bands.next().toFloat(),
            band2 = bands.next().toFloat(),
            band3 = bands.next().toFloat(),
            band4 = bands.next().toFloat(),
            rollRms =
                (sqrt(samples.meanOf { it.tiltRadPerS * it.tiltRadPerS }) * DEG_PER_RAD).toFloat(),
            rollPeak = (samples.maxOf { it.tiltRadPerS } * DEG_PER_RAD).toFloat(),
            quality = samples.fold(gpsBits(speed, accuracy)) { bits, s -> bits or s.quality },
            vehicleType = label.vehicleType,
            pipelineVersion = PIPELINE_VERSION,
        )
    }

    private fun gpsBits(speedMps: Double, accuracyM: Double): Int {
        val slow = if (speedMps < DaySession.DRIVING_MPS) Quality.LOW_SPEED else 0
        val poor = if (accuracyM > MAX_ACCURACY_M) Quality.POOR_GPS else 0
        return slow or poor
    }

    /** Through sine and cosine, so 350° and 10° average to north. */
    private fun meanCourseDeg(samples: List<DriveSample>): Double {
        val east = samples.meanOf { sin(it.point.courseDeg / DEG_PER_RAD) }
        val north = samples.meanOf { cos(it.point.courseDeg / DEG_PER_RAD) }
        return (atan2(east, north) * DEG_PER_RAD).mod(2 * PI * DEG_PER_RAD)
    }

    private inline fun List<DriveSample>.meanOf(value: (DriveSample) -> Double): Double =
        sumOf(value) / size
}
