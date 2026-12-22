package com.abyxcz.roadsense.core.drive

/**
 * One unbroken run of 100 Hz moments: filters them, cuts them into windows, finds spikes, and
 * writes both to the [log]. A moment is settled two seconds late, when [MotionGates] knows whether
 * the phone was handled; its spike and its window's end are known by then.
 */
internal class TripSegment(private val log: TripLog) {
    private class Waiting(val moment: Moment, val sample: DriveSample)

    private val highPass = DriveFilters.highPass()
    private val bands = DriveFilters.bands()
    private val stretches = ArrayDeque<Stretch>()
    private val spikes = ArrayDeque<Spike>()
    private val windower = DistanceWindower { stretches += it }
    private val detector = SpikeDetector({ spikes += it })
    private val gates = MotionGates(::settle)

    private val waiting = ArrayDeque<Waiting>()
    private val window = mutableListOf<DriveSample>()
    private val before = ArrayDeque<Moment>()
    private var windowStartNs = 0L
    private var settled = 0L

    fun add(moment: Moment, point: TrackPoint) {
        val vertical = highPass.next(GravityFrame.vertical(moment.acc, moment.grav))
        val split = bands.map { it.next(vertical) }
        val tilt = GravityFrame.horizontalRotation(moment.gyro, moment.grav)
        waiting += Waiting(moment, DriveSample(point, vertical, split, tilt, quality = 0))
        windower.add(point.speedMps)
        detector.add(vertical)
        gates.add(moment.gyro, moment.grav)
    }

    /** Settles what is left. The road after the last full 25 m makes no window. */
    fun finish() {
        detector.finish()
        gates.finish()
    }

    private fun settle(bits: Int) {
        val next = waiting.first()
        val sample = next.sample.copy(quality = bits)
        if (window.isEmpty()) windowStartNs = next.moment.timeNs
        window += sample
        if (spikes.firstOrNull()?.index == settled) save(spikes.removeFirst(), next.moment, sample)
        waiting.removeFirst()
        before += next.moment
        if (before.size > REACH) before.removeFirst()
        settled++
        if (stretches.firstOrNull()?.end == settled) {
            log.window(window.toList(), windowStartNs, stretches.removeFirst().distanceM)
            window.clear()
        }
    }

    /** A spike while the phone was moving, or the car barely was, says nothing about the road. */
    private fun save(spike: Spike, moment: Moment, sample: DriveSample) {
        val slow = sample.point.speedMps < DaySession.DRIVING_MPS
        if (slow || sample.quality != 0) return
        val tilt = waiting.take(REACH / 2).maxOf { it.sample.tiltRadPerS }
        val around = before + waiting.take(REACH).map { it.moment }
        log.event(spike, Peak(moment.timeNs, sample.point, tilt), around)
    }

    private companion object {
        /** 1 s either side of a peak, in samples. */
        const val REACH = 100
    }
}
