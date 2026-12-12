package ru.octol1ttle.flightassistant

import com.mojang.blaze3d.platform.InputConstants
import ru.octol1ttle.flightassistant.api.util.extensions.*
import net.minecraft.client.KeyMapping
import ru.octol1ttle.flightassistant.FlightAssistant.mc
import ru.octol1ttle.flightassistant.api.computer.ComputerBus
import ru.octol1ttle.flightassistant.config.FAConfig
import ru.octol1ttle.flightassistant.screen.FlightAssistantSetupScreen

object FAKeyMappings {
//? if >=1.21.9 {
    private val DEFAULT_CATEGORY = KeyMapping.Category.register(FlightAssistant.id("main"))
//?} else {
    /*private const val DEFAULT_CATEGORY = "key.category.flightassistant.main"
*///?}

//? if >=26.3 {
    // 26.3 moved input handling to SDL, so default keys are SDL scancodes
    private val KEYBOARD_INPUT = InputConstants.Type.KEYBOARD
    private const val KEY_KP_ENTER = org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_ENTER
    private const val KEY_CAPS_LOCK = org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_CAPSLOCK
    private const val KEY_LEFT_ALT = org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_LALT
    private const val KEY_KP_0 = org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_0
    private const val KEY_KP_DECIMAL = org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_PERIOD
    // Mcoo fork: Fly Me to the Mcoo binds its own free-look to this key by default, so it belongs
    // to the platform while piloting a vehicle (see isHoldingGlobalAutomationOverride).
    private const val KEY_FREE_LOOK = org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_LALT
//?} else {
    /*private val KEYBOARD_INPUT = InputConstants.Type.KEYSYM
    private const val KEY_KP_ENTER = org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER
    private const val KEY_CAPS_LOCK = org.lwjgl.glfw.GLFW.GLFW_KEY_CAPS_LOCK
    private const val KEY_LEFT_ALT = org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT
    private const val KEY_KP_0 = org.lwjgl.glfw.GLFW.GLFW_KEY_KP_0
    private const val KEY_KP_DECIMAL = org.lwjgl.glfw.GLFW.GLFW_KEY_KP_DECIMAL
    // Mcoo fork: Fly Me to the Mcoo binds its own free-look to this key by default, so it belongs
    // to the platform while piloting a vehicle (see isHoldingGlobalAutomationOverride).
    private const val KEY_FREE_LOOK = org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT
*///?}

    private val FREE_LOOK_KEY: InputConstants.Key = KEYBOARD_INPUT.getOrCreate(KEY_FREE_LOOK)

    internal val keyMappings: MutableList<KeyMapping> = ArrayList()

    lateinit var toggleEnabled: KeyMapping

    lateinit var openFlightAssistantSetup: KeyMapping

    lateinit var autopilotDisconnect: KeyMapping
    lateinit var globalAutomationOverride: KeyMapping

    lateinit var hideCurrentAlert: KeyMapping
    lateinit var showHiddenAlert: KeyMapping

    fun setup() {
        toggleEnabled = addKeyMapping("toggle_enabled", InputConstants.UNKNOWN.value)
        openFlightAssistantSetup = addKeyMapping("open_flightassistant_setup", KEY_KP_ENTER)

        autopilotDisconnect = addKeyMapping("autopilot_disconnect", KEY_CAPS_LOCK) // TODO: replace with "Toggle FD", "Toggle A/T", "Toggle AP"
        // Mcoo fork: left Alt used to be the default here, but the vehicle platform binds its
        // free-look to the same key. Leaving it unbound by default keeps the two features apart;
        // players who want the override can bind it to a free key (see isHoldingGlobalAutomationOverride).
        globalAutomationOverride = addKeyMapping("global_automation_override", InputConstants.UNKNOWN.value)

        hideCurrentAlert = addKeyMapping("hide_current_alert", KEY_KP_0)
        showHiddenAlert = addKeyMapping("show_hidden_alert", KEY_KP_DECIMAL)
    }

//? if >=1.21.9 {
    private fun addKeyMapping(translationKey: String, code: Int, category: KeyMapping.Category = DEFAULT_CATEGORY): KeyMapping {
        val keyBinding = KeyMapping("key.category.flightassistant.${category.id.path}.${translationKey}", KEYBOARD_INPUT, code, category)
//?} else {
    /*private fun addKeyMapping(translationKey: String, code: Int, category: String = DEFAULT_CATEGORY): KeyMapping {
        val keyBinding = KeyMapping("${category}.${translationKey}", KEYBOARD_INPUT, code, category)
*///?}
        keyMappings.add(keyBinding)
        return keyBinding
    }

    fun checkPressed(computers: ComputerBus) {
        while (toggleEnabled.consumeClick()) {
            FAConfig.global.modEnabled = !FAConfig.global.modEnabled
        }

        while (openFlightAssistantSetup.consumeClick()) {
            mc.execute {
                mc.setScreenSafe(FlightAssistantSetupScreen())
            }
        }

        while (autopilotDisconnect.consumeClick()) {
            if (!computers.autoflight.autopilot && !computers.autoflight.autopilotAlert) {
                computers.autoflight.setFlightDirectors(false)
            }
            computers.autoflight.setAutoPilot(false, alert = false)
        }

        while (hideCurrentAlert.consumeClick()) {
            computers.alert.hideCurrentAlert()
        }
        while (showHiddenAlert.consumeClick()) {
            computers.alert.showHiddenAlert()
        }
    }

    /**
     * Mcoo fork: the four manual-thrust keys were removed — while piloting a vehicle the
     * auto-thrust (or the platform's own throttle keys with the autopilot off) owns the engine, and
     * in elytra flight there is no thrust to command, so the keys did nothing.
     */
    fun isHoldingThrust(): Boolean {
        return false
    }

    /**
     * Mcoo fork: the "global automation override" key must never steal the vehicle platform's
     * free-look key. Fly Me to the Mcoo looks around with left Alt by default, and holding it used
     * to drop AP/AT every tick, so the player could not look around while the autopilot flew.
     *
     * While piloting a vehicle the override only counts when it is bound to some other key; a
     * player who deliberately keeps it on the platform key can still fly manually by switching
     * AP/AT off in the panel.
     */
    fun isHoldingGlobalAutomationOverride(): Boolean {
        if (!globalAutomationOverride.isDown) {
            return false
        }
        if (!FAMcooMode.fullData) {
            return true
        }
        return !globalAutomationOverride.matches(FREE_LOOK_KEY)
    }
}
