package com.abyxcz.roadsense.datajob

fun main(args: Array<String>) {
    val job = parseArgs(args.toList())
    println("RoadSense data job: ${job.sources.joinToString { it.id }} -> ${job.outDir}")
}
