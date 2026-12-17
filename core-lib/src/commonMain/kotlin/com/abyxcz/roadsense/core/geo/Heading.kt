package com.abyxcz.roadsense.core.geo

/**
 * Heading buckets keep the two directions of a road apart: eight 45° sectors centred on north (0),
 * north-east (1), east (2) and so on. Matches the Python reference (`turbref/geo.py`).
 */
object Heading {
    const val BUCKETS = 8

    private const val FULL_TURN_DEG = 360.0
    private const val SECTOR_DEG = 45.0
    private const val HALF_SECTOR_DEG = 22.5

    /** The bucket of a course in degrees clockwise from north; any angle, negative too. */
    fun bucket(headingDeg: Double): Int =
        ((headingDeg.mod(FULL_TURN_DEG) + HALF_SECTOR_DEG) / SECTOR_DEG).toInt() % BUCKETS
}
