package com.abyxcz.roadsense.core.drive

/**
 * One stretch of about 25 m. Samples are counted at 100 Hz from the start of the trip: [first] is
 * in the stretch and [end] is the first sample of the next one.
 */
data class Stretch(val first: Long, val end: Long, val distanceM: Double)

/**
 * Cuts a trip into stretches of 25 m, from the speed at each 100 Hz sample. Matches the Python
 * reference (`extract` in `turbref/signal.py`): cuts sit at whole multiples of 25 m from the start,
 * so errors don't add up, and what is left at the end of a trip is not a stretch. It holds state:
 * use one per trip.
 */
class DistanceWindower(private val onStretch: (Stretch) -> Unit) {
    private var count = 0L
    private var travelledM = 0.0
    private var cuts = 1
    private var first = 0L
    private var firstAtM = 0.0

    fun add(speedMps: Double) {
        if (count > 0) travelledM += speedMps / SAMPLE_HZ
        if (travelledM >= cuts * WINDOW_M - ROUNDING_M) {
            onStretch(Stretch(first, count, travelledM - firstAtM))
            first = count
            firstAtM = travelledM
            cuts++
        }
        count++
    }

    companion object {
        const val WINDOW_M = 25.0

        private const val SAMPLE_HZ = 100.0
        private const val ROUNDING_M = 1e-6
    }
}
