package com.abyxcz.roadsense.core.drive

import kotlinx.serialization.Serializable

/** The vehicle the driver picked in setup; it changes how a road feels through the phone. */
@Serializable
enum class VehicleType {
    CAR,
    SUV_CROSSOVER,
    PICKUP_VAN,
}

/**
 * The side of the car a spike came from, from the sign of the roll; UNKNOWN until M0 settles it.
 */
@Serializable
enum class Side {
    LEFT,
    RIGHT,
    BOTH,
    UNKNOWN,
}
