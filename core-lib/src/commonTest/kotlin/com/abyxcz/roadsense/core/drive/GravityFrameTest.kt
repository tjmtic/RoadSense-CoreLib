package com.abyxcz.roadsense.core.drive

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class GravityFrameTest {
    private val g = CoreConvention.STANDARD_GRAVITY

    @Test
    fun verticalIsZeroAtRestInAnyTilt() {
        // turbref tests/test_signal.py test_vertical_is_zero_at_rest_in_any_tilt.
        for (deg in listOf(0.0, 30.0, 75.0, 180.0)) {
            val r = deg * PI / 180.0
            val atRest = Vec3(0.0, g * sin(r), g * cos(r))
            assertEquals(0.0, GravityFrame.vertical(atRest, atRest), 1e-9, "tilt $deg")
        }
    }

    @Test
    fun matchesTheReferenceForATiltedPhone() {
        // turbref/signal.py vertical_acceleration, horizontal_rotation and yaw_rate of these.
        val acc = Vec3(0.3, 9.2, 4.1)
        val grav = Vec3(0.0, 8.5, 4.9)
        val gyro = Vec3(0.1, -0.05, 0.2)
        assertEquals(0.21147408076742558, GravityFrame.vertical(acc, grav), 1e-12)
        assertEquals(0.22203619686825263, GravityFrame.horizontalRotation(gyro, grav), 1e-12)
        assertEquals(0.0565678997337056, GravityFrame.yawRate(gyro, grav), 1e-12)
    }

    @Test
    fun turningIsYawNotTilt() {
        // Flat phone, turning left at 0.3 rad/s about the screen's normal.
        val flat = Vec3(0.0, 0.0, g)
        val turning = Vec3(0.0, 0.0, 0.3)
        assertEquals(0.3, GravityFrame.yawRate(turning, flat), 1e-12)
        assertEquals(0.0, GravityFrame.horizontalRotation(turning, flat), 1e-12)
    }
}
