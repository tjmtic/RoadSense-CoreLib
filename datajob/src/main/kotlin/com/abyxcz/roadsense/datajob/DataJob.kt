package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.layer.Windows
import com.abyxcz.roadsense.core.source.Source
import com.abyxcz.roadsense.datajob.fetch.HttpGet
import com.abyxcz.roadsense.datajob.fetch.SourceQueries
import com.abyxcz.roadsense.datajob.fetch.fetchAll
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What a run did: the pipeline's report, each source's data date, the stale ones, the files. */
data class JobResult(
    val report: RunReport,
    val dataDates: Map<Source, String>,
    val stale: List<StaleSource>,
    val files: List<File>,
)

/**
 * One run of the data job: downloads every source, runs the pipeline, dates each source, checks for
 * stalled ones and writes the map files. Stale sources are reported, and the files still written:
 * the layers say how old they are.
 */
object DataJob {
    /** Los Angeles, where the data's days are counted. */
    val ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

    // The crash window (a year) and the same window a year earlier span three calendar years.
    private const val CRASH_YEARS = 3

    // The crime window (90 days) and the same window a year earlier.
    private const val CRIME_DAYS_BACK = 455L

    private const val DAY_LENGTH = 10

    fun run(http: HttpGet, today: LocalDate, outDir: File): JobResult {
        val day = today.toString()
        val years = (0 until CRASH_YEARS).map { today.year - it }
        val crashIds = SourceQueries.crashResourceIds(http.get(SourceQueries.CCRS_PACKAGE), years)
        val pages =
            SourcePages(
                streets = fetchAll(http, SourceQueries.streets()),
                highInjuryNetwork = fetchAll(http, SourceQueries.highInjuryNetwork()),
                crashes =
                    crashIds.toSortedMap().values.flatMap {
                        fetchAll(http, SourceQueries.crashes(it))
                    },
                crime =
                    fetchAll(
                        http,
                        SourceQueries.crime(today.minusDays(CRIME_DAYS_BACK).toString()),
                    ),
            )
        val windows = Windows(endDay = day)
        val result = Pipeline.run(pages, windows)
        val dataDates = buildMap {
            layerDay(http, SourceQueries.STREETS_LAYER)?.let { put(Source.STREETS, it) }
            layerDay(http, SourceQueries.HIN_LAYER)?.let { put(Source.HIGH_INJURY_NETWORK, it) }
            result.report.newestCrash?.let { put(Source.CRASHES, it.take(DAY_LENGTH)) }
            result.report.newestCrime?.let { put(Source.CRIME, it.take(DAY_LENGTH)) }
        }
        val stale = StaleSources.check(dataDates, day)
        val files =
            MapFiles.write(outDir, MapFiles.files(MapFiles.layers(result, windows), dataDates, day))
        return JobResult(result.report, dataDates, stale, files)
    }

    private fun layerDay(http: HttpGet, layer: String): String? =
        SourceQueries.layerDataEditedMs(http.get("$layer?f=json"))?.let {
            Instant.ofEpochMilli(it).atZone(ZONE).toLocalDate().toString()
        }
}
