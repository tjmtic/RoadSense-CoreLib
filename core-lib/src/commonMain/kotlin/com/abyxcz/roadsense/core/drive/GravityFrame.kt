package com.abyxcz.roadsense.core.drive

/**
 * Splits the phone's readings along gravity, so the pipeline works in any mounting angle. [grav] is
 * the platform's fused gravity estimate, m/s², which stays put through turns where a plain low-pass
 * would tilt. Matches the Python reference (`turbref/signal.py`).
 */
object GravityFrame {
    /** Vertical acceleration, m/s²: a · ĝ − 9.80665. Zero at rest in any orientation. */
    fun vertical(acc: Vec3, grav: Vec3): Double =
        (acc dot grav.unit) - CoreConvention.STANDARD_GRAVITY

    /**
     * Rotation about a horizontal axis, rad/s: the gyro's part perpendicular to ĝ (tilt, not
     * turning).
     */
    fun horizontalRotation(gyro: Vec3, grav: Vec3): Double {
        val g = grav.unit
        return (gyro - g * (gyro dot g)).norm
    }

    /** Rotation about the vertical, rad/s: turning, with the right-hand sign about ĝ. */
    fun yawRate(gyro: Vec3, grav: Vec3): Double = gyro dot grav.unit
}
