package com.abyxcz.roadsense.core.street

import com.abyxcz.roadsense.core.geo.Geo
import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.geo.Segment
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor

/**
 * Street sections in a grid of [CELL_DEGREES] cells, to find the section a point belongs to. A
 * crash or crime point is attached to the nearest section within a distance (30 m by default:
 * hundred-block points are only good to about a block).
 */
class SectionGrid(sections: List<StreetSection>) {
    private val cells: Map<Cell, List<StreetSection>> =
        sections
            .flatMap { section -> cellsCovering(section.points, 0.0).map { it to section } }
            .groupBy({ it.first }, { it.second })

    /** The nearest section within [maxMeters] of [point]; on a tie, the lowest section id. */
    fun nearest(point: LatLon, maxMeters: Double = ATTACH_METERS): StreetSection? =
        cellsCovering(listOf(point), maxMeters)
            .flatMap { cells[it].orEmpty() }
            .distinct()
            .map { it to distanceMeters(point, it) }
            .filter { it.second <= maxMeters }
            .minWithOrNull(compareBy({ it.second }, { it.first.id }))
            ?.first

    private fun distanceMeters(point: LatLon, section: StreetSection): Double =
        section.points.zipWithNext { a, b -> Segment.distanceMeters(point, a, b) }.min()

    /** Every cell the points' bounding box touches, grown by [marginMeters] on each side. */
    private fun cellsCovering(points: List<LatLon>, marginMeters: Double): List<Cell> {
        val latMargin = marginMeters / METERS_PER_DEGREE
        val lonMargin = latMargin / cos(points.first().lat * PI / DEGREES_HALF_TURN)
        val rows =
            index(points.minOf { it.lat } - latMargin)..index(points.maxOf { it.lat } + latMargin)
        val cols =
            index(points.minOf { it.lon } - lonMargin)..index(points.maxOf { it.lon } + lonMargin)
        return rows.flatMap { row -> cols.map { col -> Cell(row, col) } }
    }

    private fun index(degrees: Double): Int = floor(degrees / CELL_DEGREES).toInt()

    private data class Cell(val row: Int, val col: Int)

    companion object {
        /** About 111 m north-south and 92 m east-west in Los Angeles. */
        const val CELL_DEGREES = 0.001
        const val ATTACH_METERS = 30.0
        private const val DEGREES_HALF_TURN = 180.0
        private const val METERS_PER_DEGREE = Geo.EARTH_RADIUS_M * PI / DEGREES_HALF_TURN
    }
}
