package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.callout.CalloutSounds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.sounds.SoundEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * All FlightAssistant access is reflective on purpose: the mod is optional, and we do not
 * want a hard compile-time dependency on its (Kotlin, internal) config classes.
 */
public final class FlightAssistantBridge {
    /**
     * FlightAssistant is flattened into this jar since 26.9.0, so its mod id is gone.
     * Detect the classes instead of a mod container.
     */
    private static final boolean PRESENT = classPresent("ru.octol1ttle.flightassistant.FlightAssistant");

    private static boolean ready;
    private static Object faConfig;
    private static Field globalHandlerField;
    private static Field safetyHandlerField;
    private static Boolean lastModEnabled;
    private static Boolean lastHudEnabled;
    private static Boolean lastSafetyEnabled;

    private static final Map<String, Object> ORIGINAL_ALERT_SOUNDS = new HashMap<>();

    private FlightAssistantBridge() {
    }

    public static boolean isPresent() {
        return PRESENT;
    }

    private static boolean classPresent(String name) {
        try {
            Class.forName(name, false, FlightAssistantBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isReady() {
        return ready;
    }

    public static void init() {
        if (!PRESENT) {
            return;
        }
        try {
            Class<?> configClass = Class.forName("ru.octol1ttle.flightassistant.config.FAConfig");
            faConfig = configClass.getField("INSTANCE").get(null);
            globalHandlerField = configClass.getDeclaredField("GLOBAL_HANDLER");
            globalHandlerField.setAccessible(true);
            safetyHandlerField = configClass.getDeclaredField("SAFETY_HANDLER");
            safetyHandlerField.setAccessible(true);
            ready = currentGlobalOptions() != null && currentSafetyOptions() != null;
            if (ready) {
                BetterElytraFlight.LOGGER.info("FlightAssistant integration ready");
            }
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("FlightAssistant integration unavailable", throwable);
        }
    }

    /**
     * YACL's {@code ConfigClassHandler.load()} replaces its stored instance, and FlightAssistant
     * calls {@code FAConfig.load()} from its own client initializer. Resolving the instance on
     * every access avoids writing to a stale object when our initializer runs first.
     */
    private static Object currentGlobalOptions() throws ReflectiveOperationException {
        return instanceOf(globalHandlerField.get(null));
    }

    private static Object currentSafetyOptions() throws ReflectiveOperationException {
        return instanceOf(safetyHandlerField.get(null));
    }

    private static Object instanceOf(Object handler) throws ReflectiveOperationException {
        if (handler == null) {
            return null;
        }
        Method instance = handler.getClass().getMethod("instance");
        return instance.invoke(handler);
    }

    public static boolean getGlobalBoolean(String name) {
        if (!ready) {
            return false;
        }
        try {
            return readBoolean(currentGlobalOptions(), name);
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not read FlightAssistant option {}", name, exception);
            return false;
        }
    }

    public static void setGlobalBoolean(String name, boolean value) {
        if (!ready) {
            return;
        }
        try {
            Object options = currentGlobalOptions();
            writeBoolean(options, name, value);
            save();
            if (Boolean.getBoolean("betterelytra.debugLog")) {
                BetterElytraFlight.LOGGER.info("FA option {} = {} ({})", name, value, options);
            }
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not write FlightAssistant option {}", name, exception);
        }
    }

    public static float getAlertVolume() {
        if (!ready) {
            return 1.0f;
        }
        try {
            Object options = currentSafetyOptions();
            Field field = options.getClass().getDeclaredField("alertVolume");
            field.setAccessible(true);
            return field.getFloat(options);
        } catch (ReflectiveOperationException exception) {
            return 1.0f;
        }
    }

    public static void setAlertVolume(float volume) {
        if (!ready) {
            return;
        }
        try {
            Object options = currentSafetyOptions();
            Field field = options.getClass().getDeclaredField("alertVolume");
            field.setAccessible(true);
            field.setFloat(options, volume);
            save();
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not write FlightAssistant alert volume", exception);
        }
    }

    private static boolean readBoolean(Object holder, String name) throws ReflectiveOperationException {
        Field field = holder.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.getBoolean(holder);
    }

    private static void writeBoolean(Object holder, String name, boolean value) throws ReflectiveOperationException {
        Field field = holder.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.setBoolean(holder, value);
    }

    public static void save() {
        if (!ready || faConfig == null) {
            return;
        }
        try {
            Method save = faConfig.getClass().getMethod("save");
            save.invoke(faConfig);
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not save FlightAssistant config", exception);
        }
    }

    /**
     * FlightAssistant's own toggle key changes {@code modEnabled} in memory without
     * calling {@code FAConfig.save()}. Watch the three global switches and write them
     * back when they change, so a restart restores the player's last state.
     */
    public static void tickPersistence() {
        if (!ready) {
            return;
        }
        try {
            boolean modEnabled = readBoolean(currentGlobalOptions(), "modEnabled");
            boolean hudEnabled = readBoolean(currentGlobalOptions(), "hudEnabled");
            boolean safetyEnabled = readBoolean(currentGlobalOptions(), "safetyEnabled");
            if (lastModEnabled == null) {
                lastModEnabled = modEnabled;
                lastHudEnabled = hudEnabled;
                lastSafetyEnabled = safetyEnabled;
                return;
            }
            if (modEnabled != lastModEnabled || hudEnabled != lastHudEnabled || safetyEnabled != lastSafetyEnabled) {
                lastModEnabled = modEnabled;
                lastHudEnabled = hudEnabled;
                lastSafetyEnabled = safetyEnabled;
                save();
                if (Boolean.getBoolean("betterelytra.debugLog")) {
                    BetterElytraFlight.LOGGER.info("FA switches persisted: mod={} hud={} safety={}",
                            modEnabled, hudEnabled, safetyEnabled);
                }
            }
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not persist FlightAssistant switches", exception);
        }
    }

    /**
     * Swaps the sound events of FlightAssistant's stall / pull-up alerts for the Airbus samples.
     * Visual alerts, protections and timing stay untouched.
     */
    public static void setAirbusAlertSounds(boolean enabled) {
        if (!ready) {
            return;
        }
        try {
            Class<?> alertDataClass = Class.forName("ru.octol1ttle.flightassistant.api.alert.AlertData");
            Field soundField = alertDataClass.getDeclaredField("soundEvent");
            soundField.setAccessible(true);
            swap(alertDataClass, soundField, "FULL_STALL", CalloutSounds.STALL, enabled);
            swap(alertDataClass, soundField, "PULL_UP", CalloutSounds.PULL_UP, enabled);
            BetterElytraFlight.LOGGER.info("FlightAssistant alert sounds: Airbus samples {}", enabled ? "enabled" : "disabled");
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not replace FlightAssistant alert sounds", throwable);
        }
    }

    private static void swap(Class<?> alertDataClass, Field soundField, String fieldName, SoundEvent replacement, boolean enabled)
            throws ReflectiveOperationException {
        Field dataField = alertDataClass.getDeclaredField(fieldName);
        dataField.setAccessible(true);
        Object data = dataField.get(null);
        if (data == null) {
            return;
        }
        if (enabled) {
            ORIGINAL_ALERT_SOUNDS.putIfAbsent(fieldName, soundField.get(data));
            soundField.set(data, replacement);
            if (soundField.get(data) != replacement) {
                throw new IllegalStateException("could not replace sound event of " + fieldName);
            }
        } else {
            Object original = ORIGINAL_ALERT_SOUNDS.get(fieldName);
            if (original != null) {
                soundField.set(data, original);
            }
        }
    }

    /**
     * Compatibility entry point for FlightAssistant's former standalone settings page. Since
     * 26.18.0 its settings live inside the simple panel ("飞行辅助 > 通用"), so this deep-links
     * there when HiOre is available and only falls back to FlightAssistant's own screen without
     * HiOre.
     */
    public static Screen createConfigScreen(Screen parent) {
        if (!PRESENT) {
            return null;
        }
        Screen simple = dev.betterelytra.gui.HiOreSupport.createSimpleScreen(parent, 0, 0);
        if (simple != null) {
            return simple;
        }
        try {
            Class<?> screenClass = Class.forName("ru.octol1ttle.flightassistant.config.FAConfigScreen");
            Object instance = screenClass.getField("INSTANCE").get(null);
            Method generate = screenClass.getMethod("generate", Screen.class);
            return (Screen) generate.invoke(instance, parent);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not open FlightAssistant config screen", throwable);
            return null;
        }
    }

    public static Screen createSetupScreen() {
        if (!PRESENT) {
            return null;
        }
        try {
            Class<?> screenClass = Class.forName("ru.octol1ttle.flightassistant.screen.FlightAssistantSetupScreen");
            return (Screen) screenClass.getConstructor().newInstance();
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not open FlightAssistant panel", throwable);
            return null;
        }
    }
}
