package com.abyxcz.roadsense.core.geo

/** A geohash cell's edges, WGS84 degrees. A point is inside when lo <= value < hi. */
data class GeohashBounds(
    val latLo: Double,
    val latHi: Double,
    val lonLo: Double,
    val lonHi: Double,
) {
    val center: LatLon
        get() = LatLon((latLo + latHi) / 2.0, (lonLo + lonHi) / 2.0)
}

/**
 * Geohash cells: the grid the personal layer measures roads in. Geohash-8 cells are 0.000343° of
 * longitude by 0.000172° of latitude, about 32 m × 19 m at 34°N. Pure Kotlin, no map data. Matches
 * the Python reference (`turbref/geo.py`).
 */
object Geohash {
    /** The precision the personal layer uses. */
    const val CELL_PRECISION = 8

    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"
    private const val BITS_PER_CHAR = 5
    private const val MAX_LAT = 90.0
    private const val MAX_LON = 180.0

    /** One axis of the cell being narrowed, in degrees. */
    private class Range(var lo: Double, var hi: Double) {
        /** Keeps the upper half when [bit] is 1, else the lower half. */
        fun narrow(bit: Int) {
            val mid = (lo + hi) / 2.0
            if (bit == 1) lo = mid else hi = mid
        }

        /** The bit that says which half [value] is in, after keeping that half. */
        fun split(value: Double): Int {
            val bit = if (value >= (lo + hi) / 2.0) 1 else 0
            narrow(bit)
            return bit
        }
    }

    /** The geohash of a point, [precision] characters long. */
    fun encode(lat: Double, lon: Double, precision: Int = CELL_PRECISION): String {
        val lats = Range(-MAX_LAT, MAX_LAT)
        val lons = Range(-MAX_LON, MAX_LON)
        val out = StringBuilder()
        var evenBit = true // even bits refine longitude
        while (out.length < precision) {
            var ch = 0
            repeat(BITS_PER_CHAR) {
                val bit = if (evenBit) lons.split(lon) else lats.split(lat)
                ch = (ch shl 1) or bit
                evenBit = !evenBit
            }
            out.append(BASE32[ch])
        }
        return out.toString()
    }

    /** The edges of the cell [code] names. */
    fun bounds(code: String): GeohashBounds {
        val lats = Range(-MAX_LAT, MAX_LAT)
        val lons = Range(-MAX_LON, MAX_LON)
        var evenBit = true
        for (c in code) {
            val value = BASE32.indexOf(c)
            require(value >= 0) { "not a geohash character: $c" }
            for (shift in BITS_PER_CHAR - 1 downTo 0) {
                val bit = (value shr shift) and 1
                if (evenBit) lons.narrow(bit) else lats.narrow(bit)
                evenBit = !evenBit
            }
        }
        return GeohashBounds(lats.lo, lats.hi, lons.lo, lons.hi)
    }
}
