package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.LatLon

/**
 * StreetsLA's pavement grade for a section (its PCI_STATUS); UNKNOWN when the inventory has none.
 */
enum class PavementGrade {
    GOOD,
    FAIR,
    POOR,
    UNKNOWN;

    companion object {
        /** "Good" / "Fair" / "Poor" in any case; anything else is UNKNOWN. */
        fun of(pciStatus: String?): PavementGrade =
            when (pciStatus?.trim()?.uppercase()) {
                "GOOD" -> GOOD
                "FAIR" -> FAIR
                "POOR" -> POOR
                else -> UNKNOWN
            }
    }
}

/**
 * One block of one street, between two cross streets, as the StreetsLA inventory has it. Names are
 * normalized ([StreetName.normalize]); [points] run along the street, at least two of them.
 */
data class StreetSection(
    val id: String,
    val street: String,
    val from: String,
    val to: String,
    val grade: PavementGrade,
    val points: List<LatLon>,
)
