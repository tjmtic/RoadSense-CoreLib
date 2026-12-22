package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.crash.CcrsParser
import com.abyxcz.roadsense.core.crash.Crash
import com.abyxcz.roadsense.core.crash.CrashLocator
import com.abyxcz.roadsense.core.crash.CrashPlace
import com.abyxcz.roadsense.core.crime.CrimeIncident
import com.abyxcz.roadsense.core.crime.LapdOffenseParser
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.layer.HighInjuryNetwork
import com.abyxcz.roadsense.core.layer.SectionSummary
import com.abyxcz.roadsense.core.layer.Summaries
import com.abyxcz.roadsense.core.layer.Windows
import com.abyxcz.roadsense.core.street.SectionGrid
import com.abyxcz.roadsense.core.street.StreetIndex
import com.abyxcz.roadsense.core.street.StreetSection
import com.abyxcz.roadsense.core.street.StreetsLaParser

/** The raw pages downloaded from each source, as their services returned them. */
data class SourcePages(
    val streets: List<String>,
    val highInjuryNetwork: List<String>,
    val crashes: List<String>,
    val crime: List<String>,
)

/** What one run did, step by step, for the report and the stalled-source check. */
data class RunReport(
    val sections: Int,
    val sectionsOnHighInjuryNetwork: Int,
    val crashes: Int,
    val crashesPlaced: Int,
    val crashesUnplaced: Map<CrashPlace.Reason, Int>,
    val crashesAttached: Int,
    val crime: Int,
    val crimeAttached: Int,
    val sectionsWithSummary: Int,
    val newestCrash: String?,
    val newestCrime: String?,
)

/**
 * Everything the map files are written from: the sections, the ids of those on the High Injury
 * Network, the crashes and crime attached to a section (crashes with the point they were placed
 * at), and the per-section summaries.
 */
data class PipelineResult(
    val sections: List<StreetSection>,
    val onHighInjuryNetwork: Set<String>,
    val crashes: List<Pair<Crash, LatLon>>,
    val crime: List<CrimeIncident>,
    val summaries: List<SectionSummary>,
    val report: RunReport,
)

/**
 * Turns the downloaded pages into street sections, attached crashes and crime, and per-section
 * summaries. Pure: no network, no files. Duplicates across pages (same id) are counted once.
 */
object Pipeline {
    fun run(pages: SourcePages, windows: Windows): PipelineResult {
        val sections = pages.streets.flatMap { StreetsLaParser.parse(it) }.distinctBy { it.id }
        val grid = SectionGrid(sections)
        val network = pages.highInjuryNetwork.flatMap { HighInjuryNetwork.parse(it) }
        val onNetwork = HighInjuryNetwork.sectionsOn(sections, network)
        val crashes = pages.crashes.flatMap { CcrsParser.parse(it) }.distinctBy { it.id }
        val locator = CrashLocator(StreetIndex(sections))
        val places = crashes.map { it to locator.place(it) }
        val placed = places.mapNotNull { (crash, place) ->
            (place as? CrashPlace.Located)?.let { crash to it.point }
        }
        val crashesAttached = placed.mapNotNull { (crash, point) ->
            grid.nearest(point)?.let { Triple(it.id, crash, point) }
        }
        val crime = pages.crime.flatMap { LapdOffenseParser.parse(it) }.distinctBy { it.id }
        val crimeAttached = crime.mapNotNull { c -> grid.nearest(c.point)?.let { it.id to c } }
        val summaries =
            Summaries.build(windows, crashesAttached.map { it.first to it.second }, crimeAttached)
        val report =
            RunReport(
                sections = sections.size,
                sectionsOnHighInjuryNetwork = onNetwork.size,
                crashes = crashes.size,
                crashesPlaced = placed.size,
                crashesUnplaced =
                    places
                        .mapNotNull { (it.second as? CrashPlace.Unplaced)?.reason }
                        .groupingBy { it }
                        .eachCount(),
                crashesAttached = crashesAttached.size,
                crime = crime.size,
                crimeAttached = crimeAttached.size,
                sectionsWithSummary = summaries.size,
                newestCrash = crashes.maxOfOrNull { it.occurredAt },
                newestCrime = crime.maxOfOrNull { it.occurredAt },
            )
        return PipelineResult(
            sections = sections,
            onHighInjuryNetwork = onNetwork,
            crashes = crashesAttached.map { it.second to it.third },
            crime = crimeAttached.map { it.second },
            summaries = summaries,
            report = report,
        )
    }
}
