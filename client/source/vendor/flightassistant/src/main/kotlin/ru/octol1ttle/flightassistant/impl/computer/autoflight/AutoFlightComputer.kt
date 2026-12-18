package ru.octol1ttle.flightassistant.impl.computer.autoflight

import kotlin.math.abs
import ru.octol1ttle.flightassistant.api.util.extensions.*
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import ru.octol1ttle.flightassistant.FAKeyMappings
import ru.octol1ttle.flightassistant.FAMcooMode
import ru.octol1ttle.flightassistant.FlightAssistant
import ru.octol1ttle.flightassistant.api.autoflight.ControlInput
import ru.octol1ttle.flightassistant.api.autoflight.thrust.ThrustChangeCallback
import ru.octol1ttle.flightassistant.api.computer.Computer
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.api.computer.ComputerQuery
import ru.octol1ttle.flightassistant.api.util.FATickCounter
import ru.octol1ttle.flightassistant.api.util.event.EntityTurnEvents
import ru.octol1ttle.flightassistant.impl.computer.autoflight.base.HeadingComputer
import ru.octol1ttle.flightassistant.impl.computer.autoflight.base.PitchComputer
import ru.octol1ttle.flightassistant.impl.computer.autoflight.base.RollComputer
import ru.octol1ttle.flightassistant.impl.computer.autoflight.base.ThrustComputer

class AutoFlightComputer(computers: ComputerBus) : Computer(computers) {
    var flightDirectors: Boolean = false
        private set

    var autoThrust: Boolean = false
        private set
    var autoThrustAlert: Boolean = false

    var autopilot: Boolean = false
        private set
    var autopilotAlert: Boolean = false

    private var pitchResistance: Float = 0.0f
    private var headingResistance: Float = 0.0f

    var selectedThrustMode: ThrustMode? = null
    var selectedVerticalMode: VerticalMode? = null
    var selectedLateralMode: LateralMode? = null

    /**
     * Mcoo fork: thrust targets for the phase-managed auto-throttle. The MFS panel writes these
     * through FlightAssistantControlBridge. Normal flight holds thrust instead of a single common
     * airspeed, because every vehicle has a different achievable speed band.
     */
    var climbThrust: Float = 1.0f
        set(value) {
            field = value.coerceIn(0.0f, 1.0f)
        }
    var cruiseThrust: Float = 0.9f
        set(value) {
            field = value.coerceIn(0.0f, 1.0f)
        }
    var descendThrust: Float = 0.6f
        set(value) {
            field = value.coerceIn(0.0f, 1.0f)
        }

    /**
     * Mcoo fork: horizontal speed seen during climb / cruise. The descent guard uses it as an
     * aircraft-agnostic speed floor when the vehicle pack does not declare a stall speed.
     * Reset whenever the aircraft is not flying and when the computers are reset.
     */
    var referenceSpeedMps: Double = 0.0
        private set

    /**
     * Mcoo fork: state of the approach speed-hold loop. Thrust modes are recreated by
     * [FlightPlanComputer.getThrustMode] on every tick, so the loop state lives here instead.
     *
     * [speedHoldTrim] is a thrust fraction (the steady engine target squared), not an engine
     * target; the emitted engine target command is its square root.
     */
    private var speedHoldEngaged: Boolean = false
    private var speedHoldTarget: Double = Double.NaN
    private var speedHoldTrim: Double = 0.0
    private var speedHoldCommand: Float = Float.NaN
    private var speedHoldLastSpeed: Double = Double.NaN
    private var speedHoldSpeedRate: Double = 0.0

    val activeThrustMode: ThrustMode?
        get() = selectedThrustMode ?: computers.plan.getThrustMode()

    val activeVerticalMode: VerticalMode?
        get() = selectedVerticalMode ?: computers.plan.getVerticalMode()

    val activeLateralMode: LateralMode?
        get() = selectedLateralMode ?: computers.plan.getLateralMode()

