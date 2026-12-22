package com.abyxcz.roadsense.core.spot

import kotlin.test.Test
import kotlin.test.assertEquals

class SpotStatusTest {
    private val hit = true
    private val miss = false

    @Test
    fun rulesMatchTheReference() {
        // turbref tests/test_core.py test_change_status_rules.
        assertEquals(SpotStatus.ACTIVE, SpotStatus.of(List(10) { hit }))
        assertEquals(SpotStatus.ACTIVE, SpotStatus.of(List(10) { hit } + List(3) { miss }))
        assertEquals(SpotStatus.MAYBE_FIXED, SpotStatus.of(List(10) { hit } + List(4) { miss }))
        assertEquals(SpotStatus.RETIRED, SpotStatus.of(List(10) { hit } + List(8) { miss }))
        assertEquals(SpotStatus.ACTIVE, SpotStatus.of(List(10) { hit } + List(4) { miss } + hit))
        val laneSpecific = listOf(hit, miss, miss, hit, miss, miss, hit, miss, miss, miss)
        assertEquals(SpotStatus.ACTIVE, SpotStatus.of(laneSpecific + List(8) { miss }))
    }

    @Test
    fun noHitsYetIsActive() {
        assertEquals(SpotStatus.ACTIVE, SpotStatus.of(emptyList()))
        assertEquals(SpotStatus.ACTIVE, SpotStatus.of(List(9) { miss }))
    }
}
