package com.abyxcz.roadsense.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals

class ResamplerTest {
    private fun sample(timeNs: Long, x: Double, y: Double, z: Double) =
        MotionSample(timeNs, Sensor.ACCELERATION, x, y, z)

    // A jittered 100 Hz accelerometer stream, m/s², and the reference's resample of it:
    // turbref/signal.py resample(t_ns, values) -> grid 0, 10, 20, 30, 40, 50 ms.
    private val jittered =
        listOf(
            sample(0L, 0.0, 9.8, 0.1),
            sample(9_700_000L, 0.5, 9.6, -0.2),
            sample(20_400_000L, 1.2, 9.9, 0.0),
            sample(29_900_000L, 0.8, 10.4, 0.3),
            sample(41_000_000L, -0.4, 9.7, 0.1),
            sample(50_200_000L, 0.1, 9.81, -0.1),
        )

    private val expected =
        listOf(
            listOf(0.0, 9.8, 0.1),
            listOf(0.5196261682242991, 9.608411214953271, -0.19439252336448598),
            listOf(1.1738317757009344, 9.888785046728973, -0.007476635514018698),
            listOf(0.7891891891891892, 10.393693693693693, 0.2981981981981982),
            listOf(-0.291891891891892, 9.763063063063063, 0.118018018018018),
            listOf(0.08913043478260868, 9.807608695652174, -0.09565217391304348),
        )

    private fun run(samples: List<MotionSample>): List<MotionSample> {
        val out = mutableListOf<MotionSample>()
        val resampler = Resampler({ out += it })
        samples.forEach(resampler::add)
        return out
    }

    @Test
    fun matchesTheReference() {
        val out = run(jittered)
        assertEquals((0L..50_000_000L step 10_000_000L).toList(), out.map { it.timeNs })
        out.zip(expected).forEach { (got, want) ->
            assertEquals(want[0], got.x, 1e-12)
            assertEquals(want[1], got.y, 1e-12)
            assertEquals(want[2], got.z, 1e-12)
            assertEquals(Sensor.ACCELERATION, got.sensor)
        }
    }

    @Test
    fun aStreamStartingOffTheGridStartsAtTheNextGridTime() {
        val out = run(listOf(sample(3_000_000L, 0.0, 0.0, 0.0), sample(13_000_000L, 1.0, 2.0, 3.0)))
        assertEquals(listOf(10_000_000L), out.map { it.timeNs })
        assertEquals(0.7, out.single().x, 1e-12)
    }

    @Test
    fun repeatsAreDroppedAndGapsAreNotFilled() {
        val out =
            run(
                listOf(
                    sample(0L, 0.0, 0.0, 0.0),
                    sample(0L, 5.0, 5.0, 5.0), // repeated timestamp: dropped
                    sample(10_000_000L, 1.0, 1.0, 1.0),
                    sample(500_000_000L, 9.0, 9.0, 9.0), // 0.49 s later: a gap
                    sample(510_000_000L, 8.0, 8.0, 8.0),
                )
            )
        assertEquals(listOf(0L, 10_000_000L, 500_000_000L, 510_000_000L), out.map { it.timeNs })
        assertEquals(listOf(0.0, 1.0, 9.0, 8.0), out.map { it.x })
    }
}
