package com.abyxcz.roadsense.core.drive

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One jolt in the vertical acceleration. [index] counts 100 Hz samples from the start of the trip,
 * [peak] is the absolute value in m/s², and [durationMs] the time spent above half the peak.
 */
data class Spike(val index: Long, val peak: Double, val durationMs: Int)

/**
 * Finds spikes in high-passed vertical acceleration as it streams in at 100 Hz: local maxima of the
 * absolute value at or above [threshold] (m/s²), at least 0.3 s apart. Of two closer than that, the
 * larger stays. A spike is reported one second after its peak, once its width is known; call
 * [finish] at the end of a trip to report the last ones. It holds state: use one per trip.
 *
 * Matches the Python reference's `detect_spikes` (`turbref/signal.py`), except that a width stops
 * one second either side of the peak. The threshold is a starting value until real drives set it.
 */
class SpikeDetector(
    private val onSpike: (Spike) -> Unit,
    private val threshold: Double = THRESHOLD,
) {
    private val recent = DoubleArray(HISTORY)
    private val pending = ArrayDeque<Long>()
    private var count = 0L

    fun add(vertical: Double) {
        recent[slot(count)] = abs(vertical)
        count++
        if (count >= MIN_SAMPLES) consider(count - 2)
        while (pending.isNotEmpty() && count > pending.first() + REACH) report(
            pending.removeFirst()
        )
    }

    /** Reports the spikes still waiting for their width. */
    fun finish() {
        while (pending.isNotEmpty()) report(pending.removeFirst())
    }

    private fun consider(i: Long) {
        val size = magnitude(i)
        // A plateau counts once, at its first sample.
        val isPeak = size > magnitude(i - 1) && size >= magnitude(i + 1)
        if (!isPeak || size < threshold) return
        val last = pending.lastOrNull()
        if (last == null || i - last >= MIN_GAP) {
            pending.addLast(i)
        } else if (size > magnitude(last)) {
            pending[pending.lastIndex] = i
        }
    }

    private fun report(i: Long) {
        val peak = magnitude(i)
        val half = peak / 2.0
        val first = max(0L, i - REACH)
        val last = min(count - 1, i + REACH)
        var from = i
        while (from > first && magnitude(from - 1) >= half) from--
        var to = i
        while (to < last && magnitude(to + 1) >= half) to++
        onSpike(Spike(i, peak, ((to - from + 1) * MS_PER_SAMPLE).roundToInt()))
    }

    private fun magnitude(i: Long): Double = recent[slot(i)]

    private fun slot(i: Long): Int = (i % HISTORY).toInt()

    companion object {
        /** m/s². */
        const val THRESHOLD = 3.0

        /** 0.3 s, in samples. */
        private const val MIN_GAP = 30

        /** 1 s, in samples: how far a width is followed. Longer than [MIN_GAP]. */
        private const val REACH = 100

        /** Samples kept: [REACH] either side of a peak, and some spare. */
        private const val HISTORY = 256

        /** A peak needs a sample on each side. */
        private const val MIN_SAMPLES = 3
        private const val MS_PER_SAMPLE = 10.0
    }
}
