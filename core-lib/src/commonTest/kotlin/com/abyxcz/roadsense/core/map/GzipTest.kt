package com.abyxcz.roadsense.core.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GzipTest {
    // The opening of a map file, gzipped (Python's gzip, mtime 0): 63 bytes for 44 of JSON.
    private val gzipped =
        byteArrayOf(
            31,
            -117,
            8,
            0,
            0,
            0,
            0,
            0,
            2,
            19,
            -85,
            86,
            -54,
            73,
            -84,
            76,
            45,
            82,
            -78,
            82,
            74,
            46,
            -54,
            -52,
            77,
            85,
            -46,
            81,
            74,
            79,
            -51,
            75,
            45,
            74,
            44,
            73,
            77,
            -15,
            -49,
            3,
            -118,
            26,
            25,
            24,
            -103,
            -23,
            26,
            26,
            -23,
            26,
            -102,
            42,
            -43,
            2,
            0,
            -2,
            66,
            114,
            -122,
            44,
            0,
            0,
            0,
        )

    @Test
    fun aGzipStreamGivesBackItsBytes() {
        assertEquals(
            """{"layer":"crime","generatedOn":"2026-12-15"}""",
            gunzip(gzipped).decodeToString(),
        )
    }

    @Test
    fun bytesThatAreNotOneCompleteGzipStreamAreRefused() {
        assertFailsWith<IllegalArgumentException> {
            gunzip("""{"layer":"crime"}""".encodeToByteArray())
        }
        assertFailsWith<IllegalArgumentException> { gunzip(gzipped.copyOf(30)) }
        assertFailsWith<IllegalArgumentException> { gunzip(ByteArray(0)) }
    }
}
