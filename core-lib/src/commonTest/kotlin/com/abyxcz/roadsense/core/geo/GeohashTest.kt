package com.abyxcz.roadsense.core.geo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GeohashTest {
    @Test
    fun encodesLikeTheReference() {
        // turbref/geo.py geohash_encode(lat, lon, 8).
        assertEquals("u4pruydq", Geohash.encode(57.64911, 10.40744))
        assertEquals("9q5cu29s", Geohash.encode(34.0611, -118.2875)) // Wilshire Blvd
        assertEquals("9q5ctr18", Geohash.encode(34.05223, -118.24368)) // City Hall
        assertEquals("9qh16ve0", Geohash.encode(34.0, -118.0))
        assertEquals("r3gx2f77", Geohash.encode(-33.8688, 151.2093))
        assertEquals("9q5c", Geohash.encode(34.0611, -118.2875, precision = 4))
    }

    @Test
    fun boundsMatchTheReferenceAndHaveTheCellSize() {
        // turbref/geo.py geohash_bounds("9q5cu29s").
        val b = Geohash.bounds("9q5cu29s")
        assertEquals(34.06105041503906, b.latLo, 1e-12)
        assertEquals(34.061222076416016, b.latHi, 1e-12)
        assertEquals(-118.28773498535156, b.lonLo, 1e-12)
        assertEquals(-118.28739166259766, b.lonHi, 1e-12)
        assertEquals(360.0 / (1 shl 20), b.lonHi - b.lonLo, 1e-12)
        assertEquals(180.0 / (1 shl 20), b.latHi - b.latLo, 1e-12)
        assertTrue(b.latLo <= 34.0611 && 34.0611 < b.latHi)
        assertTrue(b.lonLo <= -118.2875 && -118.2875 < b.lonHi)
        assertEquals("9q5cu29s", Geohash.encode(b.center.lat, b.center.lon))
    }

    @Test
    fun aBadCharacterIsRefused() {
        assertFailsWith<IllegalArgumentException> { Geohash.bounds("9q5a") }
    }
}
