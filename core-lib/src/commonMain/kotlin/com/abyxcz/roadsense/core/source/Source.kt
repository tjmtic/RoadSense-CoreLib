package com.abyxcz.roadsense.core.source

/**
 * The public sources phase 1 is built from (checked 2026-12-14). Every map layer names the sources
 * it came from and how new their data is, so a driver always sees how old a layer is.
 */
enum class Source(val id: String, val publisher: String, val url: String) {
    /** Street sections with a pavement grade (Good, Fair, Poor) and street names. */
    STREETS(
        id = "streetsla-inventory",
        publisher = "StreetsLA (City of Los Angeles)",
        url = "https://geohub.lacity.org",
    ),

    /** Crashes reported by every agency in California; LAPD's carry street names, rarely points. */
    CRASHES(
        id = "ccrs",
        publisher = "California Highway Patrol",
        url = "https://data.ca.gov/dataset/ccrs",
    ),

    /** The streets with the most deaths and serious injuries (2024 edition). */
    HIGH_INJURY_NETWORK(
        id = "hin-2024",
        publisher = "LADOT Vision Zero",
        url = "https://geohub.lacity.org",
    ),

    /** LAPD offenses in the national reporting format, located to the hundred-block. */
    CRIME(
        id = "lapd-nibrs-offenses",
        publisher = "Los Angeles Police Department",
        url = "https://data.lacity.org/d/k7nn-b2ep",
    );

    companion object {
        /** The source with this [id], or null. */
        fun byId(id: String): Source? = entries.firstOrNull { it.id == id }
    }
}
