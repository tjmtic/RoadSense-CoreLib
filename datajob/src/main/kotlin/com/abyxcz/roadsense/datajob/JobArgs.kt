package com.abyxcz.roadsense.datajob

/** What the job was asked to do: where the map files go. */
data class JobArgs(val outDir: String)

private const val DEFAULT_OUT = "build/map-files"

/**
 * Reads `--out <dir>`. Every run downloads every source: each layer is stamped with all of its
 * sources' dates, so a partial run could not write them.
 */
fun parseArgs(args: List<String>): JobArgs {
    var outDir = DEFAULT_OUT
    for (i in args.indices step 2) {
        val value = requireNotNull(args.getOrNull(i + 1)) { "${args[i]} needs a value" }
        require(args[i] == "--out") { "unknown option ${args[i]}" }
        outDir = value
    }
    return JobArgs(outDir)
}
