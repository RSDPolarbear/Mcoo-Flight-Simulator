package ru.octol1ttle.flightassistant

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
        return active
    }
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
