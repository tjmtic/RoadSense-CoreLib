package com.abyxcz.roadsense.core.crash

import com.abyxcz.roadsense.core.geo.Geo
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.street.StreetIndex

/** Where a crash was placed, and how; or why it couldn't be. */
sealed interface CrashPlace {
    data class Located(val point: LatLon, val how: How) : CrashPlace

    data class Unplaced(val reason: Reason) : CrashPlace

    enum class How {
        /** The report's own point. */
        REPORTED,
        /** The intersection of its two roads. */
        INTERSECTION,
        /** The intersection, moved by the report's offset ("E 50 F"). */
        OFFSET,
    }

    enum class Reason {
        /** One or both road names are missing. */
        NO_ROADS,
        /** The inventory doesn't show the two roads meeting (often a misspelled name). */
        NO_INTERSECTION,
    }
}

/**
 * Places LAPD crashes, which come with road names rather than points: the intersection of the
 * primary and secondary roads, then the report's offset along a compass direction. Unplaced crashes
 * keep their reason, so the data job can report how many and why.
 */
class CrashLocator(private val streets: StreetIndex) {
    fun place(crash: Crash): CrashPlace {
        val reported = crash.reported
        val hasRoads = crash.primaryRoad.isNotEmpty() && crash.secondaryRoad.isNotEmpty()
        val corner =
            if (hasRoads) streets.intersection(crash.primaryRoad, crash.secondaryRoad) else null
        val offset = crash.offset
        return when {
            reported != null -> CrashPlace.Located(reported, CrashPlace.How.REPORTED)
            !hasRoads -> CrashPlace.Unplaced(CrashPlace.Reason.NO_ROADS)
            corner == null -> CrashPlace.Unplaced(CrashPlace.Reason.NO_INTERSECTION)
            offset == null -> CrashPlace.Located(corner, CrashPlace.How.INTERSECTION)
            else -> {
                val meters = offset.feet * Geo.METERS_PER_FOOT
                val point = Geo.offset(corner, offset.direction.bearingDeg, meters)
                CrashPlace.Located(point, CrashPlace.How.OFFSET)
            }
        }
    }
}
