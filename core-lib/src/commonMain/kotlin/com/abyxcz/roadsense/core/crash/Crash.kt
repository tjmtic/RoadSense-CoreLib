package com.abyxcz.roadsense.core.crash

import com.abyxcz.roadsense.core.geo.LatLon

/** A compass direction a crash report uses for its offset, with its bearing in degrees. */
enum class Compass(val bearingDeg: Double) {
    N(0.0),
    E(90.0),
    S(180.0),
    W(270.0);

    companion object {
        /** "N", "E", "S" or "W" in any case; anything else is null. */
        fun of(code: String?): Compass? = entries.firstOrNull {
            it.name == code?.trim()?.uppercase()
        }
    }
}

/** "S 147 F" in a crash report: the crash was [feet] in [direction] from the intersection. */
data class CrashOffset(val direction: Compass, val feet: Int)

/**
 * One crash from the California Crash Reporting System. Road names are normalized; [occurredAt] is
 * local time as reported, to the minute ("2026-01-16T07:40"). [reported] is the report's own point,
 * which LAPD rarely fills in; otherwise the crash is placed from its roads and [offset].
 */
data class Crash(
    val id: String,
    val occurredAt: String,
    val primaryRoad: String,
    val secondaryRoad: String,
    val offset: CrashOffset?,
    val collisionType: String,
    val injured: Int,
    val killed: Int,
    val hitAndRun: Boolean,
    val reported: LatLon?,
)
