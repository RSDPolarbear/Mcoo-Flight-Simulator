package ru.octol1ttle.flightassistant.impl.computer.autoflight.modes

import kotlin.math.abs
import kotlin.math.pow
import ru.octol1ttle.flightassistant.api.util.extensions.*
import net.minecraft.network.chat.Component
import ru.octol1ttle.flightassistant.FAMcooMode
import ru.octol1ttle.flightassistant.api.autoflight.ControlInput
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.api.util.FATickCounter
import ru.octol1ttle.flightassistant.impl.computer.autoflight.AutoFlightComputer
import ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer
import ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer.FlightPhase

data class ConstantThrustMode(val target: Float, override val textOverride: Component) : AutoFlightComputer.ThrustMode {
    override fun getControlInput(computers: ComputerBus): ControlInput {
        return ControlInput(target)
    }
}

/**
 * Mcoo fork: descent thrust with an underspeed floor.
 *
 * A fixed descent thrust works for slow aircraft, but a fast jet can bleed below its stall
 * speed while descending at a low setting (for example 30 %) and then drop out of the sky
 * before reaching the next waypoint. The floor is the vehicle pack's stall speed × 1.2 when
 * it is declared; otherwise the climb/cruise speed seen by the autoflight computer × 0.65.
 * Below the floor the thrust is raised proportionally, so the hold value keeps working for
 * normal descents while an underspeed condition is corrected automatically.
 */
data class DescentThrustMode(val baseThrust: Float, override val textOverride: Component? = null) : AutoFlightComputer.ThrustMode {
    override fun getControlInput(computers: ComputerBus): ControlInput {
        return ControlInput(
            descentThrustWithGuard(computers, baseThrust),
            textOverride ?: Component.translatable("mode.flightassistant.thrust.descend")
        )
    }
}

private fun descentThrustWithGuard(computers: ComputerBus, baseThrust: Float): Float {
    val floor: Double = descentSpeedFloor(computers)
    if (floor <= 0.0) {
        return baseThrust
    }
    val speed: Double = computers.data.velocityPerSecond.horizontalDistance()
    if (speed >= floor) {
        return baseThrust
    }
    val deficit: Double = (floor - speed) / floor
    val thrust: Float = (baseThrust + deficit.toFloat() * DESCENT_RECOVERY_GAIN).coerceIn(baseThrust, 1.0f)
    if (System.getProperty("betterelytra.debugLog") == "true" && System.currentTimeMillis() - lastGuardLog > 2000L) {
        lastGuardLog = System.currentTimeMillis()
        guardLogger.info(
            "Descent underspeed guard: speed={} floor={} thrust {} -> {}",
            String.format("%.1f", speed), String.format("%.1f", floor),
            String.format("%.2f", baseThrust), String.format("%.2f", thrust)
        )
    }
    return thrust
}

private fun descentSpeedFloor(computers: ComputerBus): Double {
    val stallSpeed: Float = FAMcooMode.vehicleState.stallSpeed
    if (stallSpeed.isFinite() && stallSpeed > 0.0f) {
        return stallSpeed * DESCENT_STALL_MARGIN
    }
    val reference: Double = computers.autoflight.referenceSpeedMps
    return if (reference.isFinite() && reference > 3.0) reference * DESCENT_REFERENCE_FRACTION else 0.0
}

private var lastGuardLog: Long = 0L
private val guardLogger = org.slf4j.LoggerFactory.getLogger("FlightAssistant")

/** Speed floor for a descent as a multiple of the pack stall speed. */
private const val DESCENT_STALL_MARGIN: Double = 1.2
/** Fallback floor relative to the climb/cruise reference speed when the pack declares no stall speed. */
private const val DESCENT_REFERENCE_FRACTION: Double = 0.65
/** Thrust added per unit of relative speed deficit below the floor. */
private const val DESCENT_RECOVERY_GAIN: Float = 2.0f

/**
 * Mcoo fork: speed hold is an **approach-only** mode.
 *
 * Vehicles have very different achievable speeds (a biplane tops out around 13.75 m/s while a jet
 * can fly several times faster), so a single airspeed target used for the whole flight either
 * limits fast aircraft or commands slow ones below their stall speed. Normal flight therefore
 * holds a thrust setting (climb / cruise / descent), and the speed loop only runs during the
 * approach phase, where the target comes from the last plan waypoint.
 */
