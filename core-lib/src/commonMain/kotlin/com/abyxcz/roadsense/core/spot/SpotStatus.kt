package com.abyxcz.roadsense.core.spot

/** Whether a spot is still there. */
enum class SpotStatus {
    ACTIVE,

    /** Missed on the last 4 passes after being hit on most: maybe repaired. */
    MAYBE_FIXED,

    /** Missed on the last 8: hidden, kept in history. */
    RETIRED;

    companion object {
        private const val MAYBE_FIXED_RATE = 0.6
        private const val MAYBE_FIXED_MISSES = 4
        private const val RETIRE_MISSES = 8

        /**
         * The status after [hits], one per pass, oldest first: true where the pass hit the spot.
         * The misses at the end are judged against the hit rate before them, so they don't dilute
         * it. A spot hit on under 60% of passes is lane-specific, and its misses prove nothing.
         * Matches the Python reference's `change_status` (`turbref/hotspots.py`).
         */
        fun of(hits: List<Boolean>): SpotStatus {
            val misses = hits.takeLastWhile { !it }.size
            val before = hits.dropLast(misses)
            val rate = if (before.isEmpty()) 0.0 else before.count { it }.toDouble() / before.size
            return when {
                rate < MAYBE_FIXED_RATE -> ACTIVE
                misses >= RETIRE_MISSES -> RETIRED
                misses >= MAYBE_FIXED_MISSES -> MAYBE_FIXED
                else -> ACTIVE
            }
        }
    }
}
