package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos

/**
 * Says, for every 100 Hz sample of a trip, whether the phone was still fixed to the car, as
 * [Quality] bits:
 * - [Quality.HANDLED]: it turned more than 10° about a horizontal axis within 2 s. Net rotation
 *   counts, so vibration, which swings back and forth, does not trip it. The whole 2 s is marked.
 * - [Quality.LOOSE]: gravity moved more than 5° in the phone's frame over 10 s, driving straight
 * - [Quality.UNMOUNTED]: either of those for more than half of 5 minutes
 *
 * Handling marks samples from before it was noticed, so [onBits] gets each sample's bits, in order,
 * two seconds late; [finish] delivers the rest at the end of a trip. It holds state: use one per
 * trip. The first two match the Python reference (`turbref/signal.py`), which has no third.
 */
class MotionGates(private val onBits: (Int) -> Unit) {
    private val turned = Array(HANDLED_SPAN + 1) { Vec3(0.0, 0.0, 0.0) }
    private val gravity = Array(LOOSE_SPAN) { Vec3(0.0, 0.0, 0.0) }
    private val loose = BooleanArray(HANDLED_SPAN)
    private val unfit = BooleanArray(UNMOUNTED_SPAN)
    private var unfitCount = 0
    private var count = 0L
    private var reported = 0L
    private var lastHandled = NEVER

    /** One sample: rotation in rad/s and gravity in m/s², both in the phone's frame. */
    fun add(gyro: Vec3, grav: Vec3) {
        val up = grav.unit
        val tilting = gyro - up * (gyro dot up)
        // Degrees turned since the start. Only the size of a turn is used, so its sign is free.
        val soFar = turned[turnedSlot(count)]
        turned[turnedSlot(count + 1)] = soFar - tilting * (DEG_PER_RAD / SAMPLE_HZ)
        loose[(count % HANDLED_SPAN).toInt()] = isLoose(up, gyro dot up)
        gravity[(count % LOOSE_SPAN).toInt()] = up
        count++
        if (count >= HANDLED_SPAN) {
            val start = count - HANDLED_SPAN
            if ((turned[turnedSlot(count)] - turned[turnedSlot(start)]).norm > HANDLED_DEG) {
                lastHandled = start
            }
            report()
        }
    }

    /** Delivers the last samples' bits. A trip under 2 s is judged on its whole length. */
    fun finish() {
        val short = count in 1 until HANDLED_SPAN
        if (short && turned[turnedSlot(count)].norm > HANDLED_DEG) lastHandled = 0L
        while (reported < count) report()
    }

    private fun isLoose(up: Vec3, yawRadPerS: Double): Boolean {
        if (count < LOOSE_SPAN) return false
        val cosine = (up dot gravity[(count % LOOSE_SPAN).toInt()]).coerceIn(-1.0, 1.0)
        val straight = abs(yawRadPerS * DEG_PER_RAD) < STRAIGHT_DEG_PER_S
        return straight && acos(cosine) * DEG_PER_RAD > LOOSE_DEG
    }

    private fun report() {
        val i = reported++
        val isHandled = lastHandled != NEVER && i - lastHandled < HANDLED_SPAN
        val isLoose = loose[(i % HANDLED_SPAN).toInt()]
        val slot = (i % UNMOUNTED_SPAN).toInt()
        if (unfit[slot]) unfitCount--
        unfit[slot] = isHandled || isLoose
        if (unfit[slot]) unfitCount++
        var bits = 0
        if (isHandled) bits = bits or Quality.HANDLED
        if (isLoose) bits = bits or Quality.LOOSE
        if (unfitCount > UNMOUNTED_SPAN / 2) bits = bits or Quality.UNMOUNTED
        onBits(bits)
    }

    private fun turnedSlot(i: Long): Int = (i % turned.size).toInt()

    private companion object {
        const val SAMPLE_HZ = 100.0
        const val DEG_PER_RAD = 180.0 / PI
        const val HANDLED_DEG = 10.0
        const val LOOSE_DEG = 5.0

        /** Turning faster than this moves gravity's estimate by itself. */
        const val STRAIGHT_DEG_PER_S = 3.0

        /** 2 s, 10 s and 5 min, in samples. */
        const val HANDLED_SPAN = 200
        const val LOOSE_SPAN = 1_000
        const val UNMOUNTED_SPAN = 30_000

        const val NEVER = -1L
    }
}
