package com.abyxcz.roadsense.core.spot

/**
 * A pothole or bump the driver's trips keep hitting, at WGS84 [lat], [lon] within [radiusM] metres.
 * [hits] and [passes] count distinct trips; times are epoch milliseconds. A spot hit on one trip
 * only is [lowConfidence]; [shown] says whether the map draws it.
 */
data class Spot(
    val lat: Double,
    val lon: Double,
    val radiusM: Double,
    val headingBucket: Int,
    val hits: Int,
    val passes: Int,
    val hitRate: Double,
    val meanPeak: Double,
    val firstSeenMs: Long,
    val lastHitMs: Long,
    val status: SpotStatus,
    val shown: Boolean,
    val lowConfidence: Boolean,
    val eventCount: Int,
)
