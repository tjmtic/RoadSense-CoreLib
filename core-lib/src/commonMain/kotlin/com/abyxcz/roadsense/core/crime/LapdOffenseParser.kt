package com.abyxcz.roadsense.core.crime

import com.abyxcz.roadsense.core.geo.LatLon
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads rows of LAPD's "NIBRS Offenses" dataset (data.lacity.org k7nn-b2ep, Socrata JSON) and keeps
 * only driver-relevant ones: a [CrimeKind] at a street-like place, with a point and a sane date.
 * Everything else is dropped here, so nothing else ever stores it.
 */
object LapdOffenseParser {
    /** LAPD's premise descriptions for places a driver parks or walks from the car. */
    val STREET_LIKE_PLACES =
        setOf(
            "Street/Parkway",
            "Highway / Road / Alley / Street",
            "Sidewalk",
            "Alley",
            "Parking Lot / Garage / Drop Lot",
            "Parking underground/building",
            "Driveway (Residential)",
            "Vehicle, Passenger/Truck",
            "Service / Gas Station",
        )

    /** LAPD's data has rows dated as early as 1800; nothing before this is believed. */
    private const val FIRST_YEAR = 2010
    private const val DATE_LENGTH = 10 // "2026-11-02"
    private const val YEAR_LENGTH = 4
    private const val TIME_LENGTH = 4 // "1630"
    private const val HOUR_DIGITS = 2

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(rowsJson: String): List<CrimeIncident> =
        json.decodeFromString<List<Row>>(rowsJson).mapNotNull { it.toIncident() }

    private fun Row.toIncident(): CrimeIncident? {
        val place = premise?.trim().orEmpty()
        val kind = CrimeKind.of(nibrsCode)?.takeIf { place in STREET_LIKE_PLACES }
        val time = occurredAt()
        val point = point()
        if (kind == null || time == null || point == null) return null
        return CrimeIncident(id.orEmpty(), time, kind, place, point)
    }

    /** "2026-11-02T00:00:00.000" + "1630" -> "2026-11-02T16:30", or null if either is unusable. */
    private fun Row.occurredAt(): String? {
        val date =
            dateOccurred?.take(DATE_LENGTH)?.takeIf {
                it.length == DATE_LENGTH && (it.take(YEAR_LENGTH).toIntOrNull() ?: 0) >= FIRST_YEAR
            }
        val time =
            timeOccurred?.trim()?.padStart(TIME_LENGTH, '0')?.takeIf { it.length == TIME_LENGTH }
        if (date == null || time == null) return null
        return "${date}T${time.take(HOUR_DIGITS)}:${time.drop(HOUR_DIGITS)}"
    }

    private fun Row.point(): LatLon? {
        val lat = latitude?.toDoubleOrNull()?.takeIf { it != 0.0 }
        val lon = longitude?.toDoubleOrNull()?.takeIf { it != 0.0 }
        return if (lat == null || lon == null) null else LatLon(lat, lon)
    }

    @Serializable
    private data class Row(
        @SerialName("uniquenibrno") val id: String? = null,
        @SerialName("date_occ") val dateOccurred: String? = null,
        @SerialName("time_occ") val timeOccurred: String? = null,
        @SerialName("nibr_code") val nibrsCode: String? = null,
        @SerialName("premis_desc") val premise: String? = null,
        @SerialName("hndrdth_lat") val latitude: String? = null,
        @SerialName("hndrdth_lon") val longitude: String? = null,
    )
}
