package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The coefficients of one second-order filter, scaled so a0 = 1. Frequencies are in Hz. Matches the
 * Python reference (`turbref/signal.py`).
 */
data class BiquadCoeffs(
    val b0: Double,
    val b1: Double,
    val b2: Double,
    val a1: Double,
    val a2: Double,
) {
    companion object {
        private val BUTTERWORTH_Q = 1.0 / sqrt(2.0)

        /** 2nd-order Butterworth high-pass: half power at [cutoffHz]. */
        fun highPass(cutoffHz: Double, sampleHz: Double): BiquadCoeffs {
            val w0 = 2.0 * PI * cutoffHz / sampleHz
            val cosW = cos(w0)
            val alpha = sin(w0) / (2.0 * BUTTERWORTH_Q)
            val a0 = 1.0 + alpha
            return BiquadCoeffs(
                b0 = (1.0 + cosW) / 2.0 / a0,
                b1 = -(1.0 + cosW) / a0,
                b2 = (1.0 + cosW) / 2.0 / a0,
                a1 = -2.0 * cosW / a0,
                a2 = (1.0 - alpha) / a0,
            )
        }

        /**
         * 1st-order Butterworth band-pass with both edges prewarped, so half power lands exactly on
         * [lowHz] and [highHz] even near half the sample rate. Peak gain 1.
         */
        fun bandPass(lowHz: Double, highHz: Double, sampleHz: Double): BiquadCoeffs {
            val low = tan(PI * lowHz / sampleHz)
            val high = tan(PI * highHz / sampleHz)
            val width = high - low
            val product = low * high
            val a0 = 1.0 + width + product
            return BiquadCoeffs(
                b0 = width / a0,
                b1 = 0.0,
                b2 = -width / a0,
                a1 = 2.0 * (product - 1.0) / a0,
                a2 = (1.0 - width + product) / a0,
            )
        }
    }
}
