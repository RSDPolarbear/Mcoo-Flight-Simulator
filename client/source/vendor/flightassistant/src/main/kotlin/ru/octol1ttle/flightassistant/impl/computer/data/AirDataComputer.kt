package ru.octol1ttle.flightassistant.impl.computer.data

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.max
import ru.octol1ttle.flightassistant.api.util.extensions.*
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.player.LocalPlayer
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.DamageTypeTags
import net.minecraft.util.Mth
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.phys.Vec3
import ru.octol1ttle.flightassistant.FAKeyMappings
import ru.octol1ttle.flightassistant.FAMcooMode
import ru.octol1ttle.flightassistant.FlightAssistant
import ru.octol1ttle.flightassistant.api.computer.Computer
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.api.util.degrees
import ru.octol1ttle.flightassistant.api.util.extensions.bottomY
import ru.octol1ttle.flightassistant.api.util.extensions.getLerpedDeltaMovement
import ru.octol1ttle.flightassistant.api.util.extensions.perSecond
import ru.octol1ttle.flightassistant.api.util.throwIfNotInRange
import ru.octol1ttle.flightassistant.config.FAConfig

class AirDataComputer(computers: ComputerBus, private val mc: Minecraft) : Computer(computers) {
    val player: LocalPlayer
        get() = checkNotNull(mc.player)

    /**
     * Mcoo fork: automation / alert activation is vehicle-only. The basic HUD does not depend on
     * this flag; it is selected by [FAMcooMode.fullData] in [FAConfig.display].
     */
    val flying: Boolean
        get() = FAMcooMode.fullData

    /** Elytra flight state, kept for the elytra-specific safety systems. */
    val fallFlying: Boolean
        get() = player.isFallFlying

    val level: ClientLevel
        get() = checkNotNull(mc.level)

    /** Mcoo fork: true while the full-data HUD is fed by vehicle telemetry. */
    val usingVehicle: Boolean
        get() = FAMcooMode.fullData

    // Mcoo fork: cached vehicle snapshot vectors, refreshed once per computer tick so the
    // per-frame HUD path does not allocate.
    private var vehiclePosition: Vec3 = Vec3.ZERO
    private var vehicleVelocity: Vec3 = Vec3.ZERO

    val position: Vec3
        get() = if (FAMcooMode.fullData) vehiclePosition else player.position()
    val x: Double
        get() = position.x
    val z: Double
        get() = position.z
    val altitude: Double
        get() = position.y
    val voidY: Int
        get() = level.bottomY - 64

    private val fallDistance: Double?
        get() =
            if (computers.gpws.isDisabledOrFaulted()) null
            else if (computers.gpws.groundY == null) Double.MAX_VALUE
//? if >=1.21.5 {
            else max(player.fallDistance, altitude - computers.gpws.groundY!!)
//?} else
            /*else max(player.fallDistance.toDouble(), altitude - computers.gpws.groundY!!)*/

    // TODO: consider removing
    val fallDistanceSafe: Boolean
        get() = player.isInWater || fallDistance == null || fallDistance!! <= player.maxFallDistance || isInvulnerableTo(player.damageSources().fall())

    val velocity: Vec3
        get() = if (FAMcooMode.fullData) vehicleVelocity else player.deltaMovement
    val velocityPerSecond: Vec3
        get() = velocity.perSecond()
    var forwardVelocity: Vec3 = Vec3.ZERO
        private set
    var forwardVelocityPerSecond: Vec3 = Vec3.ZERO
        private set
    var forwardAcceleration: Double = 0.0
        private set

    val pitch: Float
        get() = if (FAMcooMode.fullData)
            FAMcooMode.vehicleState.pitch.throwIfNotInRange(-90.0f..90.0f)
        else
            -player.xRot.throwIfNotInRange(-90.0f..90.0f)
    val yaw: Float
        get() = if (FAMcooMode.fullData)
            Mth.wrapDegrees(FAMcooMode.vehicleState.yaw).throwIfNotInRange(-180.0f..180.0f)
        else
            Mth.wrapDegrees(player.yRot).throwIfNotInRange(-180.0f..180.0f)
    val heading: Float
        get() = (yaw + 180.0f).throwIfNotInRange(0.0f..360.0f)

    val flightPitch: Float
        get() = degrees(asin(velocity.normalize().y).toFloat())
    val flightYaw: Float
        get() = degrees(atan2(-velocity.x, velocity.z).toFloat())

    override fun tick() {
        FAMcooMode.sample()
        if (FAMcooMode.fullData) {
            val state = FAMcooMode.vehicleState
            vehiclePosition = Vec3(state.x, state.y, state.z)
            vehicleVelocity = Vec3(state.velocityX, state.velocityY, state.velocityZ)
            forwardVelocity = computeVehicleForwardVector(vehicleVelocity)
            forwardVelocityPerSecond = forwardVelocity.perSecond()
            forwardAcceleration = 0.0
            return
        }
        forwardVelocity = computeForwardVector(velocity)
        forwardVelocityPerSecond = forwardVelocity.perSecond()
        forwardAcceleration = forwardVelocity.length() - computeForwardVector(player.getLerpedDeltaMovement(0.0f)).length()
    }

    fun automationsAllowed(checkFlying: Boolean = true): Boolean {
        if (FAKeyMappings.isHoldingGlobalAutomationOverride()) {
            return false
        }
        //? if <26.2 {
        /*return (!checkFlying || flying) && (FAConfig.global.automationsAllowedInOverlays || (mc.screen == null && mc.overlay == null))
*///?} else {
        return (!checkFlying || flying) && (FAConfig.global.automationsAllowedInOverlays || (mc.gui.screen() == null && mc.gui.overlay() == null))
//?}
    }

    fun isInvulnerableTo(source: DamageSource): Boolean {
        if (!FAConfig.safety.considerInvulnerability) {
            return false
        }
//? if >=1.21.2 {
        return (player as ru.octol1ttle.flightassistant.mixin.EntityInvoker).invokeIsInvulnerableToBase(source)
//?} else
        /*return player.isInvulnerableTo(source)*/
                || player.abilities.invulnerable && !source.`is`(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || player.abilities.mayfly && source.`is`(DamageTypeTags.IS_FALL)
    }

    fun computeForwardVector(vector: Vec3): Vec3 {
        val normalizedLookAngle: Vec3 = player.lookAngle.normalize()
        val normalizedVector: Vec3 = vector.normalize()
        return vector.scale(normalizedLookAngle.dot(normalizedVector).coerceAtLeast(0.0))
    }

    /**
     * Mcoo fork: forwards speed projected on the aircraft nose instead of the camera look angle,
     * so looking around the cockpit does not change the airspeed reading.
     */
    private fun computeVehicleForwardVector(vector: Vec3): Vec3 {
        val state = FAMcooMode.vehicleState
        val nose: Vec3 = Vec3.directionFromRotation(-state.pitch, state.yaw).normalize()
        return vector.scale(nose.dot(vector.normalize()).coerceAtLeast(0.0))
    }

    override fun reset() {
        forwardVelocity = Vec3.ZERO
        forwardVelocityPerSecond = Vec3.ZERO
        forwardAcceleration = 0.0
        vehiclePosition = Vec3.ZERO
        vehicleVelocity = Vec3.ZERO
    }

    companion object {
        val ID: ResourceLocation = FlightAssistant.id("air_data")
    }
}