package com.abyxcz.roadsense.core.drive

/**
 * The phone's motion sensors at 100 Hz: acceleration, rotation and gravity, in [CoreConvention].
 */
interface MotionSource {
    fun start(onSample: (MotionSample) -> Unit)

    fun stop()
}

/** How often the location source reports while a session runs. */
enum class LocationMode {
    /** About one fix a second, best accuracy: the car is moving. */
    DRIVING,

    /** The platform's lowest-power updates: the session is paused, waiting for speed. */
    PAUSED,
}

/** The phone's location fixes, on the motion clock. */
interface LocationSource {
    fun start(mode: LocationMode, onFix: (LocationFix) -> Unit)

    fun stop()
}

/**
 * Where drives are kept, on the phone only. Windows and events are written as they are made;
 * [snippet] is the 2 s of raw motion around an event's peak, kept for training a classifier later.
 * Times are epoch milliseconds.
 */
interface DriveStore {
    fun saveWindow(window: Window)

    fun saveEvent(event: Event, snippet: ByteArray)

    fun windows(sinceMs: Long): List<Window>

    fun events(sinceMs: Long): List<Event>

    /** Removes every window, event and snippet. */
    fun deleteAll()
}
