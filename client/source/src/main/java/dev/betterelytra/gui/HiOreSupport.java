package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import dev.hiore.adapter262.HiOreModCatalog;
import dev.hiore.adapter262.HiOreScreenRegistry;
import dev.hiore.components.LiteralText;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Keeps HiOre optional. The rest of the mod must never link against HiOre classes
 * unless the separate HiOre mod is installed.
 */
public final class HiOreSupport {
    /** Stable id for the HiOre cross-mod screen switcher (E6). */
    public static final String SCREEN_ID = "elytra_flight_simulator:panel";
    /** Fabric metadata icon, reused by HiOre's public texture-icon path in the switcher drawer. */
    private static final String MOD_ICON_TEXTURE = "elytra_flight_simulator:icon.png";

    private static final boolean PRESENT = FabricLoader.getInstance().isModLoaded("hiore");

    private HiOreSupport() {
    }

    public static boolean isAvailable() {
        return PRESENT;
    }

    public static Screen createSimpleScreen(Screen parent) {
        return createSimpleScreen(parent, 0, 0);
    }

    /**
     * Opens the simple panel on a specific top-level tab and FlightAssistant sub-tab. Used by
     * FlightAssistant's former standalone settings entry points, which now deep-link to
     * "飞行辅助 > 通用".
     */
    public static Screen createSimpleScreen(Screen parent, int initialTab, int initialFaTab) {
        if (!PRESENT || Boolean.getBoolean("betterelytra.disableHiOre")) {
            return null;
        }
        try {
            return new HiOreSimpleScreen(parent, initialTab, initialFaTab);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("HiOre simple panel unavailable", throwable);
            return null;
        }
    }

    /**
     * Simple panel that opens the HiOre cross-mod drawer as soon as it is mounted. The hardcore
     * panel uses this for its top-left hamburger: HiOre's drawer needs a mounted HiOre scene, so
     * the menu is shown on the simple panel with the hardcore panel as the parent.
     */
    public static Screen createSimpleScreenWithModMenu(Screen parent) {
        if (!PRESENT || Boolean.getBoolean("betterelytra.disableHiOre")) {
            return null;
        }
        try {
            return new HiOreSimpleScreen(parent, true);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("HiOre simple panel unavailable", throwable);
            return null;
        }
    }

    /**
     * Publishes the simple panel to HiOre's cross-mod screen registry. Other HiOre-based mods
     * can then jump to this panel from their own switcher, and we can jump to them.
     */
    public static void registerSwitcherEntry() {
        if (!PRESENT) {
            return;
        }
        try {
            HiOreScreenRegistry.register(new HiOreScreenRegistry.Entry(
                    SCREEN_ID,
                    new LiteralText("Mcoo Flight Simulator"),
                    null,
                    MOD_ICON_TEXTURE,
                    100,
                    null,
                    HiOreSupport::openFromSwitcher));
            HiOreModCatalog.registerLauncher("elytra_flight_simulator", HiOreSupport::openFromSwitcher);
            BetterElytraFlight.LOGGER.info("HiOre screen registry entry: {}", SCREEN_ID);
            BetterElytraFlight.LOGGER.info("HiOre mod hub launcher registered: elytra_flight_simulator");
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("HiOre screen registry entry unavailable", throwable);
        }
    }

    private static void openFromSwitcher() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen current = minecraft.gui.screen();
        if (current instanceof HiOreSimpleScreen) {
            return;
        }
        // Open without a parent: the calling screen belongs to another HiOre mod, and HiOre has
        // already unmounted it by the time this panel closes. Re-showing that stale screen object
        // is not supported by every mod (FMTM's garage remounts an empty scene), which caused an
        // empty screen to appear and required a second ESC. Closing goes straight back to the game.
        ScreenSwitch.show(minecraft, new HiOreSimpleScreen(null));
    }
}
