package com.abyxcz.roadsense.core.drive

/**
 * The quality bits of a [Window]: why a window must not feed the map. A window with any bit set is
 * stored but never used. Values match the Python reference (`turbref/records.py`).
 */
object Quality {
    /** Mean speed under 15 km/h: stop-and-go traffic, parking lots, walking. */
    const val LOW_SPEED = 1

    /** Mean GPS accuracy worse than 15 m: the window may sit in the wrong cell. */
    const val POOR_GPS = 2

    /** The phone was tilted more than 10° within 2 s, or the screen was touched. */
    const val HANDLED = 4

    /** The gravity direction wandered more than 5° over 10 s while driving straight. */
    const val LOOSE = 8

    /** Loose or handled for more than half of the last 5 minutes. */
    const val UNMOUNTED = 16

    /** True when [quality] has [bit] set. */
    fun has(quality: Int, bit: Int): Boolean = quality and bit != 0
}
