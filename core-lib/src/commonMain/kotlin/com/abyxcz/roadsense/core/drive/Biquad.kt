package com.abyxcz.roadsense.core.drive

/**
 * Runs one second-order filter over a stream, one sample at a time (direct form I, starting from
 * rest). It holds state: use one per stream and per trip.
 */
class Biquad(private val coeffs: BiquadCoeffs) {
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun next(x: Double): Double {
        val feedForward = coeffs.b0 * x + coeffs.b1 * x1 + coeffs.b2 * x2
        val y = feedForward - coeffs.a1 * y1 - coeffs.a2 * y2
        x2 = x1
        x1 = x
        y2 = y1
        y1 = y
        return y
    }
}
