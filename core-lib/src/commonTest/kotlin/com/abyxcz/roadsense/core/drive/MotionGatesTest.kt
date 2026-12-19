package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class MotionGatesTest {
    private fun rad(deg: Double) = deg * PI / 180.0

    /** Gravity for a phone tipped [deg] about its x axis, m/s². */
    private fun tipped(deg: Double): Vec3 {
        val g = CoreConvention.STANDARD_GRAVITY
        return Vec3(0.0, g * sin(rad(deg)), g * cos(rad(deg)))
    }

    // 40 s at 100 Hz: vibration until 9 s, picked up by 20° in half a second at 10 s, a slow 8°
    // slide from 25 to 33 s, and a turn from 36 to 37 s.
    private fun angle(t: Double): Double =
        when {
            t < 10.0 -> 30.0
            t < 10.5 -> 30.0 + 40.0 * (t - 10.0)
            t < 25.0 -> 50.0
            t < 33.0 -> 50.0 + (t - 25.0)
            else -> 58.0
        }

    private fun tiltRate(t: Double): Double =
        when {
            t < 9.0 -> 15.0 * sin(2 * PI * 1.5 * t)
            t in 10.0..<10.5 -> 40.0
            t in 25.0..<33.0 -> 1.0
            else -> 0.0
        }

    private fun bits(samples: Int, gyro: (Int) -> Vec3, grav: (Int) -> Vec3): List<Int> {
        val out = mutableListOf<Int>()
        val gates = MotionGates { out += it }
        repeat(samples) { gates.add(gyro(it), grav(it)) }
        gates.finish()
        return out
    }

    /** First and last sample of each run with [bit] set. */
    private fun runs(bits: List<Int>, bit: Int): List<Pair<Int, Int>> {
        val on = bits.map { Quality.has(it, bit) }
        val starts = on.indices.filter { on[it] && !(on.getOrNull(it - 1) ?: false) }
        val ends = on.indices.filter { on[it] && !(on.getOrNull(it + 1) ?: false) }
        return starts.zip(ends)
    }

    @Test
    fun matchesTheReference() {
        // turbref/signal.py handled_mask and loose_mask over the same 4000 samples.
        val got =
            bits(
                4000,
                gyro = { i ->
                    val t = i / 100.0
                    val yaw = if (t in 36.0..<37.0) rad(10.0) else 0.0
                    Vec3(rad(tiltRate(t)), yaw * sin(rad(angle(t))), yaw * cos(rad(angle(t))))
                },
                grav = { tipped(angle(it / 100.0)) },
            )
        assertEquals(4000, got.size)
        assertEquals(listOf(824 to 1223), runs(got, Quality.HANDLED))
        assertEquals(listOf(1013 to 2037, 3001 to 3599, 3700 to 3799), runs(got, Quality.LOOSE))
        assertEquals(emptyList(), runs(got, Quality.UNMOUNTED))
    }

    @Test
    fun aPhoneThatKeepsMovingIsUnmounted() {
        // Tipping steadily at 10 deg/s from the start: handled throughout, so unmounted after
        // half of 5 minutes.
        val got = bits(20_000, gyro = { Vec3(rad(10.0), 0.0, 0.0) }, grav = { tipped(it / 10.0) })
        assertEquals(listOf(0 to 19_999), runs(got, Quality.HANDLED))
        assertEquals(listOf(15_000 to 19_999), runs(got, Quality.UNMOUNTED))
    }

    @Test
    fun aShortTripIsJudgedOnItsWholeLength() {
        val flat = tipped(0.0)
        val tipping = Vec3(rad(20.0), 0.0, 0.0)
        assertEquals(List(100) { Quality.HANDLED }, bits(100, { tipping }, { flat }))
        assertEquals(List(40) { 0 }, bits(40, { tipping }, { flat }))
        assertEquals(emptyList(), bits(0, { tipping }, { flat }))
    }
}
