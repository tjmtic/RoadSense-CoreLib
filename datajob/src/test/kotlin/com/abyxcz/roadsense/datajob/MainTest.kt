package com.abyxcz.roadsense.datajob

import com.abyxcz.roadsense.core.source.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MainTest {
    @Test
    fun noSourceMeansEverySource() {
        assertEquals(JobArgs(Source.entries, "build/map-files"), parseArgs(emptyList()))
    }

    @Test
    fun sourcesAndOutputAreRead() {
        val job = parseArgs(listOf("--source", "ccrs", "--out", "/tmp/x"))
        assertEquals(JobArgs(listOf(Source.CRASHES), "/tmp/x"), job)
    }

    @Test
    fun unknownInputIsRefused() {
        assertFailsWith<IllegalArgumentException> { parseArgs(listOf("--source", "nope")) }
        assertFailsWith<IllegalArgumentException> { parseArgs(listOf("--out")) }
        assertFailsWith<IllegalArgumentException> { parseArgs(listOf("--fast", "1")) }
    }
}
