package com.abyxcz.roadsense.core.drive

/**
 * Puts one motion stream onto an even 100 Hz grid by linear interpolation, as samples arrive.
 * Platform delivery times jitter, and the filters downstream need even steps. Grid times are
 * multiples of [stepNs] on the motion clock, so every sensor's stream lands on the same grid and
 * the streams line up sample for sample. Matches the Python reference's `resample` (numpy interp)
 * for a stream without gaps.
 *
 * A sample no later than the one before is dropped (Android can repeat a timestamp). Across a gap
 * longer than [maxGapNs] nothing is made up: the grid restarts at the next sample.
 */
class Resampler(
    private val onSample: (MotionSample) -> Unit,
    private val stepNs: Long = STEP_NS,
    private val maxGapNs: Long = MAX_GAP_NS,
) {
    private var previous: MotionSample? = null
    private var nextGridNs = 0L

    fun add(sample: MotionSample) {
        val before = previous
        when {
            before == null || sample.timeNs - before.timeNs > maxGapNs -> restart(sample)
            sample.timeNs > before.timeNs -> fill(before, sample)
            else -> return
        }
        previous = sample
    }

    private fun restart(sample: MotionSample) {
        nextGridNs = ceilToStep(sample.timeNs)
        if (nextGridNs == sample.timeNs) {
            onSample(sample)
            nextGridNs += stepNs
        }
    }

    private fun fill(from: MotionSample, to: MotionSample) {
        val span = (to.timeNs - from.timeNs).toDouble()
        while (nextGridNs <= to.timeNs) {
            val f = (nextGridNs - from.timeNs) / span
            onSample(
                MotionSample(
                    timeNs = nextGridNs,
                    sensor = to.sensor,
                    x = from.x + (to.x - from.x) * f,
                    y = from.y + (to.y - from.y) * f,
                    z = from.z + (to.z - from.z) * f,
                )
            )
            nextGridNs += stepNs
        }
    }

    private fun ceilToStep(timeNs: Long): Long {
        val down = timeNs - timeNs.mod(stepNs)
        return if (down == timeNs) timeNs else down + stepNs
    }

    companion object {
        /** 100 Hz: one sample every 10 ms, 14 cm of road at 50 km/h. */
        const val STEP_NS = 10_000_000L

        /** A stream silent for longer than 0.1 s has a gap, not jitter. */
        const val MAX_GAP_NS = 100_000_000L
    }
}
