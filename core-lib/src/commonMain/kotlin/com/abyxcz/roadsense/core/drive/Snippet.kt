package com.abyxcz.roadsense.core.drive

/**
 * The raw motion around a spike as bytes, kept for training a classifier later: for each 100 Hz
 * moment, acceleration x, y, z (m/s²) then rotation x, y, z (rad/s), as little-endian 32-bit
 * floats. Two seconds take 4.8 KB.
 */
object Snippet {
    fun encode(moments: List<Moment>): ByteArray {
        val values =
            moments.flatMap { listOf(it.acc, it.gyro) }.flatMap { listOf(it.x, it.y, it.z) }
        return ByteArray(values.size * Float.SIZE_BYTES) { i ->
            val bits = values[i / Float.SIZE_BYTES].toFloat().toRawBits()
            (bits shr (i % Float.SIZE_BYTES * Byte.SIZE_BITS)).toByte()
        }
    }
}
