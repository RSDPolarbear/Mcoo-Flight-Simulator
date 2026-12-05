package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/**
 * Keeps HiOre optional. The rest of the mod must never link against HiOre classes
 * unless the separate HiOre mod is installed.
 */
public final class HiOreSupport {
    private static final boolean PRESENT = FabricLoader.getInstance().isModLoaded("hiore");

    private HiOreSupport() {
    }

    public static boolean isAvailable() {
        return PRESENT;
    }

    public static Screen createSimpleScreen(Screen parent) {
        if (!PRESENT || Boolean.getBoolean("betterelytra.disableHiOre")) {
            return null;
        }
        try {
            return new HiOreSimpleScreen(parent);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("HiOre simple panel unavailable", throwable);
            return null;
        }
    }
}
