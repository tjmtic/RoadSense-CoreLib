package com.abyxcz.roadsense.core.geo

import kotlin.test.Test
import kotlin.test.assertEquals

class HeadingTest {
    @Test
    fun bucketsMatchTheReference() {
        // turbref tests/test_core.py test_heading_buckets, plus angles past a full turn.
        val cases =
            mapOf(
                0.0 to 0,
                22.49 to 0,
                22.5 to 1,
                90.0 to 2,
                180.0 to 4,
                268.5 to 6,
                337.4 to 7,
                337.5 to 0,
                359.9 to 0,
                -10.0 to 0,
                -100.0 to 6,
                720.0 to 0,
            )
        cases.forEach { (deg, bucket) -> assertEquals(bucket, Heading.bucket(deg), "heading $deg") }
    }
}
