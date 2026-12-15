package com.abyxcz.roadsense.core.crime

import com.abyxcz.roadsense.core.geo.LatLon

/** The kinds of crime a driver parking and walking to a door cares about, by NIBRS offense code. */
enum class CrimeKind(val nibrsCodes: Set<String>) {
    VEHICLE_THEFT(setOf("240")),
    FROM_VEHICLE(setOf("23F", "23G")),
    ROBBERY(setOf("120")),
    ASSAULT(setOf("13A", "13B"));

    companion object {
        /** The kind for a NIBRS code such as "23F", or null when it is not driver-relevant. */
        fun of(nibrsCode: String?): CrimeKind? = entries.firstOrNull {
            nibrsCode?.trim()?.uppercase() in it.nibrsCodes
        }
    }
}

/**
 * One offense from LAPD's NIBRS data. [occurredAt] is local time to the minute
 * ("2026-11-02T16:30"); [point] is the hundred-block point LAPD publishes, so it is only good to
 * about one block.
 */
data class CrimeIncident(
    val id: String,
    val occurredAt: String,
    val kind: CrimeKind,
    val place: String,
    val point: LatLon,
)
