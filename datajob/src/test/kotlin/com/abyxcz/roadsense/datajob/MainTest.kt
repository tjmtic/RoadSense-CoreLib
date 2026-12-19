package com.abyxcz.roadsense.datajob

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MainTest {
    @Test
    fun theOutputDirectoryHasADefault() {
        assertEquals(JobArgs("build/map-files"), parseArgs(emptyList()))
    }

    @Test
    fun theOutputDirectoryIsRead() {
        assertEquals(JobArgs("/tmp/x"), parseArgs(listOf("--out", "/tmp/x")))
    }

    @Test
    fun unknownInputIsRefused() {
        assertFailsWith<IllegalArgumentException> { parseArgs(listOf("--source", "ccrs")) }
        assertFailsWith<IllegalArgumentException> { parseArgs(listOf("--out")) }
        assertFailsWith<IllegalArgumentException> { parseArgs(listOf("--fast", "1")) }
    }
}
