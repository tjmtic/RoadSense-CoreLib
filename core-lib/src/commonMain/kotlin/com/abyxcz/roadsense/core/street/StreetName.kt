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

    private val SUFFIX_FORMS = SUFFIXES.values.toSet()

    private val DIRECTIONS = setOf("N", "S", "E", "W", "NORTH", "SOUTH", "EAST", "WEST")

    /** Words crash reports shorten or add that the inventory doesn't: "LAUREL CYN BL", "MLK BL". */
    private val WORDS =
        mapOf(
            "CYN" to "CANYON",
            "MLK" to "MARTIN LUTHER KING",
            "PCH" to "PACIFIC COAST",
            "JR" to "",
        )

    /** "1ST", "2ND", "3RD", "4TH" ... by the last digit; 11, 12 and 13 take "TH". */
    private val ORDINALS = listOf("TH", "ST", "ND", "RD")
    private const val TEN = 10
    private const val FIRST_TEEN = 11
    private const val LAST_TEEN = 13

    /** "Western Ave." -> "WESTERN AV"; "" or punctuation only -> "". */
    fun normalize(raw: String): String {
        val words = raw.uppercase().split(NOT_LETTER_OR_DIGIT).filter { it.isNotEmpty() }
        if (words.isEmpty()) return ""
        val last = SUFFIXES[words.last()] ?: words.last()
        return (words.dropLast(1) + last).joinToString(" ")
    }

    /**
     * A street's name without what crash reports add, drop or spell differently, so the spellings
     * of one street share it: "7220 S BROADWAY" and "BROADWAY" -> "BROADWAY"; "MANCHESTER" and
     * "MANCHESTER AV" -> "MANCHESTER"; "105 ST" -> "105TH". A house number before two or more
     * words, a leading direction, the suffix and "JR" are dropped. Different streets may share a
     * stem.
     */
    fun stem(raw: String): String {
        var words =
            normalize(raw)
                .split(" ")
                .flatMap { (WORDS[it] ?: it).split(" ") }
                .filter { it.isNotEmpty() }
        if (words.size > 2 && words.first().all { it.isDigit() }) words = words.drop(1)
        if (words.size > 1 && words.first() in DIRECTIONS) words = words.drop(1)
        if (words.size > 1 && words.last() in SUFFIX_FORMS) words = words.dropLast(1)
        return words.joinToString(" ") { if (it.all { c -> c.isDigit() }) ordinal(it) else it }
    }

    /** Reads only the last two digits, so a long run of digits in a report can't overflow. */
    private fun ordinal(number: String): String {
        val n = number.takeLast(2).toInt()
        val teen = n in FIRST_TEEN..LAST_TEEN
        return number + if (teen) ORDINALS[0] else ORDINALS.getOrElse(n % TEN) { ORDINALS[0] }
    }
}
