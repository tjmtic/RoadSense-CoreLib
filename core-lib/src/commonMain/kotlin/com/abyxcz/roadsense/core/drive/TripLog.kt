package com.abyxcz.roadsense.core.drive

import com.abyxcz.roadsense.core.geo.Geohash
import com.abyxcz.roadsense.core.geo.Heading
import kotlin.math.PI

/** Which trip is being recorded, and in what. */
data class TripLabel(val sessionId: String, val tripId: String, val vehicleType: VehicleType)

/** All three motion readings at one 100 Hz moment, in the phone's frame ([CoreConvention]). */
data class Moment(val timeNs: Long, val acc: Vec3, val gyro: Vec3, val grav: Vec3)

/** Where and when a spike peaked, and the largest tilt rate in the half second from there. */
data class Peak(val timeNs: Long, val point: TrackPoint, val tiltRadPerS: Double)

/**
 * Names a trip's windows and events and writes them to the store. [epochOffsetMs] turns the motion
 * clock's milliseconds into epoch milliseconds.
 */
class TripLog(
    private val label: TripLabel,
    private val store: DriveStore,
    private val epochOffsetMs: Long,
) {
    private var windows = 0
    private var events = 0

    private val windowId: String
        get() = "${label.tripId}-w$windows"

    fun window(samples: List<DriveSample>, startNs: Long, distanceM: Double) {
        val name =
            WindowLabel(
                id = windowId,
                sessionId = label.sessionId,
                tripId = label.tripId,
                tStartMs = epochMs(startNs),
                durationMs = (samples.size * Resampler.STEP_NS / NS_PER_MS).toInt(),
                vehicleType = label.vehicleType,
            )
        store.saveWindow(WindowMath.measure(name, samples, distanceM))
        windows++
    }

    /** [around] is the raw motion within a second of the peak. */
    fun event(spike: Spike, peak: Peak, around: List<Moment>) {
        val at = peak.point
        val event =
            Event(
                id = "${label.tripId}-e$events",
                sessionId = label.sessionId,
                tripId = label.tripId,
                windowId = windowId,
                tMs = epochMs(peak.timeNs),
                lat = at.lat,
                lon = at.lon,
                headingDeg = at.courseDeg.toFloat(),
                cell = Geohash.encode(at.lat, at.lon),
                headingBucket = Heading.bucket(at.courseDeg),
                speedMps = at.speedMps.toFloat(),
                gpsAccuracyM = at.accuracyM.toFloat(),
                peakVert = spike.peak.toFloat(),
                durationMs = spike.durationMs,
                rollPeak = (peak.tiltRadPerS * HALF_TURN_DEG / PI).toFloat(),
                side = Side.UNKNOWN,
                pipelineVersion = WindowMath.PIPELINE_VERSION,
            )
        store.saveEvent(event, Snippet.encode(around))
        events++
    }

    private fun epochMs(timeNs: Long): Long = timeNs / NS_PER_MS + epochOffsetMs

    private companion object {
        const val NS_PER_MS = 1_000_000L
        const val HALF_TURN_DEG = 180.0
    }
}
