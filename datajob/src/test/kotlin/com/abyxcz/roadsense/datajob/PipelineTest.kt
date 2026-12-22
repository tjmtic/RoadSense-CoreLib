package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.crash.CrashPlace
import com.abyxcz.roadsense.core.crime.CrimeKind
import com.abyxcz.roadsense.core.layer.Windows
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

class PipelineTest {
    // pipeline-fixture.json. Real: the four StreetsLA sections at Olympic Bl and Western Av; the
    // High Injury Network's
    // Olympic and Western lines near that corner; CCRS crashes 5026939 (OLYMPIC BLVD at WESTERN
    // AVE., E 50 F) and 5027170 (HIGHLAND AVE at MELOROSE AVE, a misspelling). 5026939 also comes
    // on a second page, as overlapping pages can. Made up: two crime rows, one 33 m south of the
    // corner on Western, one far from these sections.
    private val fixture =
        Json.parseToJsonElement(
                requireNotNull(javaClass.getResource("/pipeline-fixture.json")).readText()
            )
            .jsonObject

    private fun page(key: String) = listOf(fixture.getValue(key).toString())

    private val pages =
        SourcePages(
            streets = page("streets"),
            highInjuryNetwork = page("highInjuryNetwork"),
            crashes = fixture.getValue("crashes").jsonArray.map { it.toString() },
            crime = page("crime"),
        )

    private val result = Pipeline.run(pages, Windows(endDay = "2026-12-15"))

    @Test
    fun theReportCountsEveryStep() {
        val report = result.report
        assertEquals(4, report.sections)
        assertEquals(4, report.sectionsOnHighInjuryNetwork)
        assertEquals(2, report.crashes)
        assertEquals(1, report.crashesPlaced)
        assertEquals(mapOf(CrashPlace.Reason.NO_INTERSECTION to 1), report.crashesUnplaced)
        assertEquals(1, report.crashesAttached)
        assertEquals(2, report.crime)
        assertEquals(1, report.crimeAttached)
        assertEquals(2, report.sectionsWithSummary)
        assertEquals("2026-01-16T12:10", report.newestCrash)
        assertEquals("2026-12-01T22:15", report.newestCrime)
    }

    @Test
    fun thingsLandOnTheRightSections() {
        val bySection = result.summaries.associateBy { it.sectionId }
        // 50 feet east of the corner is on Olympic east of Western.
        assertEquals(1, bySection.getValue("4044300").crashes.currentTotal)
        assertEquals(
            1,
            bySection.getValue("5890500").crime.getValue(CrimeKind.VEHICLE_THEFT).current[22],
        )
        assertEquals(setOf("4044400", "4044300", "5890400", "5890500"), result.onHighInjuryNetwork)
        assertEquals(listOf("5026939"), result.crashes.map { it.first.id })
        assertEquals(listOf("made-up-1"), result.crime.map { it.id })
    }
}
