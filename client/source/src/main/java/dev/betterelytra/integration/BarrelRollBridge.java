package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;

/**
 * Reflective access to Do a Barrel Roll's plain-Java {@code ModConfig}.
 */
public final class BarrelRollBridge {
    private static final boolean PRESENT = FabricLoader.getInstance().isModLoaded("do_a_barrel_roll");

    private static boolean ready;
    private static Object config;
    private static Class<?> configClass;

    private BarrelRollBridge() {
    }

    public static boolean isPresent() {
        return PRESENT;
    }

    public static boolean isReady() {
        return ready;
    }

    public static void init() {
        if (!PRESENT) {
            return;
        }
        try {
            configClass = Class.forName("nl.enjarai.doabarrelroll.config.ModConfig");
            config = configClass.getField("INSTANCE").get(null);
            ready = config != null;
            if (ready) {
                BetterElytraFlight.LOGGER.info("Do a Barrel Roll integration ready");
            }
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Do a Barrel Roll integration unavailable", throwable);
        }
    }

    public static boolean getBoolean(String getter) {
        if (!ready) {
            return false;
        }
        try {
            return (Boolean) configClass.getMethod(getter).invoke(config);
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not call Do a Barrel Roll {}", getter, exception);
            return false;
        }
    }

    public static void setBoolean(String setter, boolean value) {
        if (!ready) {
            return;
        }
        try {
            configClass.getMethod(setter, boolean.class).invoke(config, value);
            save();
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not call Do a Barrel Roll {}", setter, exception);
        }
    }

    public static double getDouble(String getter) {
        if (!ready) {
            return 0.0;
        }
        try {
            return (Double) configClass.getMethod(getter).invoke(config);
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not call Do a Barrel Roll {}", getter, exception);
            return 0.0;
        }
    }

    public static void setDouble(String setter, double value) {
        if (!ready) {
            return;
        }
        try {
            configClass.getMethod(setter, double.class).invoke(config, value);
            save();
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not call Do a Barrel Roll {}", setter, exception);
        }
    }

    public static void save() {
        if (!ready) {
            return;
        }
        try {
            configClass.getMethod("save").invoke(config);
        } catch (ReflectiveOperationException exception) {
            BetterElytraFlight.LOGGER.warn("Could not save Do a Barrel Roll config", exception);
        }
    }

    /**
     * Forces the stripped Do a Barrel Roll configuration: only camera roll, banking and
     * sensitivity remain. Thrusting, the horizon widget, momentum mouse, easter eggs and the
     * automatic aids are switched off on every launch. Thrusting is therefore unavailable,
     * leaving vanilla firework propulsion as the only way to accelerate.
     */
    public static void enforceStrippedConfig(boolean bankingEnabled) {
        if (!ready) {
            return;
        }
        setBoolean("setEnableBanking", bankingEnabled);
        setBoolean("setSimulateControlSurfaceEfficacy", false);
        setBoolean("setAutomaticRighting", false);
        setBoolean("setEnableThrust", false);
        setBoolean("setShowHorizon", false);
        setBoolean("setMomentumBasedMouse", false);
        setBoolean("setShowMomentumWidget", false);
        setBoolean("setEnableEasterEggs", false);
        save();
    }

    /**
     * Unbinds DaBR's "open config" and "toggle thrust" keys so the removed server/thrust
     * options are not reachable from the vanilla controls screen either. Runs once per launch.
     */
    public static void suppressRemovedKeybinds() {
        if (!PRESENT) {
            return;
        }
        try {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            boolean changed = false;
            for (net.minecraft.client.KeyMapping mapping : minecraft.options.keyMappings) {
                String name = mapping.getName();
                if (name.equals("key.do_a_barrel_roll.open_config") || name.equals("key.do_a_barrel_roll.toggle_thrust")) {
                    if (!mapping.isUnbound()) {
                        mapping.setKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                                .getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN));
                        changed = true;
                    }
                }
            }
            if (changed) {
                net.minecraft.client.KeyMapping.resetMapping();
                minecraft.options.save();
            }
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not suppress removed Do a Barrel Roll keybinds", throwable);
        }
    }
}
