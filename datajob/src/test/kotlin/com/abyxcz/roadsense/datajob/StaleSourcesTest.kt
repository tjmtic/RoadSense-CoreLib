package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.source.Source
import kotlin.test.Test
import kotlin.test.assertEquals

class StaleSourcesTest {
    // The dates seen on 2026-12-15: CCRS ran to Dec 10, the StreetsLA layer was edited Nov 19.
    private val fresh =
        mapOf(
            Source.STREETS to "2026-11-19",
            Source.HIGH_INJURY_NETWORK to "2024-06-30",
            Source.CRASHES to "2026-12-10",
            Source.CRIME to "2026-12-01",
        )

    @Test
    fun nothingIsFlaggedWhenEverySourceIsCurrent() {
        assertEquals(emptyList(), StaleSources.check(fresh, "2026-12-15"))
    }

    @Test
    fun aFeedThatStoppedIsFlaggedWithItsAge() {
        // LAPD's collision dataset's last record was in March 2025.
        val stale = StaleSources.check(fresh + (Source.CRASHES to "2025-03-31"), "2026-12-15")
        assertEquals(listOf(StaleSource(Source.CRASHES, "2025-03-31", 624, 30)), stale)
    }

    @Test
    fun theLimitIsInclusiveAndTheEditionIsNeverFlagged() {
        val day31 = fresh + (Source.CRIME to "2026-11-14")
        assertEquals(
            listOf(Source.CRIME),
            StaleSources.check(day31, "2026-12-15").map { it.source },
        )
        val day30 = fresh + (Source.CRIME to "2026-11-15")
        assertEquals(emptyList(), StaleSources.check(day30, "2026-12-15"))
        // The High Injury Network has no allowance, however old.
        assertEquals(
            emptyList(),
            StaleSources.check(fresh, "2030-01-01").filter {
                it.source == Source.HIGH_INJURY_NETWORK
            },
        )
    }

    @Test
    fun aMissingOrBadDateCountsAsStale() {
        val stale =
            StaleSources.check(fresh - Source.CRIME + (Source.STREETS to "n/a"), "2026-12-15")
        assertEquals(listOf(Source.STREETS, Source.CRIME), stale.map { it.source })
    }
}
