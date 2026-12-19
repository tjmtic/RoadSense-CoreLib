package com.abyxcz.roadsense.core.drive

import kotlinx.serialization.Serializable

/**
 * One window: the measurements of 25 m of travel (about 1.8 s at 50 km/h). The phone stores
 * measurements, not scores, so every map can be recomputed from windows when the model improves.
 * Times are epoch milliseconds; positions are WGS84 degrees at the window's midpoint.
 */
@Serializable
data class Window(
    val id: String,
    val sessionId: String,
    /** A run of driving between pauses. */
    val tripId: String,
    val tStartMs: Long,
    val durationMs: Int,
    val lat: Double,
    val lon: Double,
    /** GPS course over the window, degrees clockwise from north. */
    val headingDeg: Float,
    /** Geohash-8 of the midpoint. */
    val cell: String,
    /** 45° sectors, 0 = north. */
    val headingBucket: Int,
    val speedMps: Float,
    val gpsAccuracyM: Float,
    val distanceM: Float,
    /** RMS of the high-passed vertical acceleration, m/s². */
    val rmsVert: Float,
    /** Largest absolute high-passed vertical acceleration, m/s². */
    val peakVert: Float,
    /** [peakVert] ÷ [rmsVert]. */
    val crestFactor: Float,
    /** Mean square of vertical acceleration in 1–4 Hz, (m/s²)². */
    val band1: Float,
    /** Mean square in 4–12 Hz, (m/s²)². */
    val band2: Float,
    /** Mean square in 12–25 Hz, (m/s²)². */
    val band3: Float,
    /** Mean square in 25–45 Hz, (m/s²)². */
    val band4: Float,
    /** RMS rotation about the travel axis, degrees per second. */
    val rollRms: Float,
    /** Largest rotation about the travel axis, degrees per second. */
    val rollPeak: Float,
    /** [Quality] bits; 0 = usable. */
    val quality: Int,
    val vehicleType: VehicleType,
    val pipelineVersion: Int,
) {
    val usable: Boolean
        get() = quality == 0
}
