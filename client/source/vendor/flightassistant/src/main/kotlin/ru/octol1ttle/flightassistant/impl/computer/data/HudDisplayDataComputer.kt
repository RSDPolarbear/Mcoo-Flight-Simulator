package ru.octol1ttle.flightassistant.impl.computer.data

import kotlin.math.atan2
import ru.octol1ttle.flightassistant.api.util.extensions.*
import net.minecraft.client.Minecraft
import net.minecraft.client.player.LocalPlayer
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.phys.Vec3
import ru.octol1ttle.flightassistant.FAMcooMode
import ru.octol1ttle.flightassistant.FlightAssistant
import ru.octol1ttle.flightassistant.api.computer.Computer
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.api.util.FATickCounter
import ru.octol1ttle.flightassistant.api.util.RenderMatrices
import ru.octol1ttle.flightassistant.api.util.ScreenSpace
import ru.octol1ttle.flightassistant.api.util.degrees
import ru.octol1ttle.flightassistant.api.util.extensions.getLerpedDeltaMovement
import ru.octol1ttle.flightassistant.api.util.throwIfNotInRange

class HudDisplayDataComputer(computers: ComputerBus, private val mc: Minecraft) : Computer(computers) {
    val player: LocalPlayer
        get() = checkNotNull(mc.player)

    val isViewMirrored: Boolean
        get() = mc.options.cameraType.isMirrored

    var lerpedPosition: Vec3 = Vec3.ZERO
        private set
    var lerpedVelocity: Vec3 = Vec3.ZERO
        private set
    var lerpedForwardVelocity: Vec3 = Vec3.ZERO
        private set

    val lerpedAltitude: Double
        get() = lerpedPosition.y

    /**
     * Mcoo fork: in full-data mode the HUD rotates with the vehicle roll from telemetry instead of
     * the camera matrix, so the horizon stays correct in third person and when the platform's
     * camera roll sync is disabled.
     */
    val roll: Float
        get() = if (FAMcooMode.fullData)
            FAMcooMode.vehicleState.roll.throwIfNotInRange(-180.0f..180.0f)
        else
            degrees(atan2(-RenderMatrices.worldSpaceMatrix.m10(), RenderMatrices.worldSpaceMatrix.m11())).throwIfNotInRange(-180.0f..180.0f)

    override fun renderTick() {
        FAMcooMode.sample()
        if (FAMcooMode.fullData) {
            val state = FAMcooMode.vehicleState
            lerpedPosition = Vec3(state.x, state.y, state.z)
            lerpedVelocity = Vec3(state.velocityX, state.velocityY, state.velocityZ)
            lerpedForwardVelocity = computers.data.forwardVelocity
            // Centre the pitch ladder and heading scale on the aircraft attitude, not on the camera.
            ScreenSpace.updateReferenceAttitude(-state.pitch, state.yaw)
            return
        }
        ScreenSpace.updateReferenceAttitude(null, null)
        lerpedPosition = player.getPosition(FATickCounter.partialTick)
        lerpedVelocity = player.getLerpedDeltaMovement(FATickCounter.partialTick)
        lerpedForwardVelocity = computers.data.computeForwardVector(lerpedVelocity)
    }

    override fun reset() {
        lerpedPosition = Vec3.ZERO
        lerpedVelocity = Vec3.ZERO
        lerpedForwardVelocity = Vec3.ZERO
        ScreenSpace.updateReferenceAttitude(null, null)
    }

    companion object {
        val ID: ResourceLocation = FlightAssistant.id("hud_display_data")
    }
}
