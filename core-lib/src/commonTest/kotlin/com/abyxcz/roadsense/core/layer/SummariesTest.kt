package com.abyxcz.roadsense.core.layer

import com.abyxcz.roadsense.core.crash.Crash
import com.abyxcz.roadsense.core.crime.CrimeIncident
import com.abyxcz.roadsense.core.crime.CrimeKind
import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SummariesTest {
    @Test
    fun epochDaysMatchPython() {
        // Expected values from Python: (date.fromisoformat(s) - date(1970, 1, 1)).days
        assertEquals(0L, IsoDay.epochDay("1970-01-01"))
        assertEquals(-1L, IsoDay.epochDay("1969-12-31"))
        assertEquals(11016L, IsoDay.epochDay("2000-02-29"))
        assertEquals(20785L, IsoDay.epochDay("2026-11-28T16:30"))
        assertEquals(20802L, IsoDay.epochDay("2026-12-15"))
        assertEquals(20437L, IsoDay.epochDay("2025-12-15"))
        assertNull(IsoDay.epochDay("soon"))
    }

    @Test
    fun hoursComeFromTheTime() {
        assertEquals(16, IsoDay.hour("2026-11-28T16:30"))
        assertEquals(0, IsoDay.hour("2026-11-28T00:05"))
        assertNull(IsoDay.hour("2026-11-28"))
    }

    private fun crash(at: String, injured: Int = 0) =
        Crash("c", at, "OLYMPIC BL", "WESTERN AV", null, "REAR END", injured, 0, false, null)

    private fun crime(at: String, kind: CrimeKind) =
        CrimeIncident("i", at, kind, "Street/Parkway", LatLon(34.05, -118.3))

    @Test
    fun countsFallInTheirWindowAndHour() {
        val windows = Windows(endDay = "2026-12-15")
        val summaries =
            Summaries.build(
                windows,
                crashes =
                    listOf(
                        "A" to crash("2026-12-15T08:10", injured = 1), // the end day counts
                        "A" to crash("2025-12-16T08:40"), // 364 days before: inside
                        "A" to crash("2025-12-15T09:00"), // 365 days before: a year earlier
                        "A" to
                            crash("2024-12-16T09:00"), // 729 days before: a year earlier, last day
                        "A" to crash("2024-12-15T09:00"), // 730 days before: outside both
                    ),
                crime =
                    listOf(
                        "B" to crime("2026-12-01T22:15", CrimeKind.VEHICLE_THEFT),
                        "B" to crime("2026-09-15T22:15", CrimeKind.VEHICLE_THEFT), // 91 days: out
                        "B" to crime("2025-12-01T23:00", CrimeKind.VEHICLE_THEFT),
                        "A" to crime("2026-12-14T03:00", CrimeKind.ROBBERY),
                    ),
            )
        assertEquals(listOf("A", "B"), summaries.map { it.sectionId })
        val a = summaries[0]
        assertEquals(2, a.crashes.currentTotal)
        assertEquals(2, a.crashes.current[8])
        assertEquals(2, a.crashes.yearEarlierTotal)
        assertEquals(1, a.injuryCrashes.currentTotal)
        assertEquals(1, a.crime.getValue(CrimeKind.ROBBERY).current[3])
        val b = summaries[1]
        assertEquals(0, b.crashes.currentTotal)
        assertEquals(1, b.crime.getValue(CrimeKind.VEHICLE_THEFT).current[22])
        assertEquals(1, b.crime.getValue(CrimeKind.VEHICLE_THEFT).yearEarlier[23])
        assertEquals(0, b.crime.getValue(CrimeKind.ASSAULT).currentTotal)
    }
}
