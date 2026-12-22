package com.abyxcz.roadsense.core.drive

import kotlinx.serialization.Serializable

/**
 * One spike: a pothole, joint, rail crossing or bump. Its place is interpolated between GPS fixes
 * to the time of the peak. The 2 s of raw motion around the peak is stored beside it by the store,
 * not here, so events stay small and comparable.
 */
@Serializable
data class Event(
    val id: String,
    val sessionId: String,
    val tripId: String,
    /** The window the peak fell in. */
    val windowId: String,
    /** Time of the peak, epoch milliseconds. */
    val tMs: Long,
    val lat: Double,
    val lon: Double,
    val headingDeg: Float,
    /** Geohash-8 of the peak's place. */
    val cell: String,
    /** 45° sectors, 0 = north. */
    val headingBucket: Int,
    val speedMps: Float,
    val gpsAccuracyM: Float,
    /** Absolute high-passed vertical acceleration at the peak, m/s². */
    val peakVert: Float,
    /** Time spent above half the peak, milliseconds. */
    val durationMs: Int,
    /** Largest rotation about the travel axis near the peak, degrees per second. */
    val rollPeak: Float,
    val side: Side,
    val pipelineVersion: Int,
)
