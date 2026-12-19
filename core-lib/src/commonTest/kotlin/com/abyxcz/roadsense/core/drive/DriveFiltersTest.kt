package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DriveFiltersTest {
    private fun assertCoeffs(want: List<Double>, got: BiquadCoeffs) =
        want.zip(listOf(got.b0, got.b1, got.b2, got.a1, got.a2)).forEach { (w, g) ->
            assertEquals(w, g, 1e-12)
        }

    /** Steady gain at [hz], from the filter's transfer function at 100 Hz. */
    private fun gain(c: BiquadCoeffs, hz: Double): Double {
        val w = 2.0 * PI * hz / DriveFilters.SAMPLE_HZ
        val top = hypot(c.b0 + c.b1 * cos(w) + c.b2 * cos(2 * w), c.b1 * sin(w) + c.b2 * sin(2 * w))
        val bottom =
            hypot(1.0 + c.a1 * cos(w) + c.a2 * cos(2 * w), c.a1 * sin(w) + c.a2 * sin(2 * w))
        return top / bottom
    }

    @Test
    fun coefficientsMatchTheReference() {
        // turbref/signal.py highpass_coeffs(1.0) and bandpass_coeffs(lo, hi), fs = 100 Hz.
        assertCoeffs(
            listOf(
                0.9565432255568768,
                -1.9130864511137535,
                0.9565432255568768,
                -1.9111970674260732,
                0.9149758348014339,
            ),
            BiquadCoeffs.highPass(1.0, 100.0),
        )
        val bands =
            listOf(
                listOf(
                    0.08636402701376218,
                    0.0,
                    -0.08636402701376218,
                    -1.8128205579379957,
                    0.8272719459724756,
                ),
                listOf(
                    0.20430082430026442,
                    0.0,
                    -0.20430082430026442,
                    -1.4397865479275527,
                    0.5913983513994713,
                ),
                listOf(
                    0.30203599560113936,
                    0.0,
                    -0.30203599560113936,
                    -0.6040719912022788,
                    0.3959280087977212,
                ),
                listOf(
                    0.4208077798377319,
                    0.0,
                    -0.4208077798377319,
                    0.8416155596754636,
                    0.1583844403245363,
                ),
            )
        assertEquals(
            listOf(1.0 to 4.0, 4.0 to 12.0, 12.0 to 25.0, 25.0 to 45.0),
            DriveFilters.BANDS_HZ,
        )
        DriveFilters.BANDS_HZ.zip(bands).forEach { (edges, want) ->
            assertCoeffs(want, BiquadCoeffs.bandPass(edges.first, edges.second, 100.0))
        }
    }

    @Test
    fun halfPowerLandsOnEveryEdge() {
        val halfPower = 1.0 / sqrt(2.0)
        val highPass = BiquadCoeffs.highPass(1.0, 100.0)
        assertEquals(halfPower, gain(highPass, 1.0), 1e-9)
        assertTrue(gain(highPass, 0.1) < 0.011)
        assertEquals(1.0, gain(highPass, 10.0), 0.005)
        DriveFilters.BANDS_HZ.forEach { (low, high) ->
            val c = BiquadCoeffs.bandPass(low, high, 100.0)
            assertEquals(halfPower, gain(c, low), 1e-9, "low edge of $low-$high Hz")
            assertEquals(halfPower, gain(c, high), 1e-9, "high edge of $low-$high Hz")
        }
    }

    @Test
    fun theStreamMatchesTheReference() {
        // turbref/signal.py biquad(impulse, highpass_coeffs(1.0)), m/s².
        val want =
            listOf(
                0.9565432255568768,
                -0.08494384356317375,
                -0.08101513548451955,
                -0.07711432517968245,
                -0.07325378091845014,
                -0.06944466721278478,
                -0.06569700497723359,
                -0.06201973089563945,
            )
        val filter = DriveFilters.highPass()
        want.forEachIndexed { i, w ->
            assertEquals(w, filter.next(if (i == 0) 1.0 else 0.0), 1e-12)
        }
    }
}
