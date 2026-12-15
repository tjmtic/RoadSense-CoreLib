package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.source.Source

/** What the job was asked to do: which sources, and where the map files go. */
data class JobArgs(val sources: List<Source>, val outDir: String)

private const val DEFAULT_OUT = "build/map-files"

/** Reads `--out <dir>` and any number of `--source <id>`; no `--source` means every source. */
fun parseArgs(args: List<String>): JobArgs {
    var outDir = DEFAULT_OUT
    val sources = mutableListOf<Source>()
    for (i in args.indices step 2) {
        val value = requireNotNull(args.getOrNull(i + 1)) { "${args[i]} needs a value" }
        when (args[i]) {
            "--out" -> outDir = value
            "--source" -> sources += requireNotNull(Source.byId(value)) { "unknown source $value" }
            else -> require(false) { "unknown option ${args[i]}" }
        }
    }
    return JobArgs(sources.ifEmpty { Source.entries }, outDir)
}
