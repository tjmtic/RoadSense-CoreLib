package com.abyxcz.roadsense.core.drive

/** What a day session is doing. */
enum class SessionState {
    /** Started, but the car isn't moving: motion sensors off, location at its lowest power. */
    WAITING,

    /** Moving: the pipeline records. */
    DRIVING,

    /** Over. Nothing starts it again. */
    ENDED,
}

/**
 * Decides when a day session records. The driver starts it once and leaves it: it waits through
 * stops of any length, records each stretch of driving as its own trip, and ends when the driver
 * ends it, or by itself after midnight. A drive that crosses midnight is finished first.
 *
 * Feed it every location fix, and the clock now and then, because fixes can stop in a garage. Times
 * are epoch milliseconds and never go back; speeds are metres per second.
 */
class DaySession(private val midnightMs: Long) {
    var state = SessionState.WAITING
        private set

    /** Trips started so far; while driving, the number of the current one. */
    var trips = 0
        private set

    private var slowSinceMs: Long? = null

    /** A location fix. An unknown speed (NaN) says nothing about driving, so only time passes. */
    fun onSpeed(timeMs: Long, speedMps: Double): SessionState {
        if (speedMps >= DRIVING_MPS) {
            onMoving(timeMs)
        } else if (speedMps < DRIVING_MPS && slowSinceMs == null) {
            slowSinceMs = timeMs
        }
        return onClock(timeMs)
    }

    /** Time passing without a fix. */
    fun onClock(timeMs: Long): SessionState {
        val slowSince = slowSinceMs
        val stopped = slowSince != null && timeMs - slowSince >= PAUSE_AFTER_MS
        if (state == SessionState.DRIVING && stopped) state = SessionState.WAITING
        if (state == SessionState.WAITING && timeMs >= midnightMs) state = SessionState.ENDED
        return state
    }

    /** The driver ended the day. */
    fun end() {
        state = SessionState.ENDED
    }

    private fun onMoving(timeMs: Long) {
        // A pause that came due since the last fix still ends that trip.
        onClock(timeMs)
        slowSinceMs = null
        if (state == SessionState.WAITING) {
            state = SessionState.DRIVING
            trips++
        }
    }

    companion object {
        /** 15 km/h. */
        const val DRIVING_MPS = 15.0 / 3.6

        /** Slower than that for this long is a stop, not traffic. */
        const val PAUSE_AFTER_MS = 60_000L
    }
}
