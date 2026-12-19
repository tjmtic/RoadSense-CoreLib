package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.Geo
import com.abyxcz.roadsense.core.geo.LatLon

/**
 * The street sections, by street name, and where two streets meet. Names are the normalized ones
 * ([StreetName.normalize]). StreetsLA sections end at their cross streets and neighbouring sections
 * share their end points, so an intersection is found from the sections' ends, never guessed.
 */
class StreetIndex(sections: List<StreetSection>) {
    private val byStreet: Map<String, List<StreetSection>> = sections.groupBy { it.street }
    private val byStem: Map<String, List<String>> = byStreet.keys.groupBy { StreetName.stem(it) }

    /** Every section of [street], in no particular order. */
    fun sectionsOf(street: String): List<StreetSection> = byStreet[street].orEmpty()

    /**
     * Where [a] meets [b]: the closest pair of ends between [a]'s sections that name [b] as a cross
     * street and [b]'s sections that name [a], within 15 m. When [b] has no such section, the end
     * that two of [a]'s sections naming [b] share. Null when the inventory doesn't show them
     * meeting.
     */
    fun intersection(a: String, b: String): LatLon? {
        val aEnds = endsNaming(a, b)
        val bEnds = endsNaming(b, a)
        return closest(aEnds, bEnds, MEET_METERS) ?: closest(aEnds, aEnds, SHARED_METERS)
    }

    /**
     * Where [a] meets [b] as a crash report spells them: [intersection], or when that finds
     * nothing, the first pair of the inventory's streets with the same stems ([StreetName.stem])
     * that meets. LAPD crash 5232878's "WESTERN AV" and "OLYMPIC" find OLYMPIC BL.
     */
    fun meet(a: String, b: String): LatLon? =
        intersection(a, b)
            ?: spellings(a).firstNotNullOfOrNull { x ->
                spellings(b).firstNotNullOfOrNull { y -> intersection(x, y) }
            }

    private fun spellings(name: String): List<String> = byStem[StreetName.stem(name)].orEmpty()

    private fun endsNaming(street: String, cross: String): List<End> =
        sectionsOf(street)
            .filter { it.from == cross || it.to == cross }
            .flatMap { listOf(End(it.id, it.points.first()), End(it.id, it.points.last())) }

    /** The midpoint of the closest pair of ends from different sections, if within [maxMeters]. */
    private fun closest(xs: List<End>, ys: List<End>, maxMeters: Double): LatLon? {
        val pairs = xs.flatMap { x -> ys.filter { it.sectionId != x.sectionId }.map { x to it } }
        val best = pairs.minByOrNull { (x, y) -> Geo.distanceMeters(x.point, y.point) }
        val near = best?.takeIf { (x, y) -> Geo.distanceMeters(x.point, y.point) <= maxMeters }
        return near?.let { (x, y) ->
            LatLon((x.point.lat + y.point.lat) / 2, (x.point.lon + y.point.lon) / 2)
        }
    }

    private data class End(val sectionId: String, val point: LatLon)

    private companion object {
        const val MEET_METERS = 15.0
        const val SHARED_METERS = 1.0
    }
}