    override fun subscribeToEvents() {
        ThrustChangeCallback.EVENT.register(ThrustChangeCallback { _, _, input ->
            if (input == null) {
                setAutoThrust(false, alert = false)
            }
        })
        EntityTurnEvents.X_ROT.register(EntityTurnEvents.EntityTurn { pitchDelta, output ->
            // Mcoo fork: while piloting a vehicle the view is independent of the controls. The
            // platform's free look (left Alt by default) turns the local player while our control
            // provider drives the aircraft, so a turned view is not "the pilot grabbed the stick"
            // and must not disconnect the autopilot.
            if (FAMcooMode.fullData) {
                pitchResistance = 0.0f
                return@EntityTurn
            }
            if (computers.data.flying && autopilot) {
                pitchResistance += abs(pitchDelta)
                if (pitchResistance < 20.0f) {
                    output.add(ControlInput(0.0f, priority = ControlInput.Priority.NORMAL))
                    return@EntityTurn
                }
                setAutoPilot(false, alert = true)
            }

            pitchResistance = 0.0f
        })
        EntityTurnEvents.Y_ROT.register(EntityTurnEvents.EntityTurn { headingDelta, output ->
            // Mcoo fork: same as the pitch handler — free-looking around the cockpit must not be
            // mistaken for a heading override.
            if (FAMcooMode.fullData) {
                headingResistance = 0.0f
                return@EntityTurn
            }
            if (computers.data.flying && autopilot) {
                headingResistance += abs(headingDelta)
                if (headingResistance < 40.0f) {
                    output.add(ControlInput(0.0f, priority = ControlInput.Priority.NORMAL))
                    return@EntityTurn
                }
                setAutoPilot(false, alert = true)
            }

            headingResistance = 0.0f
        })
    }

    override fun tick() {
        if (computers.protections.protectionsLost || !computers.chunk.isCurrentLoaded) {
            if (this.autoThrust) {
                setAutoThrust(false, alert = true)
            }
            if (this.autopilot) {
                setAutoPilot(false, alert = true)
            }
            return
        }

        if (FAKeyMappings.isHoldingGlobalAutomationOverride()) {
            setAutoThrust(false, alert = false)
            setAutoPilot(false, alert = false)
        }

        // Mcoo fork: autopilot / auto-thrust belong to the vehicle-only capability. Turning them
        // on while walking or gliding must not leave them armed for the next vehicle.
        if (!computers.data.flying) {
            referenceSpeedMps = 0.0
            resetSpeedHold()
            if (autoThrust) {
                setAutoThrust(false, alert = false)
            }
            if (autopilot) {
                setAutoPilot(false, alert = false)
            }
            return
        }

        val phase: FlightPlanComputer.FlightPhase = computers.plan.currentPhase
        if (phase != FlightPlanComputer.FlightPhase.APPROACH || !autoThrust) {
            resetSpeedHold()
        }
        if (phase == FlightPlanComputer.FlightPhase.CLIMB || phase == FlightPlanComputer.FlightPhase.CRUISE) {
            referenceSpeedMps = maxOf(referenceSpeedMps, computers.data.velocityPerSecond.horizontalDistance())
        }

        pitchResistance = (pitchResistance - FATickCounter.timePassed * 10.0f).coerceAtLeast(0.0f)
        headingResistance = (headingResistance - FATickCounter.timePassed * 20.0f).coerceAtLeast(0.0f)
    }

    fun resetSpeedHold() {
        speedHoldEngaged = false
        speedHoldTarget = Double.NaN
        speedHoldTrim = 0.0
        speedHoldCommand = Float.NaN
        speedHoldLastSpeed = Double.NaN
        speedHoldSpeedRate = 0.0
    }

