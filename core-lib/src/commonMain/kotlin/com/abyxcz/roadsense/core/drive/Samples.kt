package com.abyxcz.roadsense.core.drive

/** Which motion stream a sample came from. All three follow [CoreConvention]. */
enum class Sensor {
    /** Specific force, m/s²: a phone flat and face up at rest reads (0, 0, +9.81). */
    ACCELERATION,

    /** Rotation rate, rad/s, right-handed, device axes. */
    ROTATION,

    /** The platform's fused gravity estimate, m/s², with the same sign as [ACCELERATION]. */
    GRAVITY,
}

/** One motion reading: monotonic nanoseconds, and x, y, z in the device frame. */
data class MotionSample(
    val timeNs: Long,
    val sensor: Sensor,
    val x: Double,
    val y: Double,
    val z: Double,
)

/**
 * One GPS fix. [timeNs] is on the motion clock, so fixes and motion line up; [epochMs] is wall
 * time. Latitude and longitude are WGS84 degrees. Unknown speed, course or accuracy is NaN.
 */
data class LocationFix(
    val timeNs: Long,
    val epochMs: Long,
    val lat: Double,
    val lon: Double,
    val speedMps: Double,
    val courseDeg: Double,
    val accuracyM: Double,
)
