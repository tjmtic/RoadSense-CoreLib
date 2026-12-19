package com.abyxcz.roadsense.core.crash

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.street.StreetName
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads a data.ca.gov `datastore_search` response for a CCRS "Crashes_<year>" resource. A record
 * without an id or a date is skipped. Only feet ("F") offsets are kept, rounded to the foot: CCRS
 * gives some distances with decimals (75.93).
 */
object CcrsParser {
    private const val FEET = "F"
    private const val MINUTE_LENGTH = 16 // "2026-01-16T07:40"

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(responseBody: String): List<Crash> =
        json.decodeFromString<Response>(responseBody).result.records.mapNotNull { it.toCrash() }

    private fun Record.toCrash(): Crash? {
        val time = dateTime?.take(MINUTE_LENGTH)
        if (id == null || time == null || time.length < MINUTE_LENGTH) return null
        return Crash(
            id = id.toString(),
            occurredAt = time,
            primaryRoad = StreetName.normalize(primaryRoad.orEmpty()),
            secondaryRoad = StreetName.normalize(secondaryRoad.orEmpty()),
            offset = offset(),
            collisionType = collisionType?.trim().orEmpty(),
            injured = injured ?: 0,
            killed = killed ?: 0,
            hitAndRun = !hitRun.isNullOrBlank(),
            reported = reportedPoint(),
        )
    }

    private fun Record.offset(): CrashOffset? {
        val direction = Compass.of(secondaryDirection)
        val feet = secondaryDistance?.takeIf { secondaryUnit == FEET }?.roundToInt()
        return if (direction == null || feet == null) null else CrashOffset(direction, feet)
    }

    /** The report's own point; LAPD leaves it empty, and 0.0 means empty too. */
    private fun Record.reportedPoint(): LatLon? {
        val lat = latitude?.takeIf { it != 0.0 }
        val lon = longitude?.takeIf { it != 0.0 }
        return if (lat == null || lon == null) null else LatLon(lat, lon)
    }

    @Serializable private class Response(val result: Result)

    @Serializable private class Result(val records: List<Record> = emptyList())

    @Serializable
    private data class Record(
        @SerialName("Collision Id") val id: Long? = null,
        @SerialName("Crash Date Time") val dateTime: String? = null,
        @SerialName("PrimaryRoad") val primaryRoad: String? = null,
        @SerialName("SecondaryRoad") val secondaryRoad: String? = null,
        @SerialName("SecondaryDirection") val secondaryDirection: String? = null,
        @SerialName("SecondaryDistance") val secondaryDistance: Double? = null,
        @SerialName("SecondaryUnitOfMeasure") val secondaryUnit: String? = null,
        @SerialName("Collision Type Description") val collisionType: String? = null,
        @SerialName("NumberInjured") val injured: Int? = null,
        @SerialName("NumberKilled") val killed: Int? = null,
        @SerialName("Latitude") val latitude: Double? = null,
        @SerialName("Longitude") val longitude: Double? = null,
        @SerialName("HitRun") val hitRun: String? = null,
    )
}
