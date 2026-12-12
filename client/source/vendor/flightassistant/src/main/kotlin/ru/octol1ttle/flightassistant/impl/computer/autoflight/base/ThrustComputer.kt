package ru.octol1ttle.flightassistant.impl.computer.autoflight.base

import ru.octol1ttle.flightassistant.api.util.extensions.*
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import ru.octol1ttle.flightassistant.FAKeyMappings
import ru.octol1ttle.flightassistant.FAMcooMode
import ru.octol1ttle.flightassistant.FlightAssistant
import ru.octol1ttle.flightassistant.api.autoflight.ControlInput
import ru.octol1ttle.flightassistant.api.autoflight.thrust.ThrustChangeCallback
import ru.octol1ttle.flightassistant.api.autoflight.thrust.ThrustSource
import ru.octol1ttle.flightassistant.api.autoflight.thrust.ThrustSourceRegistrationCallback
import ru.octol1ttle.flightassistant.api.computer.Computer
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.api.computer.ComputerQuery
import ru.octol1ttle.flightassistant.api.util.DeltaTimeMultiplierValidator
import ru.octol1ttle.flightassistant.api.util.FATickCounter
import ru.octol1ttle.flightassistant.api.util.asPercentage
import ru.octol1ttle.flightassistant.api.util.extensions.filterWorking
import ru.octol1ttle.flightassistant.api.util.extensions.getActiveHighestPriority
import ru.octol1ttle.flightassistant.api.util.throwIfNotInRange
import ru.octol1ttle.flightassistant.impl.display.StatusDisplay

class ThrustComputer(computers: ComputerBus) : Computer(computers) {
    @Deprecated("Fetch every time with AvailableThrustSourceQuery")
    private val sources: MutableList<ThrustSource> = ArrayList()

    private var lastChangeAutomatic: Boolean = false

    var current: Float = 0.0f
        private set

    var activeInput: ControlInput? = null
        private set
    var noThrustSource: Boolean = false
        private set
    var reverseUnsupported: Boolean = false
        private set
    var thrustLocked: Boolean = false // TODO: what an annoying mechanic
        private set

    /**
     * Mcoo fork: true only while full thrust was commanded by the pilot (TOGA key / manual
     * throttle), not by the auto-throttle saturating at 100 %. The flight plan uses this for its
     * go-around decision so that an auto-thrust spool-up on approach cannot fake a TOGA.
     */
    var manualToga: Boolean = false
        private set

    override fun invokeEvents() {
        ThrustSourceRegistrationCallback.EVENT.invoker().register(sources::add)
    }

    override fun tick() {
        val inputs: List<ControlInput> = computers.dispatchQuery(TargetThrustQuery()).sortedBy { it.priority.value }
        val finalInput: ControlInput? = inputs.getActiveHighestPriority().maxByOrNull { it.target }

        noThrustSource = false
        reverseUnsupported = false

        if (FAMcooMode.fullData) {
            // Mcoo fork: the vehicle engine replaces fireworks. Keep the autothrust target here;
            // FAMcooControl converts it into a power-rate input for the platform.
            if (finalInput?.status == ControlInput.Status.ACTIVE && !FAKeyMappings.isHoldingThrust()) {
                setTarget(finalInput.target, finalInput)
                activeInput = finalInput
                thrustLocked = false
            } else {
                activeInput = null
                thrustLocked = false
            }
            return
        }

        val thrustSource: ThrustSource? = getThrustSource()

        if (finalInput?.status == ControlInput.Status.ACTIVE && !FAKeyMappings.isHoldingThrust()) {
            setTarget(finalInput.target, finalInput)
            activeInput = finalInput
            thrustLocked = false
        } else if (current == 0.0f) {
            noThrustSource = thrustSource == null && finalInput != null && finalInput.target != 0.0f
            activeInput = finalInput
            thrustLocked = false

            return
        } else {
            activeInput = null
            thrustLocked = lastChangeAutomatic
            reverseUnsupported = current < 0.0f && thrustSource?.supportsReverse == false
        }

        noThrustSource = thrustSource == null && activeInput?.target != 0.0f

        val active: Boolean = !noThrustSource && !reverseUnsupported
        activeInput = activeInput?.copy(status = if (active) activeInput!!.status else ControlInput.Status.UNAVAILABLE)

        if (computers.data.automationsAllowed()) {
            thrustSource?.tickThrust(current.coerceIn((if (thrustSource.supportsReverse) -1.0f else 0.0f)..1.0f))
        }
    }

    fun getThrustSource(): ThrustSource? {
        return sources.filterWorking().filter { computers.guardedCall(it, ThrustSource::isAvailable) == true }.minByOrNull { it.priority.value }
    }

    fun setTarget(target: Float, input: ControlInput? = null) {
        val oldThrust: Float = current
        if (oldThrust != target || input == null) {
            current = target.throwIfNotInRange(-1.0f..1.0f)
            manualToga = input == null && current >= 1.0f - 1.0e-4f
            ThrustChangeCallback.EVENT.invoker().onThrustChange(oldThrust, current, input)
            lastChangeAutomatic = input != null
        }
    }

    fun tickTarget(sign: Float) {
        if (sign != 0.0f) {
            setTarget((current + FATickCounter.timePassed / 3 * sign).coerceIn(-1.0f..1.0f), null)
        }
    }

    override fun <Response> handleQuery(query: ComputerQuery<Response>) {
        if (query is StatusDisplay.StatusMessageQuery) {
            if (FAMcooMode.fullData) {
                // Mcoo fork: while piloting a vehicle the platform target power feeds this reading.
                // Without status data the slot is hidden instead of falling back to fireworks.
                if (FAMcooMode.hasVehicleStatus() && FAMcooMode.vehicleState.throttle.isFinite()) {
                    query.respond(Component.translatable("status.flightassistant.thrust",
                        FAMcooMode.vehicleState.throttle.asPercentage(0)))
                }
                return
            }
            // Mcoo fork: the basic (on-foot / elytra) HUD no longer shows a thrust line. Without a
            // vehicle there is no thrust the pilot can command (the old reading was the firework
            // source and stayed at 0 %/100 % regardless of input), so the line was pure noise.
            return
        }
    }

    private class ThrustValidator : ComputerQuery.Validator<ControlInput> {
        override fun validate(response: ControlInput) {
            response.target.throwIfNotInRange(-1.0f..1.0f)
        }
    }

    class TargetThrustQuery : ComputerQuery<ControlInput>(ThrustValidator(), DeltaTimeMultiplierValidator())

    override fun reset() {
        lastChangeAutomatic = false
        current = 0.0f
        activeInput = null
        noThrustSource = false
        reverseUnsupported = false
        thrustLocked = false
        manualToga = false
    }

    companion object {
        val ID: ResourceLocation = FlightAssistant.id("thrust")
    }
}
