package com.abyxcz.roadsense.core.drive

/**
 * Everything the pipeline knows about one 100 Hz moment of a trip. [vertical] is high-passed, m/s²;
 * [bands] is that split by [DriveFilters.bands]; [tiltRadPerS] is the rotation about a horizontal
 * axis; [quality] holds the bits from [MotionGates].
 */
data class DriveSample(
    val point: TrackPoint,
    val vertical: Double,
    val bands: List<Double>,
    val tiltRadPerS: Double,
    val quality: Int,
)
