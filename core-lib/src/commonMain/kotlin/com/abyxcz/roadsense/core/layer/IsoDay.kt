package com.abyxcz.roadsense.core.layer

/** Days since 1970-01-01 for an ISO date or date-time ("2026-11-28", "2026-11-28T16:30"). */
object IsoDay {
    private const val YEAR_END = 4
    private const val MONTH_END = 7
    private const val DAY_END = 10
    private const val MARCH = 3
    private const val MONTHS = 12
    private const val DAYS_PER_ERA = 146_097L
    private const val YEARS_PER_ERA = 400L
    private const val DAYS_PER_YEAR = 365L
    private const val LEAP_EVERY = 4L
    private const val CENTURY = 100L
    private const val MONTH_SPAN = 153L
    private const val FIVE_MONTHS = 5L
    private const val MONTH_OFFSET = 2L
    private const val EPOCH_SHIFT = 719_468L // 0000-03-01 to 1970-01-01

    /** Howard Hinnant's days_from_civil. Null when [iso] doesn't start with yyyy-mm-dd. */
    fun epochDay(iso: String): Long? {
        val ok = iso.length >= DAY_END && iso[YEAR_END] == '-' && iso[MONTH_END] == '-'
        val y = if (ok) iso.take(YEAR_END).toLongOrNull() else null
        val m = if (ok) iso.substring(YEAR_END + 1, MONTH_END).toLongOrNull() else null
        val d = if (ok) iso.substring(MONTH_END + 1, DAY_END).toLongOrNull() else null
        if (y == null || m == null || d == null) return null
        val year = if (m <= 2) y - 1 else y
        val era = year.floorDiv(YEARS_PER_ERA)
        val yoe = year - era * YEARS_PER_ERA
        val mp = (m + MONTHS - MARCH) % MONTHS
        val doy = (MONTH_SPAN * mp + MONTH_OFFSET) / FIVE_MONTHS + d - 1
        val doe = yoe * DAYS_PER_YEAR + yoe / LEAP_EVERY - yoe / CENTURY + doy
        return era * DAYS_PER_ERA + doe - EPOCH_SHIFT
    }

    /** The hour (0–23) of a date-time "2026-11-28T16:30"; null without one. */
    fun hour(isoDateTime: String): Int? =
        isoDateTime.substringAfter('T', "").take(2).toIntOrNull()?.takeIf { it in 0..LAST_HOUR }

    private const val LAST_HOUR = 23
}
