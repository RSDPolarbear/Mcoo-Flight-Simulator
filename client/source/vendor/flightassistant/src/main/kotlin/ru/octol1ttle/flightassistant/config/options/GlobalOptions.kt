package ru.octol1ttle.flightassistant.config.options

import dev.isxander.yacl3.config.v2.api.SerialEntry

class GlobalOptions {
    @SerialEntry
    var modEnabled: Boolean = true

    @SerialEntry
    var hudEnabled: Boolean = true

    @SerialEntry
    var safetyEnabled: Boolean = true

    @SerialEntry
    var automationsAllowedInOverlays: Boolean = false
}
