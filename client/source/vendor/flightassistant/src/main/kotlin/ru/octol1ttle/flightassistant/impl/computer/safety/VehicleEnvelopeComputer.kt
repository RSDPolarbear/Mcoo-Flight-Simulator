package ru.octol1ttle.flightassistant.impl.computer.safety

import net.minecraft.resources.ResourceLocation
import ru.octol1ttle.flightassistant.FAMcooMode
import ru.octol1ttle.flightassistant.FlightAssistant
import ru.octol1ttle.flightassistant.api.computer.Computer
import ru.octol1ttle.flightassistant.api.computer.ComputerBus

/**
 * Mcoo fork: aircraft envelope warnings from the platform's public vehicle limits.
 *
 * <p>Every value is optional; a missing limit (NaN) means "unknown, do not warn". This keeps the
 * add-on from inventing thresholds for packs that do not declare them.</p>
 */
class VehicleEnvelopeComputer(computers: ComputerBus) : Computer(computers) {
    var overspeed: Boolean = false
        private set
    var altitudeExceeded: Boolean = false
        private set
    var engineOut: Boolean = false
        private set

    override fun tick() {
        if (!FAMcooMode.fullData) {
            reset()
            return
        }
        val state = FAMcooMode.vehicleState
        val speed = computers.data.forwardVelocityPerSecond.length()
        // The platform also clamps the airspeed at the pack's max speed, so equality is Vne.
        // Allow half a metre per second for the nose-projection / telemetry rounding.
        overspeed = state.maxSpeed.isFinite() && state.maxSpeed > 0.0f && speed >= state.maxSpeed - 0.5f
        // The platform clamps the vehicle at the pack's max_y, so equality is the ceiling.
        altitudeExceeded = state.maxAltitude.isFinite() && computers.data.altitude >= state.maxAltitude
        engineOut = state.statusAvailable && (
            !state.powerAvailable ||
                (state.engineTarget.isFinite() && state.engineTarget > 0.05f && !state.powered)
            )
    }

    override fun reset() {
        overspeed = false
        altitudeExceeded = false
        engineOut = false
    }

    companion object {
        val ID: ResourceLocation = FlightAssistant.id("vehicle_envelope")
    }
}
