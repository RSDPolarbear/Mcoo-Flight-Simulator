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

    private var headingPid: PIDController? = null
    private var throttleIntegral: Double = 0.0
    private var lastInstance: String = ""
    private var hadHeading: Boolean = false
    private var lastPitch: Float = Float.NaN
    private var pitchCommand: Float = 0.0f

    /**
     * Mcoo fork pitch loop: normal-flight attitude clamp, proportional gain, rate damping, deadband
     * and command slew. The platform integrates the pitch axis at PITCH_SPEED (4°/tick for the
     * biplane), so this behaves as a rate loop with a ~0.6 s time constant.
     */
    private const val MAX_COMMAND_PITCH_DEGREES: Float = 30.0f
    private const val PITCH_PROPORTIONAL_GAIN: Float = 0.05f
    private const val PITCH_RATE_DAMPING: Float = 0.35f
    private const val PITCH_DEADBAND_DEGREES: Float = 0.15f
    private const val PITCH_RATE_DEADBAND: Float = 0.05f
    private const val PITCH_COMMAND_SLEW_PER_TICK: Float = 0.12f

    /**
     * Mcoo fork engine-target loop tuning. The platform's throttle axis is a rate command, so a
     * high proportional gain used to saturate the axis for any error above 0.25 and made the
     * engine target swing between idle and full power. Keep the loop gentle, with a small deadband,
     * a slow trim integral and a limited axis command.
     *
     * Mcoo fork: the deadband is 0.002. At approach speed a fast jet needs an engine target around
     * 0.2, where a 0.02 deadband would let the engine target wander by ±0.02 — enough to move the
     * equilibrium speed by several m/s and make the outer speed loop hunt.
     */
    private const val THROTTLE_DEADBAND: Double = 0.002
    private const val THROTTLE_PROPORTIONAL_GAIN: Double = 0.8
    private const val THROTTLE_INTEGRAL_GAIN: Double = 0.3
    private const val THROTTLE_INTEGRAL_STEP: Double = 0.01
    private const val THROTTLE_OUTPUT_LIMIT: Double = 0.45

    /**
     * Mcoo fork: temporary engine target used during the ILS decision-height hand-over. While set,
     * the auto-thrust drives the engine to this value instead of the active mode target, so the
     * platform keeps that power once the provider releases the aircraft to the pilot.
     */
    private var throttleHold: Float = Float.NaN

    @JvmStatic
    fun holdThrottle(target: Float) {
        throttleHold = target
    }

    @JvmStatic
    fun clearThrottleHold() {
        throttleHold = Float.NaN
    }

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
        headingPid = null
        throttleIntegral = 0.0
        hadHeading = false
        lastInstance = ""
        throttleHold = Float.NaN
        lastPitch = Float.NaN
        pitchCommand = 0.0f
    }

    private fun pitchAxis(input: ControlInput?, state: FAMcooVehicleState): Float {
        if (input == null) {
            lastPitch = Float.NaN
            pitchCommand = 0.0f
            return 0.0f
        }
        // Mcoo fork: the platform allows ±75° of pitch and its pitch axis is a rate command
        // (full deflection = PITCH_SPEED degrees per tick). FlightAssistant's vertical modes ask
        // for vertical speeds an aircraft cannot reach, so an unbounded target used to drive the
        // nose to the platform limit, where the wing stalls, the aircraft sinks and the loop
        // hunts. Clamp the commanded attitude to a normal-flight envelope (the pack limit wins
        // when it is lower) and damp the loop with pitch-rate feedback.
        val limit = if (state.maxPitch.isFinite() && state.maxPitch > 0.0f) {
            minOf(state.maxPitch, MAX_COMMAND_PITCH_DEGREES)
        } else {
            MAX_COMMAND_PITCH_DEGREES
        }
        val target = input.target.coerceIn(-limit, limit)
        val current = state.pitch
        if (!lastPitch.isFinite()) {
            lastPitch = current
        }
        val rate = current - lastPitch
        lastPitch = current
        val error = target - current
        var command = if (kotlin.math.abs(error) < PITCH_DEADBAND_DEGREES && kotlin.math.abs(rate) < PITCH_RATE_DEADBAND) {
            0.0f
        } else {
            PITCH_PROPORTIONAL_GAIN * error - PITCH_RATE_DAMPING * rate
        }
        command = command.coerceIn(
            pitchCommand - PITCH_COMMAND_SLEW_PER_TICK,
            pitchCommand + PITCH_COMMAND_SLEW_PER_TICK
        ).coerceIn(-1.0f, 1.0f)
        pitchCommand = command
        // FlightAssistant pitch is positive nose-up; the platform's pitch axis is positive nose-down.
        return (-command).coerceIn(-1.0f, 1.0f)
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
        val target = if (throttleHold.isFinite()) throttleHold else host.thrust.current
        val actual = state.engineTarget
        if (!target.isFinite() || !actual.isFinite()) {
            // No power feedback yet: hold the current target instead of guessing.
            throttleIntegral = 0.0
            return 0.0f
        }
        val error = (target - actual).toDouble()
        if (kotlin.math.abs(error) < THROTTLE_DEADBAND) {
            throttleIntegral *= 0.99
            return 0.0f
        }
        throttleIntegral = (throttleIntegral + error * THROTTLE_INTEGRAL_STEP).coerceIn(-1.0, 1.0)
        val output = THROTTLE_PROPORTIONAL_GAIN * error + THROTTLE_INTEGRAL_GAIN * throttleIntegral
        return output.coerceIn(-THROTTLE_OUTPUT_LIMIT, THROTTLE_OUTPUT_LIMIT).toFloat()
    }

    private fun normalizeHeading(value: Float): Float {
        val wrapped = value % 360.0f
        return if (wrapped < 0.0f) wrapped + 360.0f else wrapped
    }
}
