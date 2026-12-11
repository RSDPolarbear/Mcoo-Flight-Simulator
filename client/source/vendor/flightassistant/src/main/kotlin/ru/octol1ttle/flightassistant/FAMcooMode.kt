package ru.octol1ttle.flightassistant

/**
 * Mcoo fork: selects where the HUD gets its data from.
 *
 * - `false` (default): basic mode. Player-derived readings only; the HUD works on foot
 *   and while gliding without Fly Me to the Mcoo.
 * - `true`: full mode. Fly Me to the Mcoo vehicle telemetry feeds the complete
 *   FlightAssistant instrument set. Enabled once the vehicle mod exposes R10
 *   (persistent attitude API + camera roll).
 */
object FAMcooMode {
    @JvmStatic
    var fullData: Boolean = false
}