    /**
     * Mcoo fork: approach speed-hold loop in thrust space.
     *
     * The platform's thrust grows with the square of the engine target, and full thrust
     * accelerates an aircraft far faster than drag bleeds speed. The previous loop added thrust
     * in proportion to the speed error every tick, which drove the engine target between idle and
     * full power on every approach. This loop instead keeps a thrust fraction `T` (the steady
     * engine target squared) and integrates
     *
     *     dT/dt = k_i * (target - speed) - k_d * d(speed)/dt
     *
     * with `k_i = omega^2 / k_t` and `k_d = (2 * zeta * omega - drag) / k_t`, where `k_t` is the
     * aircraft's full-thrust acceleration in m/s^2 (derived from the pack's engineSpeed) and
     * `drag` is the nominal horizontal drag rate. The engine target command is `sqrt(T)`, slew
     * limited so the HUD throttles slide instead of jumping. Speed-rate damping (computed from the
     * 10 Hz telemetry and low-pass filtered) removes the overshoot that a pure speed integrator
     * has when the engine spools up.
     */
    fun updateApproachSpeedHold(
        targetSpeed: Double,
        currentSpeed: Double,
        currentThrust: Float,
        enginePower: Float,
        engineSpeed: Float
    ): Float {
        if (!currentSpeed.isFinite()) {
            resetSpeedHold()
            return if (currentThrust.isFinite()) currentThrust.coerceIn(0.0f, 1.0f) else 0.0f
        }

        val reengage = !speedHoldEngaged
            || !speedHoldCommand.isFinite()
            || !speedHoldTarget.isFinite()
            || !currentThrust.isFinite()
            || abs(targetSpeed - speedHoldTarget) > 1.0e-4
            || abs(currentThrust - speedHoldCommand) > 1.0e-3f
        if (reengage) {
            speedHoldEngaged = true
            speedHoldTarget = targetSpeed
            val scale = thrustScale(engineSpeed)
            // A physics-based initial trim: drag grows with speed and thrust with the square of
            // the engine target, so the steady approach thrust is about drag * speed / k_t. This
            // keeps the loop from starting at the previous phase's full climb/cruise thrust when
            // the approach begins at a much higher speed.
            val nominalThrust = if (targetSpeed > 0.0 && scale > 0.0) {
                (SPEED_HOLD_DRAG * targetSpeed / scale).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            val liveThrust = when {
                currentThrust.isFinite() -> {
                    val thrust = currentThrust.toDouble().coerceIn(0.0, 1.0)
                    thrust * thrust
                }
                enginePower.isFinite() && enginePower > 0.0f -> {
                    enginePower.toDouble().let { it * it }
                }
                else -> nominalThrust
            }
            val nearTarget = abs(targetSpeed - currentSpeed) < SPEED_HOLD_NEAR_TARGET
            speedHoldTrim = (if (nearTarget) liveThrust else nominalThrust).coerceIn(0.0, 1.0)
            // Starting the command from whatever the previous mode commanded keeps the engine
            // target continuous; the slew limit below then walks it to the new trim.
            speedHoldCommand = if (currentThrust.isFinite()) {
                currentThrust.coerceIn(0.0f, 1.0f)
            } else {
                kotlin.math.sqrt(speedHoldTrim).toFloat()
            }
            speedHoldLastSpeed = currentSpeed
            speedHoldSpeedRate = 0.0
        }

        val rawRate = if (speedHoldLastSpeed.isFinite()) {
            (currentSpeed - speedHoldLastSpeed) / FATickCounter.TICK_TIME.toDouble()
        } else 0.0
        speedHoldLastSpeed = currentSpeed
        speedHoldSpeedRate += (rawRate - speedHoldSpeedRate) * SPEED_HOLD_RATE_FILTER

        var error = targetSpeed - currentSpeed
        if (abs(error) < SPEED_HOLD_DEADBAND) {
            error = 0.0
        }
        val scale = thrustScale(engineSpeed)
        val integralGain = SPEED_HOLD_OMEGA * SPEED_HOLD_OMEGA / scale
        val derivativeGain =
            ((2.0 * SPEED_HOLD_DAMPING * SPEED_HOLD_OMEGA - SPEED_HOLD_DRAG) / scale)
                .coerceAtLeast(0.0)
        val dt = FATickCounter.TICK_TIME.toDouble()
        var nextTrim = speedHoldTrim + (integralGain * error - derivativeGain * speedHoldSpeedRate) * dt
        // Anti-windup: do not integrate further into an already saturated thrust command.
        if ((nextTrim >= 1.0 && error > 0.0) || (nextTrim <= 0.0 && error < 0.0)) {
            nextTrim = speedHoldTrim
        }
        speedHoldTrim = nextTrim.coerceIn(0.0, 1.0)

        val desired = kotlin.math.sqrt(speedHoldTrim).toFloat()
        val command = desired
            .coerceIn(speedHoldCommand - SPEED_HOLD_COMMAND_SLEW, speedHoldCommand + SPEED_HOLD_COMMAND_SLEW)
            .coerceIn(0.0f, 1.0f)
        speedHoldCommand = command
        return command
    }

    /**
     * Full-thrust acceleration (m/s^2) used to normalise the speed-hold gains. Derived from the
     * vehicle pack's engineSpeed, which scales thrust linearly in the platform's airplane
     * physics; an unknown value falls back to a moderate scale so the loop stays stable (just
     * slower) instead of guessing an extreme gain.
     */
    private fun thrustScale(engineSpeed: Float): Double {
        if (!engineSpeed.isFinite() || engineSpeed <= 0.0f) {
            return SPEED_HOLD_DEFAULT_THRUST_SCALE
        }
        return (SPEED_HOLD_THRUST_PER_ENGINE_SPEED * engineSpeed.toDouble())
            .coerceIn(SPEED_HOLD_MIN_THRUST_SCALE, SPEED_HOLD_MAX_THRUST_SCALE)
    }

    fun setFlightDirectors(flightDirectors: Boolean) {
        this.flightDirectors = flightDirectors
    }

    /**
     * Mcoo fork: autopilot and auto-throttle may only be engaged while piloting an aircraft that
     * is off the ground. The platform's onGround flag is authoritative; a parked or taxiing
     * aircraft cannot arm them. Disengaging is always allowed, and an automation already engaged
     * in flight is not forced off by touchdown (this only gates engagement).
     */
    private fun canEngageAutomation(): Boolean =
        FAMcooMode.fullData && !FAMcooMode.vehicleState.onGround

    fun setAutoThrust(autoThrust: Boolean, alert: Boolean? = null) {
        if (autoThrust && !this.autoThrust && !canEngageAutomation()) {
            return
        }
        if (alert != null) {
            this.autoThrustAlert = this.autoThrust && !autoThrust && alert
        }
        this.autoThrust = autoThrust
    }

    fun setAutoPilot(autopilot: Boolean, alert: Boolean? = null) {
        if (autopilot && !this.autopilot && !canEngageAutomation()) {
            return
        }
        if (alert != null) {
            this.autopilotAlert = this.autopilot && !autopilot && alert
        }
        this.autopilot = autopilot
    }

    override fun <Response> handleQuery(query: ComputerQuery<Response>) {
        if (query is ThrustComputer.TargetThrustQuery) {
            if (!autoThrust) {
                return
            }

            val mode = activeThrustMode ?: return
            val input = mode.getControlInput(computers) ?: return
            query.respond(input.copy(text = mode.textOverride ?: input.text))
        }

        if (!flightDirectors && !autopilot) {
            return
        }

        if (query is PitchComputer.TargetPitchQuery) {
            val mode = activeVerticalMode ?: return
            val input = mode.getControlInput(computers) ?: return
            query.respond(input.copy(text = mode.textOverride ?: input.text, deltaTimeMultiplier = 1.5f, status = ControlInput.Status.fromBooleans(autopilot)))
        }

        if (query is HeadingComputer.TargetHeadingQuery) {
            val mode = activeLateralMode ?: return
            val input = mode.getControlInput(computers) ?: return
            query.respond(input.copy(text = mode.textOverride ?: input.text, deltaTimeMultiplier = 1.5f, status = ControlInput.Status.fromBooleans(autopilot)))
        }

        if (query is RollComputer.TargetRollQuery && autopilot) {
            query.respond(ControlInput(0.0f, deltaTimeMultiplier = 2.0f))
        }
    }

    override fun reset() {
        referenceSpeedMps = 0.0
        resetSpeedHold()
        flightDirectors = false
        if (autoThrust) {
            autoThrustAlert = true
        }
        autoThrust = false
        if (autopilot) {
            autopilotAlert = true
        }
        autopilot = false
        pitchResistance = 0.0f
        headingResistance = 0.0f
    }

    interface AutoFlightMode {
        val textOverride: Component?

        fun getControlInput(computers: ComputerBus): ControlInput?
    }

    interface FollowsSpeedMode : AutoFlightMode {
        val targetSpeed: Int
    }

    interface FollowsPitchMode : AutoFlightMode {
        val targetPitch: Float
    }

    interface FollowsAltitudeMode : AutoFlightMode {
        val targetAltitude: Int
    }

    interface FollowsHeadingMode : AutoFlightMode {
        val targetHeading: Int
    }

    interface FollowsCoordinatesMode : AutoFlightMode {
        val targetX: Int
        val targetZ: Int
    }

    interface ThrustMode : AutoFlightMode
    interface VerticalMode : AutoFlightMode
    interface LateralMode : AutoFlightMode

    companion object {
        val ID: ResourceLocation = FlightAssistant.id("auto_flight")

        /** Closed-loop natural frequency of the approach speed hold (rad/s). */
        private const val SPEED_HOLD_OMEGA: Double = 0.35
        /** Closed-loop damping ratio of the approach speed hold. */
        private const val SPEED_HOLD_DAMPING: Double = 1.0
        /** Nominal horizontal drag rate (1/s) used to shape the damping term. */
        private const val SPEED_HOLD_DRAG: Double = 0.12
        /** Speed error band where the speed hold leaves the trim alone. */
        private const val SPEED_HOLD_DEADBAND: Double = 0.2
        /** Below this speed error the live engine power is a better trim seed than the model. */
        private const val SPEED_HOLD_NEAR_TARGET: Double = 2.0
        /** Low-pass factor for the measured speed rate (telemetry arrives at 10 Hz). */
        private const val SPEED_HOLD_RATE_FILTER: Double = 0.15
        /** Maximum engine-target change per client tick. */
        private const val SPEED_HOLD_COMMAND_SLEW: Float = 0.015f
        /** Full-thrust acceleration per unit of the pack's engineSpeed (m/s^2). */
        private const val SPEED_HOLD_THRUST_PER_ENGINE_SPEED: Double = 500.0
        /** Fallback thrust scale when the pack does not expose engineSpeed. */
        private const val SPEED_HOLD_DEFAULT_THRUST_SCALE: Double = 50.0
        private const val SPEED_HOLD_MIN_THRUST_SCALE: Double = 4.0
        private const val SPEED_HOLD_MAX_THRUST_SCALE: Double = 400.0
    }
}
