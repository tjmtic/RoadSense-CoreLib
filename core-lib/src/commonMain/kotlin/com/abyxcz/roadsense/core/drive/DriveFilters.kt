package com.abyxcz.roadsense.core.drive

/**
 * The filters a drive's vertical acceleration goes through, at 100 Hz: the high-pass removes slopes
 * and body sway, then the four bands split what is left for [Window.band1] to [Window.band4]. Each
 * call makes new filters, starting from rest.
 */
object DriveFilters {
    const val SAMPLE_HZ = 100.0

    private const val EDGE_1_HZ = 1.0
    private const val EDGE_2_HZ = 4.0
    private const val EDGE_3_HZ = 12.0
    private const val EDGE_4_HZ = 25.0
    private const val EDGE_5_HZ = 45.0

    /** The four bands' low and high edges, Hz. */
    val BANDS_HZ: List<Pair<Double, Double>> =
        listOf(EDGE_1_HZ, EDGE_2_HZ, EDGE_3_HZ, EDGE_4_HZ, EDGE_5_HZ).zipWithNext()

    fun highPass(): Biquad = Biquad(BiquadCoeffs.highPass(EDGE_1_HZ, SAMPLE_HZ))

    /** Four band-passes, in the order of [BANDS_HZ]; feed them the high-passed signal. */
    fun bands(): List<Biquad> = BANDS_HZ.map { (low, high) ->
        Biquad(BiquadCoeffs.bandPass(low, high, SAMPLE_HZ))
    }
}
