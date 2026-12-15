package com.abyxcz.roadsense.core.street

/**
 * One spelling for a street name, so a crash report's "WESTERN AVE." finds StreetsLA's "WESTERN
 * AV". Upper case, punctuation dropped, spaces collapsed, and the last word written the way the
 * StreetsLA inventory writes it. Typos are not corrected here.
 */
object StreetName {
    /** Long and short forms seen in crash reports, mapped to StreetsLA's two-letter suffixes. */
    private val SUFFIXES =
        mapOf(
            "AVE" to "AV",
            "AVENUE" to "AV",
            "BLVD" to "BL",
            "BOULEVARD" to "BL",
            "STREET" to "ST",
            "DRIVE" to "DR",
            "PLACE" to "PL",
            "ROAD" to "RD",
            "COURT" to "CT",
            "WAY" to "WY",
            "LANE" to "LN",
            "TERRACE" to "TE",
            "TER" to "TE",
            "CIRCLE" to "CI",
            "CIR" to "CI",
            "TRAIL" to "TL",
            "TRL" to "TL",
            "HIGHWAY" to "HY",
            "HWY" to "HY",
            "PARKWAY" to "PY",
            "PKWY" to "PY",
            "PARK" to "PK",
            "PLAZA" to "PZ",
            "PLZ" to "PZ",
        )

    private val NOT_LETTER_OR_DIGIT = Regex("[^A-Z0-9]+")

    /** "Western Ave." -> "WESTERN AV"; "" or punctuation only -> "". */
    fun normalize(raw: String): String {
        val words = raw.uppercase().split(NOT_LETTER_OR_DIGIT).filter { it.isNotEmpty() }
        if (words.isEmpty()) return ""
        val last = SUFFIXES[words.last()] ?: words.last()
        return (words.dropLast(1) + last).joinToString(" ")
    }
}
