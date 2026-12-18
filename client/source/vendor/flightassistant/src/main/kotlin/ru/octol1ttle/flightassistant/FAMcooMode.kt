package ru.octol1ttle.flightassistant

import ru.octol1ttle.flightassistant.config.FAConfig

/**
 * Mcoo fork: HUD data source selection and the vehicle telemetry hook.
 *
 * - `fullData = false` (default): basic mode. Player-derived readings only; the HUD works on foot
 *   and while gliding without Fly Me to the Mcoo.
 * - `fullData = true`: full mode. The parent mod registered a [FAMcooVehicleTelemetry] source and
 *   the local player is piloting a vehicle, so the complete FlightAssistant instrument set is fed
 *   by vehicle telemetry instead of the player entity.
 *
 * [fullData] is derived from [sample]; nothing else may set it.
 */
object FAMcooMode {
    /** Effective data mode; refreshed by [sample] on every computer tick / HUD frame. */
    @JvmStatic
    var fullData: Boolean = false
        private set

    /** Vehicle telemetry source registered by the parent mod, or `null` when unavailable. */
    @JvmStatic
    var telemetry: FAMcooVehicleTelemetry? = null

    /** Current vehicle snapshot; only meaningful while [fullData] is `true`. */
    @JvmField
    val vehicleState: FAMcooVehicleState = FAMcooVehicleState()

    /**
     * Refreshes [fullData] and [vehicleState] from the registered source.
     *
     * @return `true` while live vehicle telemetry is available.
     */
    @JvmStatic
    fun sample(): Boolean {
        val source: FAMcooVehicleTelemetry? = telemetry
        val active: Boolean = source != null && try {
            source.sample(vehicleState)
        } catch (throwable: Throwable) {
            false
        }
        fullData = active
        if (!active) {
            vehicleState.statusAvailable = false
        }
        return active
    }

    /**
     * `true` while full-data mode is active **and** vehicle status data (throttle / fuel /
     * health) is available, i.e. while the HUD can replace the platform's own vehicle HUD.
     */
    @JvmStatic
    fun hasVehicleStatus(): Boolean = fullData && vehicleState.statusAvailable

    /**
     * `true` when this mod's HUD should replace the platform's own corner vehicle HUD:
     * full-data mode, status data available, and the HUD switch on (a disabled HUD must not
     * hide the only remaining vehicle HUD).
     */
    @JvmStatic
    fun hidesNativeVehicleHud(): Boolean = hasVehicleStatus() && FAConfig.hudEnabled

    /** Mcoo fork: true while the local player is piloting a telemetry-backed vehicle. */
    @JvmStatic
    fun isVehicleMode(): Boolean = fullData
}

/**
 * Mcoo fork: immutable-by-convention snapshot of the local player's vehicle.
 *
 * The values are already interpolated by the vehicle mod for the current render partial tick, so
 * the HUD must not smooth them again. Angles use FlightAssistant conventions:
 * - [pitch] is positive nose-up (the vehicle API reports positive nose-down);
 * - [yaw] follows the Minecraft convention (0° faces south / +Z, +90° faces west / -X);
 * - [roll] is positive for a right bank and matches the direction of the unmodified camera matrix.
 *
 * Velocities are blocks per client tick.
 */
class FAMcooVehicleState {
    @JvmField
    var x: Double = 0.0
    @JvmField
    var y: Double = 0.0
    @JvmField
    var z: Double = 0.0
    @JvmField
    var velocityX: Double = 0.0
    @JvmField
    var velocityY: Double = 0.0
    @JvmField
    var velocityZ: Double = 0.0
    @JvmField
    var pitch: Float = 0.0f
    @JvmField
    var yaw: Float = 0.0f
    @JvmField
    var roll: Float = 0.0f
    @JvmField
    var definitionId: String = ""
    @JvmField
    var flightProfile: String = ""

    /**
     * Mcoo fork: `true` when [throttle] / [fuelRatio] / [healthRatio] carry live vehicle data
     * (FMTM status API). While `false` the HUD keeps its elytra / firework readings.
     */
    @JvmField
    var statusAvailable: Boolean = false
    /** Current engine throttle, 0..1 (platform HUD "油门"). */
    @JvmField
    var throttle: Float = 0.0f
    /** Fuel ratio, 0..1 (platform HUD "燃料"). */
    @JvmField
    var fuelRatio: Float = 0.0f
    /** Health ratio, 0..1 (platform HUD "耐久"). */
    @JvmField
    var healthRatio: Float = 0.0f
    @JvmField
    var lowFuelAlert: Boolean = false
    @JvmField
    var lowHealthAlert: Boolean = false

    /** Server-issued instance id of the piloted vehicle. */
    @JvmField
    var instanceId: String = ""

    /** Terrain height above ground in blocks, or NaN when the platform cannot resolve it. */
    @JvmField
    var agl: Double = Double.NaN

    /** True while the server reports the vehicle as being on the ground. */
    @JvmField
    var onGround: Boolean = false

    /** Envelope values from the vehicle pack; NaN means "unknown, do not infer". */
    @JvmField
    var stallSpeed: Float = Float.NaN
    @JvmField
    var maxSpeed: Float = Float.NaN
    @JvmField
    var maxAltitude: Double = Double.NaN
    @JvmField
    var maxPitch: Float = Float.NaN
    @JvmField
    var maxRoll: Float = Float.NaN
    @JvmField
    var collisionSafeSpeed: Float = Float.NaN
    @JvmField
    var groundTaxiSpeed: Float = Float.NaN

    /** Server HUD power feedback (API 1.2). */
    @JvmField
    var engineTarget: Float = Float.NaN
    @JvmField
    var enginePower: Float = Float.NaN
    /**
     * Mcoo fork: pack `engineSpeed` from the vehicle flight params. Used only to scale the
     * approach speed-hold gains (thrust grows with engineSpeed), NaN when unavailable.
     */
    @JvmField
    var engineSpeed: Float = Float.NaN
    @JvmField
    var powered: Boolean = false
    @JvmField
    var powerAvailable: Boolean = false
    @JvmField
    var afterburner: Boolean = false
    @JvmField
    var gearDeployed: Boolean = false
    @JvmField
    var lightsOn: Boolean = false
    @JvmField
    var autodrive: Boolean = false
}

/**
 * Mcoo fork: pull-based vehicle telemetry source, implemented by the parent mod on top of the
 * Fly Me to the Mcoo public API. Implementations must be cheap (once per client tick and once per
 * rendered HUD frame) and must never throw; [FAMcooMode.sample] isolates failures anyway.
 */
interface FAMcooVehicleTelemetry {
    /**
     * Fills [state] with the current vehicle telemetry.
     *
     * @return `true` while the local player is piloting a vehicle with live telemetry.
     */
    fun sample(state: FAMcooVehicleState): Boolean
}
