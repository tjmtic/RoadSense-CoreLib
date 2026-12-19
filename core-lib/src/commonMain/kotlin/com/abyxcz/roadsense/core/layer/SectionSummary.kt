package com.abyxcz.roadsense.core.layer

import com.abyxcz.roadsense.core.crash.Crash
import com.abyxcz.roadsense.core.crime.CrimeIncident
import com.abyxcz.roadsense.core.crime.CrimeKind

/** Counts by hour of the day (index 0–23): the window, and the same window a year earlier. */
data class HourlyCounts(val current: List<Int>, val yearEarlier: List<Int>) {
    val currentTotal: Int
        get() = current.sum()

    val yearEarlierTotal: Int
        get() = yearEarlier.sum()
}

/**
 * What the address card shows for one street section: crashes in the crash window and crime by kind
 * in the crime window, each against the same window a year earlier. Counts only, never a rating.
 */
data class SectionSummary(
    val sectionId: String,
    val crashes: HourlyCounts,
    val injuryCrashes: HourlyCounts,
    val crime: Map<CrimeKind, HourlyCounts>,
)

/** The windows a summary counts over, ending on [endDay] (an ISO date, included). */
data class Windows(val endDay: String, val crashDays: Int = 365, val crimeDays: Int = 90)

object Summaries {
    private const val HOURS = 24
    private const val DAYS_PER_YEAR = 365

    /**
     * One summary per section that has anything attached. [crashes] and [crime] are already
     * attached to sections (section id to item); items without a usable date or hour are not
     * counted.
     */
    fun build(
        windows: Windows,
        crashes: List<Pair<String, Crash>>,
        crime: List<Pair<String, CrimeIncident>>,
    ): List<SectionSummary> {
        val end =
            requireNotNull(IsoDay.epochDay(windows.endDay)) { "bad end day ${windows.endDay}" }
        val crashesBySection = crashes.groupBy({ it.first }, { it.second })
        val crimeBySection = crime.groupBy({ it.first }, { it.second })
        val ids = (crashesBySection.keys + crimeBySection.keys).sorted()
        return ids.map { id ->
            val ownCrashes = crashesBySection[id].orEmpty()
            val ownCrime = crimeBySection[id].orEmpty()
            SectionSummary(
                sectionId = id,
                crashes = count(ownCrashes.map { it.occurredAt }, end, windows.crashDays),
                injuryCrashes =
                    count(
                        ownCrashes.filter { it.injured + it.killed > 0 }.map { it.occurredAt },
                        end,
                        windows.crashDays,
                    ),
                crime =
                    CrimeKind.entries.associateWith { kind ->
                        count(
                            ownCrime.filter { it.kind == kind }.map { it.occurredAt },
                            end,
                            windows.crimeDays,
                        )
                    },
            )
        }
    }

    private fun count(times: List<String>, end: Long, days: Int): HourlyCounts {
        val current = MutableList(HOURS) { 0 }
        val earlier = MutableList(HOURS) { 0 }
        times.forEach { time ->
            val day = IsoDay.epochDay(time)
            val hour = IsoDay.hour(time)
            if (day != null && hour != null) {
                val age = end - day
                if (age in 0 until days) current[hour]++
                if (age - DAYS_PER_YEAR in 0 until days) earlier[hour]++
            }
        }
        return HourlyCounts(current, earlier)
    }
}
