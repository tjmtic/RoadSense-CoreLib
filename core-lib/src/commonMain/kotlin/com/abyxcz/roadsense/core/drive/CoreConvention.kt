package com.abyxcz.roadsense.core.drive

import kotlin.math.roundToLong

/**
 * The one convention every platform adapter converts to, so the pipeline runs the same code on both
 * platforms:
 * - acceleration and gravity: specific force in m/s², Android's sign; flat face up reads +9.81 z
 * - rotation: rad/s, right-handed, device axes x right, y up the screen, z out of the screen
 * - time: monotonic nanoseconds
 */
object CoreConvention {
    /** Standard gravity, m/s². */
    const val STANDARD_GRAVITY = 9.80665

    private const val NANOS_PER_SECOND = 1_000_000_000.0
    private const val NANOS_PER_MILLI = 1_000_000L

    /**
     * CoreMotion reports acceleration and gravity in g with the opposite sign: flat face up, iOS
     * reads (0, 0, -1). Multiplying by -9.80665 gives the core convention.
     */
    fun iosGToCore(valueG: Double): Double = -STANDARD_GRAVITY * valueG

    /** CoreMotion and ProcessInfo timestamps are seconds since boot. */
    fun secondsToNanos(seconds: Double): Long = (seconds * NANOS_PER_SECOND).roundToLong()

    /**
     * iOS location fixes carry wall time only. Maps one onto the motion clock from a pair of
     * readings taken together at session start: (uptime ns, wall ms).
     */
    fun wallToMotionNanos(wallMs: Long, anchorWallMs: Long, anchorUptimeNs: Long): Long =
        anchorUptimeNs + (wallMs - anchorWallMs) * NANOS_PER_MILLI
}
