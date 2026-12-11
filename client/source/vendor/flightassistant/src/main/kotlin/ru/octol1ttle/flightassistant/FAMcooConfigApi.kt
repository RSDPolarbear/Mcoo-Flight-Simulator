package ru.octol1ttle.flightassistant

import ru.octol1ttle.flightassistant.config.FAConfig
import ru.octol1ttle.flightassistant.config.options.GlobalOptions
import ru.octol1ttle.flightassistant.config.options.SafetyOptions

/**
 * Mcoo fork: public bridge for the HiOre settings screen in the parent mod.
 * FAConfig keeps its YACL-backed instances; this object only exposes them and saves.
 */
object FAMcooConfigApi {
    @JvmStatic
    fun global(): GlobalOptions = FAConfig.global

    @JvmStatic
    fun safety(): SafetyOptions = FAConfig.safetyConfig

    @JvmStatic
    fun save() = FAConfig.save()
}
