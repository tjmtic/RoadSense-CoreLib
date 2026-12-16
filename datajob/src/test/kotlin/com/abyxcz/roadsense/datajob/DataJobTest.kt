package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.source.Source
import com.abyxcz.roadsense.datajob.fetch.HttpGet
import java.io.IOException
import java.time.LocalDate
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

class DataJobTest {
    // The pipeline test's pages (pipeline-fixture.json), served the way each service pages them.
    private val fixture =
        Json.parseToJsonElement(
                requireNotNull(javaClass.getResource("/pipeline-fixture.json")).readText()
            )
            .jsonObject

    private val requested = mutableListOf<String>()

    private val http = HttpGet { url ->
        requested += url
        when {
            url.endsWith("?f=json") && "StreetsLA" in url -> edited(1795125804979)
            url.endsWith("?f=json") -> edited(1767829007212)
            "package_show" in url -> PACKAGE
            "resource_id=r2026" in url -> fixture.getValue("crashes").jsonArray[0].toString()
            "datastore_search" in url -> """{"success":true,"result":{"records":[]}}"""
            "StreetsLA" in url -> fixture.getValue("streets").toString()
            "High_Injury" in url -> fixture.getValue("highInjuryNetwork").toString()
            "k7nn-b2ep" in url -> fixture.getValue("crime").toString()
            else -> throw IOException("unexpected $url")
        }
    }

    @Test
    fun aRunDatesEverySourceFlagsTheStalledOneAndWritesTheFiles() {
        val dir = createTempDirectory("data-job").toFile()
        val result = DataJob.run(http, LocalDate.parse("2026-12-15"), dir)
        assertEquals(
            mapOf(
                Source.STREETS to "2026-11-19",
                Source.HIGH_INJURY_NETWORK to "2026-01-07",
                Source.CRASHES to "2026-01-16",
                Source.CRIME to "2026-12-01",
            ),
            result.dataDates,
        )
        // The fixture's newest crash is from January: as of December the crash feed looks stalled.
        assertEquals(listOf(Source.CRASHES), result.stale.map { it.source })
        assertEquals(5, result.files.size)
        assertEquals(1, result.report.crashesAttached)
        // Three yearly crash resources (2024–2026), and crime from 455 days back.
        assertEquals(3, requested.count { "datastore_search" in it })
        assertEquals(true, requested.any { "2025-09-16" in it }, requested.toString())
        dir.deleteRecursively()
    }

    private fun edited(ms: Long) = """{"editingInfo":{"dataLastEditDate":$ms}}"""

    private companion object {
        val PACKAGE =
            """
            {"result":{"resources":[
              {"name":"Crashes_2024","id":"r2024"},{"name":"Crashes_2025","id":"r2025"},
              {"name":"Crashes_2026","id":"r2026"},{"name":"Parties_2026","id":"p2026"}]}}
            """
                .trimIndent()
    }
}
