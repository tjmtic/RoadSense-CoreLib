package com.abyxcz.roadsense.core.source

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SourceTest {
    @Test
    fun idsAreUniqueAndFindTheirSource() {
        assertEquals(Source.entries.size, Source.entries.map { it.id }.toSet().size)
        Source.entries.forEach { assertEquals(it, Source.byId(it.id)) }
        assertNull(Source.byId("unknown"))
    }

    @Test
    fun everySourceLinksToItsPublisher() {
        Source.entries.forEach { assertEquals(true, it.url.startsWith("https://"), it.id) }
    }
}
