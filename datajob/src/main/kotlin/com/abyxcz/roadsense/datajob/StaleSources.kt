package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.layer.IsoDay
import com.abyxcz.roadsense.core.source.Source

/** A source whose newest data is older than it should be: [ageDays] old, allowed [allowedDays]. */
data class StaleSource(
    val source: Source,
    val dataDate: String,
    val ageDays: Long,
    val allowedDays: Int,
)

/**
 * Flags a source that has stopped publishing, so a run never ships an old layer as if it were new.
 * Crashes and crime are published continuously, so 30 days without a newer record means the feed
 * has stalled (LAPD's own collision dataset stopped in March 2025 without notice). StreetsLA
 * republishes its inventory as snapshots, so its allowance is a year. The High Injury Network is a
 * fixed edition (2024) and is never flagged.
 */
object StaleSources {
    private const val FEED_DAYS = 30
    private const val SNAPSHOT_DAYS = 365

    val ALLOWED_DAYS: Map<Source, Int> =
        mapOf(
            Source.CRASHES to FEED_DAYS,
            Source.CRIME to FEED_DAYS,
            Source.STREETS to SNAPSHOT_DAYS,
        )

    /**
     * The stale sources among [dataDates] (the day each source's data runs to) as of [today],
     * oldest first (ties in [Source] order). A source with an allowance and no usable date counts
     * as stale: nothing new was seen.
     */
    fun check(dataDates: Map<Source, String>, today: String): List<StaleSource> {
        val now = requireNotNull(IsoDay.epochDay(today)) { "bad day $today" }
        return ALLOWED_DAYS.mapNotNull { (source, allowed) ->
                val date = dataDates[source].orEmpty()
                val age = IsoDay.epochDay(date)?.let { now - it } ?: Long.MAX_VALUE
                if (age > allowed) StaleSource(source, date, age, allowed) else null
            }
            .sortedWith(
                compareByDescending<StaleSource> { it.ageDays }.thenBy { it.source.ordinal }
            )
    }
}
