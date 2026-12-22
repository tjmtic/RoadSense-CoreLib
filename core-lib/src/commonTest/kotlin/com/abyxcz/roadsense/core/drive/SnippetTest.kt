package com.abyxcz.roadsense.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals

class SnippetTest {
    @Test
    fun snippetsAreLittleEndianFloats() {
        val moment = Moment(0L, Vec3(1.0, 0.0, 0.0), Vec3(0.0, 0.0, -2.0), Vec3(0.0, 0.0, 9.8))
        val bytes = Snippet.encode(listOf(moment)).map { it.toInt() and 0xFF }
        assertEquals(24, bytes.size)
        assertEquals(listOf(0, 0, 0x80, 0x3F), bytes.take(4)) // 1.0f
        assertEquals(listOf(0, 0, 0, 0xC0), bytes.takeLast(4)) // -2.0f
    }
}
