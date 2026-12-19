package com.abyxcz.roadsense.core.drive

import kotlin.math.sqrt

/** A vector in the phone's frame: m/s² for acceleration and gravity, rad/s for rotation. */
data class Vec3(val x: Double, val y: Double, val z: Double) {
    infix fun dot(other: Vec3): Double = x * other.x + y * other.y + z * other.z

    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)

    operator fun times(scale: Double): Vec3 = Vec3(x * scale, y * scale, z * scale)

    val norm: Double
        get() = sqrt(this dot this)

    /** This vector scaled to length 1. */
    val unit: Vec3
        get() = this * (1.0 / norm)
}

/** The vector of a motion sample. */
val MotionSample.vector: Vec3
    get() = Vec3(x, y, z)