data class SpeedThrustMode(override val targetSpeed: Int, override val textOverride: Component? = null) : AutoFlightComputer.ThrustMode, AutoFlightComputer.FollowsSpeedMode {
    override fun getControlInput(computers: ComputerBus): ControlInput {
        if (computers.plan.currentPhase != FlightPhase.APPROACH) {
            return phaseThrust(computers)
        }

        val requested = if (targetSpeed > 0) targetSpeed else FlightPlanComputer.DEFAULT_APPROACH_SPEED
        var target = requested.toDouble()
        val stallSpeed = FAMcooMode.vehicleState.stallSpeed
        if (stallSpeed.isFinite() && stallSpeed > 0.0f) {
            // Never command an approach speed below the vehicle's flyable minimum when the pack
            // tells us what that minimum is.
            target = maxOf(target, stallSpeed * APPROACH_STALL_MARGIN)
        }
        val currentThrust: Float = computers.thrust.current
        // Use horizontal speed: the 3D velocity picks up the climb/descent component and makes the
        // speed loop fight the vertical mode during the approach.
        val currentSpeed: Double = computers.data.velocityPerSecond.horizontalDistance()
        val error: Double = target - currentSpeed
        if (abs(error) < SPEED_DEADBAND) {
            return ControlInput(currentThrust, speedText())
        }
        val correction: Double = (error * FATickCounter.TICK_TIME.pow(1.5f))
            .coerceIn(-SPEED_COMMAND_SLEW, SPEED_COMMAND_SLEW)
        return ControlInput(
            (currentThrust + correction).toFloat().coerceIn(0.0f, 1.0f),
            speedText()
        )
    }

    private fun speedText(): Component {
        return textOverride ?: Component.translatable("mode.flightassistant.thrust.speed")
    }

    /** Thrust holding used outside the approach phase (takeoff, climb, cruise, descent, landing). */
    private fun phaseThrust(computers: ComputerBus): ControlInput {
        val autoflight: AutoFlightComputer = computers.autoflight
        val plan: FlightPlanComputer = computers.plan
        val thrust: Float
        val key: String
        when (plan.currentPhase) {
            FlightPhase.TAKEOFF -> {
                thrust = plan.departureData.takeoffThrust
                key = "mode.flightassistant.thrust.takeoff"
            }
            FlightPhase.CLIMB -> {
                thrust = autoflight.climbThrust
                key = "mode.flightassistant.thrust.climb"
            }
            FlightPhase.DESCEND -> {
                thrust = descentThrustWithGuard(computers, autoflight.descendThrust)
                key = "mode.flightassistant.thrust.descend"
            }
            FlightPhase.LANDING -> {
                thrust = plan.arrivalData.landingThrust
                key = "mode.flightassistant.thrust.landing"
            }
            FlightPhase.GO_AROUND -> {
                thrust = 1.0f
                key = "mode.flightassistant.thrust.toga"
            }
            else -> {
                val vertical: AutoFlightComputer.VerticalMode? = autoflight.activeVerticalMode
                val altitude: Double = computers.data.altitude
                when {
                    vertical is AutoFlightComputer.FollowsAltitudeMode && vertical.targetAltitude > altitude + 5.0 -> {
                        thrust = autoflight.climbThrust
                        key = "mode.flightassistant.thrust.climb"
                    }
                    vertical is AutoFlightComputer.FollowsAltitudeMode && vertical.targetAltitude < altitude - 5.0 -> {
                        thrust = descentThrustWithGuard(computers, autoflight.descendThrust)
                        key = "mode.flightassistant.thrust.descend"
                    }
                    else -> {
                        thrust = autoflight.cruiseThrust
                        key = "mode.flightassistant.thrust.cruise"
                    }
                }
            }
        }
        return ControlInput(thrust, textOverride ?: Component.translatable(key))
    }

    private companion object {
        /** Speed error band where the current thrust is simply held. */
        const val SPEED_DEADBAND: Double = 0.8
        /** Maximum thrust change per tick from the speed loop. */
        const val SPEED_COMMAND_SLEW: Double = 0.08
        /** Approach speed floor as a multiple of the pack stall speed. */
        const val APPROACH_STALL_MARGIN: Double = 1.2
    }
}

data class VerticalProfileThrustMode(val climbThrust: Float, val descendThrust: Float, override val textOverride: Component? = null) : AutoFlightComputer.ThrustMode {
    override fun getControlInput(computers: ComputerBus): ControlInput? {
        val verticalMode: AutoFlightComputer.VerticalMode? = computers.autoflight.activeVerticalMode
        if (verticalMode !is AutoFlightComputer.FollowsAltitudeMode) {
            return null
        }
        val nearTarget: Boolean = abs(verticalMode.targetAltitude - computers.data.altitude) <= 5.0f
        val useClimbThrust: Boolean = nearTarget || verticalMode.targetAltitude > computers.data.altitude
        val targetThrust: Float =
            if (useClimbThrust) climbThrust
            else descentThrustWithGuard(computers, descendThrust)
        return ControlInput(
            targetThrust,
            if (useClimbThrust) Component.translatable("mode.flightassistant.thrust.climb")
            else if (descendThrust != 0.0f) Component.translatable("mode.flightassistant.thrust.descend")
            else Component.translatable("mode.flightassistant.thrust.idle")
        )
    }
}
