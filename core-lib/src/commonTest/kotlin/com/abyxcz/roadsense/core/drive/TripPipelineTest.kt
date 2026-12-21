package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class TripPipelineTest {
    private class MemoryStore : DriveStore {
        val windows = mutableListOf<Window>()
        val events = mutableListOf<Event>()
        val snippets = mutableListOf<ByteArray>()

        override fun saveWindow(window: Window) {
            windows += window
        }

        override fun saveEvent(event: Event, snippet: ByteArray) {
            events += event
            snippets += snippet
        }

        override fun windows(sinceMs: Long) = windows.filter { it.tStartMs >= sinceMs }

        override fun events(sinceMs: Long) = events.filter { it.tMs >= sinceMs }

        override fun deleteAll() = windows.clear()
    }

    private data class Row(
        val startMs: Long,
        val durationMs: Int,
        val rms: Float,
        val peak: Float,
        val quality: Int,
        val cell: String,
    )

    private val epoch = 1_797_699_600_000L
    private val store = MemoryStore()
    private val pipeline = TripPipeline(TripLabel("s1", "t1", VehicleType.CAR), store)

    // 40 s east at 12.6 m/s on textured road with four bumps, the phone tipped 30 degrees. It is
    // picked up at 30 s, during the third bump.
    private val bumps = listOf(5.0 to 8.0, 17.3 to 6.0, 30.6 to 9.0, 38.0 to 5.0)

    private fun road(t: Double): Double =
        0.4 * sin(2 * PI * 9 * t) +
            0.2 * sin(2 * PI * 23 * t) +
            bumps.sumOf { (at, size) ->
                val d = (t - at) / 0.06
                size * exp(-d * d) * cos(2 * PI * 6 * (t - at))
            }

    private fun motion(i: Int) {
        val t = i / 100.0
        val up = Vec3(0.0, sin(PI / 6), cos(PI / 6))
        val grav = up * CoreConvention.STANDARD_GRAVITY
        val acc = up * (CoreConvention.STANDARD_GRAVITY + road(t))
        val tilt = if (i in 3000 until 3050) 40.0 * PI / 180.0 else 0.0
        val timeNs = i * 10_000_000L
        pipeline.onMotion(MotionSample(timeNs, Sensor.ACCELERATION, acc.x, acc.y, acc.z))
        pipeline.onMotion(MotionSample(timeNs, Sensor.GRAVITY, grav.x, grav.y, grav.z))
        pipeline.onMotion(MotionSample(timeNs, Sensor.ROTATION, tilt, 0.0, 0.0))
    }

    private fun fix(s: Int) =
        pipeline.onFix(
            LocationFix(
                timeNs = s * 1_000_000_000L,
                epochMs = epoch + s * 1_000L,
                lat = 34.05,
                lon = -118.25 + s * 1.25e-4,
                speedMps = 12.6,
                courseDeg = 90.0,
                accuracyM = 4.0,
            )
        )

    /** Moments [from] until [until], with the fix of each whole second arriving on time. */
    private fun drive(from: Int, until: Int) {
        for (i in from until until) {
            if (i % 100 == 0) fix(i / 100)
            motion(i)
        }
    }

    // turbref/signal.py process_trip over the same trip.
    private val reference =
        listOf(
            Row(0L, 1_990, 0.31540033f, 0.60962025f, 0, "9q5ctnt5"),
            Row(1_990L, 1_980, 0.31620748f, 0.59264649f, 0, "9q5ctnt5"),
            Row(3_970L, 1_990, 1.15531830f, 6.92885976f, 0, "9q5ctnt7"),
            Row(5_960L, 1_980, 0.31673511f, 0.59267116f, 0, "9q5ctnte"),
            Row(7_940L, 1_990, 0.31594155f, 0.59264607f, 0, "9q5ctntg"),
            Row(9_930L, 1_980, 0.31459210f, 0.59264555f, 0, "9q5ctntg"),
            Row(11_910L, 1_980, 0.31763860f, 0.59264555f, 0, "9q5ctnw5"),
            Row(13_890L, 1_990, 0.31697226f, 0.59264555f, 0, "9q5ctnw7"),
            Row(15_880L, 1_980, 0.84085588f, 4.63911990f, 0, "9q5ctnwe"),
            Row(17_860L, 1_990, 0.31648423f, 0.64610884f, 0, "9q5ctnwe"),
            Row(19_850L, 1_980, 0.31766482f, 0.59265329f, 0, "9q5ctnwg"),
            Row(21_830L, 1_980, 0.31738645f, 0.59264555f, 0, "9q5ctnx5"),
            Row(23_810L, 1_990, 0.31498353f, 0.59264555f, 0, "9q5ctnx5"),
            Row(25_800L, 1_980, 0.31595814f, 0.59264555f, 0, "9q5ctnx7"),
            Row(27_780L, 1_990, 0.31624664f, 0.59264555f, 4, "9q5ctnxe"),
            Row(29_770L, 1_980, 1.32411132f, 7.82833005f, 4, "9q5ctnxg"),
            Row(31_750L, 1_990, 0.31613634f, 0.59976799f, 4, "9q5ctnxg"),
            Row(33_740L, 1_980, 0.31636387f, 0.59264561f, 0, "9q5ctq85"),
            Row(35_720L, 1_980, 0.31482160f, 0.59264555f, 0, "9q5ctq87"),
            Row(37_700L, 1_990, 0.76313973f, 4.35726135f, 0, "9q5ctq87"),
        )

    @Test
    fun matchesTheReference() {
        drive(0, 4001)
        pipeline.finish()
        assertEquals(
            reference.map { listOf(it.startMs + epoch, it.durationMs, it.quality, it.cell) },
            store.windows.map { listOf(it.tStartMs, it.durationMs, it.quality, it.cell) },
        )
        reference.zip(store.windows).forEach { (want, got) ->
            assertEquals(want.rms, got.rmsVert, 1e-5f)
            assertEquals(want.peak, got.peakVert, 1e-5f)
        }
        assertEquals(List(20) { "t1-w$it" }, store.windows.map { it.id })

        // The third bump came while the phone was handled, so it is not an event.
        assertEquals(listOf(5_000L, 17_300L, 38_000L), store.events.map { it.tMs - epoch })
        assertEquals(listOf(40, 50, 50), store.events.map { it.durationMs })
        assertEquals(listOf("9q5ctnt7", "9q5ctnwe", "9q5ctq87"), store.events.map { it.cell })
        assertEquals(listOf("t1-w2", "t1-w8", "t1-w19"), store.events.map { it.windowId })
        assertEquals(6.92885976f, store.events.first().peakVert, 1e-5f)
        assertEquals(List(3) { 200 * 6 * 4 }, store.snippets.map { it.size })
    }

    @Test
    fun aMotionGapStartsAgainAndKeepsNumbering() {
        drive(0, 1000)
        for (s in 10 until 20) fix(s)
        drive(2000, 3000)
        fix(30)
        pipeline.finish()
        val starts = store.windows.map { it.tStartMs - epoch }
        assertEquals(listOf(0L, 1_990L, 3_970L, 5_960L, 7_940L), starts.take(5))
        assertEquals(20_000L, starts[5])
        assertEquals(store.windows.indices.map { "t1-w$it" }, store.windows.map { it.id })
    }

    @Test
    fun withoutAFixNothingIsStored() {
        repeat(7_000, ::motion)
        pipeline.finish()
        assertEquals(emptyList(), store.windows)
        assertEquals(emptyList(), store.events)
    }

    @Test
    fun snippetsAreLittleEndianFloats() {
        val moment = Moment(0L, Vec3(1.0, 0.0, 0.0), Vec3(0.0, 0.0, -2.0), Vec3(0.0, 0.0, 9.8))
        val bytes = Snippet.encode(listOf(moment)).map { it.toInt() and 0xFF }
        assertEquals(listOf(0, 0, 0x80, 0x3F), bytes.take(4)) // 1.0f
        assertEquals(listOf(0, 0, 0, 0xC0), bytes.takeLast(4)) // -2.0f
    }
}
