package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.datajob.fetch.JdkHttpGet
import java.io.File
import java.time.LocalDate
import kotlin.system.exitProcess

/** Exit status when the files were written but a source has stalled, so a scheduler notices. */
private const val STALE_EXIT = 2

fun main(args: Array<String>) {
    val job = parseArgs(args.toList())
    val result = DataJob.run(JdkHttpGet(), LocalDate.now(DataJob.ZONE), File(job.outDir))
    println("RoadSense data job -> ${job.outDir}")
    println(result.report)
    result.dataDates.forEach { (source, day) -> println("${source.id}: data to $day") }
    result.files.forEach { println("wrote ${it.path} (${it.length()} bytes)") }
    result.stale.forEach {
        println(
            "STALE ${it.source.id}: newest ${it.dataDate}, ${it.ageDays} days (allowed ${it.allowedDays})"
        )
    }
    if (result.stale.isNotEmpty()) exitProcess(STALE_EXIT)
}
