package ru.octol1ttle.flightassistant

import ru.octol1ttle.flightassistant.api.autoflight.ControlInput
import ru.octol1ttle.flightassistant.api.util.PIDController
import ru.octol1ttle.flightassistant.api.util.findShortestPath
import ru.octol1ttle.flightassistant.config.FAConfig
import ru.octol1ttle.flightassistant.impl.computer.ComputerHost

/**
 * Mcoo fork: translates FlightAssistant's autopilot / auto-thrust targets into the platform's
 * generic four-axis input. The platform samples this once per client tick while the local player
 * pilots a supported vehicle; returning `null` hands the tick back to native keyboard / MouseFlight
 * input.
 *
 * Axes use the platform's ordinary `VehicleInputSink` conventions:
 * - throttle: positive increases engine power, zero holds, negative reduces it;
 * - steer: positive turns left (the platform applies its own banking);
 * - pitch: positive lowers the nose.
 *
 * FlightAssistant's internal conventions are the opposite for pitch (positive is nose-up), so the
 * pitch axis is negated here.
 */
object FAMcooControl {
    /** One tick of control output; fields are read by the Java-side provider. */
    class Output {
        @JvmField
        var throttle: Float = 0.0f
        @JvmField
        var steer: Float = 0.0f
        @JvmField
        var pitch: Float = 0.0f
        @JvmField
        var brake: Boolean = false
    }

    private var pitchPid: PIDController? = null
    private var headingPid: PIDController? = null
    private var throttleIntegral: Double = 0.0
    private var lastInstance: String = ""
    private var hadPitch: Boolean = false
    private var hadHeading: Boolean = false

    /**
     * @return this tick's control output, or `null` when the autopilot is not controlling.
     */
    @JvmStatic
    fun sample(): Output? {
        if (!FAMcooMode.fullData || !FAConfig.global.modEnabled) {
            reset()
            return null
        }

        val host = try {
            ComputerHost
        } catch (throwable: Throwable) {
            return null
        }
        val autoflight = try {
            host.autoflight
        } catch (throwable: Throwable) {
            return null
        }
        if (!autoflight.autopilot) {
            reset()
            return null
        }

        val pitchInput = host.pitch.activeInput?.takeIf { it.status == ControlInput.Status.ACTIVE }
        val headingInput = host.heading.activeInput?.takeIf { it.status == ControlInput.Status.ACTIVE }
        if (pitchInput == null && headingInput == null) {
            reset()
            return null
        }

        val state = FAMcooMode.vehicleState
        if (state.instanceId != lastInstance) {
            reset()
            lastInstance = state.instanceId
        }

        val output = Output()
        output.pitch = pitchAxis(pitchInput, state)
        output.steer = headingAxis(headingInput, state)
        output.throttle = throttleAxis(autoflight, host, state)
        output.brake = false
        return output
    }

    @JvmStatic
    fun reset() {
        pitchPid = null
        headingPid = null
        throttleIntegral = 0.0
        hadPitch = false
        hadHeading = false
        lastInstance = ""
    }

    private fun pitchAxis(input: ControlInput?, state: FAMcooVehicleState): Float {
        if (input == null) {
            hadPitch = false
            pitchPid = null
            return 0.0f
        }
        if (!hadPitch || pitchPid == null) {
            // Proportional + integral + filtered derivative, output in [-1, 1].
            pitchPid = PIDController(0.06, 0.004, 0.02, 8, -1.0, 1.0)
            hadPitch = true
        }
        var target = input.target
        val limit = state.maxPitch
        if (limit.isFinite() && limit > 0.0f) {
            target = target.coerceIn(-limit, limit)
        }
        val output = pitchPid!!.calculate(target.toDouble(), state.pitch.toDouble(), 0.0)
        // FlightAssistant pitch is positive nose-up; the platform's pitch axis is positive nose-down.
        return (-output).toFloat().coerceIn(-1.0f, 1.0f)
    }

    private fun headingAxis(input: ControlInput?, state: FAMcooVehicleState): Float {
        if (input == null) {
            hadHeading = false
            headingPid = null
            return 0.0f
        }
        if (!hadHeading || headingPid == null) {
            headingPid = PIDController(0.02, 0.001, 0.006, 8, -1.0, 1.0)
            hadHeading = true
        }
        val current = normalizeHeading(state.yaw + 180.0f)
        val error = findShortestPath(current, normalizeHeading(input.target), 360.0f)
        val output = headingPid!!.calculate(error.toDouble(), 0.0, 0.0)
        // Positive heading error means "turn right"; the platform's steer axis is positive left.
        return (-output).toFloat().coerceIn(-1.0f, 1.0f)
    }

    private fun throttleAxis(
        autoflight: ru.octol1ttle.flightassistant.impl.computer.autoflight.AutoFlightComputer,
        host: ComputerHost,
        state: FAMcooVehicleState
    ): Float {
        if (!autoflight.autoThrust || host.thrust.activeInput?.status != ControlInput.Status.ACTIVE) {
            throttleIntegral = 0.0
            return 0.0f
        }
        val target = host.thrust.current
        val actual = state.engineTarget
        if (!target.isFinite() || !actual.isFinite()) {
            // No power feedback yet: hold the current target instead of guessing.
            throttleIntegral = 0.0
            return 0.0f
        }
        val error = (target - actual).toDouble()
        throttleIntegral = (throttleIntegral + error * 0.05).coerceIn(-0.5, 0.5)
        val output = 4.0 * error + 2.0 * throttleIntegral
        return output.toFloat().coerceIn(-1.0f, 1.0f)
    }

    private fun normalizeHeading(value: Float): Float {
        val wrapped = value % 360.0f
        return if (wrapped < 0.0f) wrapped + 360.0f else wrapped
    }
}
