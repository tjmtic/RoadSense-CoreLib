package com.abyxcz.roadsense.core.spot

import com.abyxcz.roadsense.core.drive.Event
import com.abyxcz.roadsense.core.geo.Heading
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.LocalFrame
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Groups spikes from different trips that are the same spot in the road. Matches the Python
 * reference (`turbref/hotspots.py`).
 */
object SpotClusters {
    /** Two spikes this close (metres) and heading the same way are one spot. */
    const val LINK_M = 12.0

    private const val CORE_MIN_M = 10.0
    private const val CORE_MEDIANS = 2.5
    private const val CORE_MIN_EVENTS = 3

    /**
     * Single linkage: a spike joins a group when it is within [LINK_M] of any member and in the
     * same or an adjacent heading bucket. Groups come in order of their first spike; spikes keep
     * their order.
     */
    fun groups(events: List<Event>, frame: LocalFrame): List<List<Event>> {
        val at = events.map { frame.toEastNorth(LatLon(it.lat, it.lon)) }
        val parent = IntArray(events.size) { it }
        fun root(i: Int): Int {
            var r = i
            while (parent[r] != r) r = parent[r]
            return r
        }
        for (i in events.indices) {
            for (j in i + 1 until events.size) {
                val sameWay = bucketDistance(events[i].headingBucket, events[j].headingBucket) <= 1
                val near = hypot(at[i].east - at[j].east, at[i].north - at[j].north) <= LINK_M
                if (sameWay && near) parent[root(j)] = root(i)
            }
        }
        return events.indices.groupBy(::root).values.map { group -> group.map { events[it] } }
    }

    /**
     * The spikes that make a spot's centre, hits and status: within max(10 m, 2.5 × the median
     * distance) of the members' coordinate-wise median. A random spike chained in at the edge of a
     * group does not move it.
     */
    fun core(group: List<Event>, frame: LocalFrame): List<Event> {
        if (group.size < CORE_MIN_EVENTS) return group
        val at = group.map { frame.toEastNorth(LatLon(it.lat, it.lon)) }
        val east = median(at.map { it.east })
        val north = median(at.map { it.north })
        val distance = at.map { hypot(it.east - east, it.north - north) }
        val limit = max(CORE_MIN_M, CORE_MEDIANS * median(distance))
        return group.filterIndexed { i, _ -> distance[i] <= limit }
    }

    /** Steps between two heading buckets the short way round: 0 to 4. */
    fun bucketDistance(a: Int, b: Int): Int {
        val d = abs(a - b) % Heading.BUCKETS
        return minOf(d, Heading.BUCKETS - d)
    }

    internal fun median(values: List<Double>): Double {
        val s = values.sorted()
        val n = s.size
        return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2.0
    }
}
