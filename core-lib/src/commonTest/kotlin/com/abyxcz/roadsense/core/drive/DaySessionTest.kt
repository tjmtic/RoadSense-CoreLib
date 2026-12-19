package com.abyxcz.roadsense.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals

class DaySessionTest {
    private val start = 1_797_699_600_000L // 2026-12-19 09:00 in Los Angeles
    private val midnight = start + 15 * HOUR
    private val session = DaySession(midnight)

    /** One fix a second from [fromS] until [toS] seconds after the start. */
    private fun drive(fromS: Long, toS: Long, speedMps: Double) {
        for (s in fromS until toS) session.onSpeed(start + s * SECOND, speedMps)
    }

    @Test
    fun waitsForTheCarToMove() {
        drive(0, 600, 1.4) // walking
        assertEquals(SessionState.WAITING, session.state)
        drive(600, 601, 4.2) // just over 15 km/h
        assertEquals(SessionState.DRIVING, session.state)
        assertEquals(1, session.trips)
    }

    @Test
    fun aRedLightIsTheSameTripAndAStopIsNot() {
        drive(0, 100, 13.9)
        drive(100, 159, 0.0)
        drive(159, 200, 13.9)
        assertEquals(1, session.trips)

        drive(200, 260, 0.0)
        assertEquals(SessionState.DRIVING, session.state)
        drive(260, 261, 0.0) // 60 s since the first slow fix
        assertEquals(SessionState.WAITING, session.state)
        drive(261, 300, 13.9)
        assertEquals(SessionState.DRIVING, session.state)
        assertEquals(2, session.trips)
    }

    @Test
    fun aLongStopDoesNotEndTheDay() {
        drive(0, 100, 13.9)
        drive(100, 170, 0.0)
        assertEquals(SessionState.WAITING, session.onClock(start + 6 * HOUR))
        session.onSpeed(start + 6 * HOUR + SECOND, 13.9)
        assertEquals(SessionState.DRIVING, session.state)
        assertEquals(2, session.trips)
    }

    @Test
    fun fixesThatStopInAGarageStillPauseTheTrip() {
        drive(0, 100, 13.9)
        session.onSpeed(start + 100 * SECOND, 0.0)
        assertEquals(SessionState.DRIVING, session.onClock(start + 159 * SECOND))
        assertEquals(SessionState.WAITING, session.onClock(start + 160 * SECOND))

        // The same without the clock: the next moving fix starts a new trip.
        val silent = DaySession(midnight)
        silent.onSpeed(start, 13.9)
        silent.onSpeed(start + SECOND, 0.0)
        silent.onSpeed(start + HOUR, 13.9)
        assertEquals(2, silent.trips)
    }

    @Test
    fun anUnknownSpeedChangesNothing() {
        session.onSpeed(start, Double.NaN)
        assertEquals(SessionState.WAITING, session.state)
        drive(1, 100, 13.9)
        drive(100, 400, Double.NaN) // a tunnel
        assertEquals(SessionState.DRIVING, session.state)
        assertEquals(1, session.trips)
    }

    @Test
    fun midnightEndsAParkedDayButNotADrive() {
        assertEquals(SessionState.ENDED, DaySession(midnight).onClock(midnight))

        session.onSpeed(midnight - SECOND, 13.9)
        assertEquals(SessionState.DRIVING, session.onSpeed(midnight + SECOND, 13.9))
        session.onSpeed(midnight + 2 * SECOND, 0.0)
        assertEquals(SessionState.ENDED, session.onClock(midnight + 62 * SECOND))
        assertEquals(SessionState.ENDED, session.onSpeed(midnight + 70 * SECOND, 13.9))
        assertEquals(1, session.trips)
    }

    @Test
    fun theDriverCanEndItAnyTime() {
        drive(0, 100, 13.9)
        session.end()
        assertEquals(SessionState.ENDED, session.onSpeed(start + 101 * SECOND, 13.9))
        assertEquals(1, session.trips)
    }

    private companion object {
        const val SECOND = 1_000L
        const val HOUR = 3_600_000L
    }
}
