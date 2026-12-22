package com.abyxcz.roadsense.core.drive

/**
 * Turns one trip's sensor readings into the windows and events the phone stores. Feed it motion and
 * location as they come, from one thread, and call [finish] when the trip ends. Motion waits for
 * the location fix after it, so what is stored runs a few seconds behind; motion before the first
 * fix or after the last is dropped. A gap in the motion starts the filters again.
 *
 * Matches the Python reference's `process_trip` (`turbref/signal.py`).
 */
class TripPipeline(private val label: TripLabel, private val store: DriveStore) {
    private val streams = Sensor.entries.associateWith { ArrayDeque<MotionSample>() }
    private val resamplers = streams.mapValues { (_, queue) -> Resampler({ queue += it }) }
    private val track = FixTrack()
    private val waiting = ArrayDeque<Moment>()
    private var log: TripLog? = null
    private var segment: TripSegment? = null
    private var lastNs = 0L

    fun onMotion(sample: MotionSample) {
        resamplers.getValue(sample.sensor).add(sample)
        while (streams.values.all { it.isNotEmpty() }) join()
        place()
    }

    fun onFix(fix: LocationFix) {
        if (log == null) log = TripLog(label, store, fix.epochMs - fix.timeNs / NS_PER_MS)
        track.add(fix)
        place()
    }

    fun finish() {
        segment?.finish()
        segment = null
    }

    /** Pairs the three streams' readings of one moment, dropping any the others don't have. */
    private fun join() {
        val timeNs = streams.values.maxOf { it.first().timeNs }
        if (streams.values.all { it.first().timeNs == timeNs }) {
            val (acc, gyro, grav) = Sensor.entries.map { streams.getValue(it).removeFirst().vector }
            waiting += Moment(timeNs, acc, gyro, grav)
            if (waiting.size > MAX_WAITING) waiting.removeFirst()
        } else {
            streams.values.forEach { if (it.first().timeNs < timeNs) it.removeFirst() }
        }
    }

    private fun place() {
        val knownNs = track.lastNs ?: return
        while (waiting.isNotEmpty() && waiting.first().timeNs <= knownNs) {
            val moment = waiting.removeFirst()
            track.at(moment.timeNs)?.let { process(moment, it) }
        }
    }

    private fun process(moment: Moment, point: TrackPoint) {
        if (moment.timeNs - lastNs != Resampler.STEP_NS) finish()
        lastNs = moment.timeNs
        val current = segment ?: log?.let(::TripSegment)
        segment = current
        current?.add(moment, point)
    }

    private companion object {
        const val NS_PER_MS = 1_000_000L

        /** One minute: motion that waits longer than this for a fix has no usable place. */
        const val MAX_WAITING = 6_000
    }
}
