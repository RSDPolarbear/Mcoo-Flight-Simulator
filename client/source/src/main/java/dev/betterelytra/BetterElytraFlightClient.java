package dev.betterelytra;

import com.mojang.blaze3d.platform.InputConstants;
import dev.betterelytra.callout.CalloutEngine;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.config.Defaults;
import dev.betterelytra.gui.HiOreSupport;
import dev.betterelytra.gui.HardcorePanelScreen;
import dev.betterelytra.gui.ScreenSwitch;
import dev.betterelytra.hud.AirportDistanceHud;
import dev.betterelytra.map.TerrainSyncClient;
import dev.betterelytra.map.TerrainTileStore;
import dev.betterelytra.nav.NavDataStore;
import dev.betterelytra.flightplan.IlsController;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.integration.FlightAssistantControlBridge;
import dev.betterelytra.integration.FmtmTelemetryBridge;
import dev.betterelytra.keybind.KeyCombos;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/**
 * Client entry point. Wires up the callout engine, the settings keybind and the
 * optional FlightAssistant bridge.
 */
public final class BetterElytraFlightClient implements ClientModInitializer {
    private static BetterElytraConfig config;
    private static KeyMapping openMenuKey;
    private static KeyMapping ilsToggleKey;
    private static KeyMapping efbKey;
    private static KeyMapping hudToggleKey;
    private static int debugTicks;
    private static boolean debugOpened;
    private static boolean keybindsSuppressed;
    private static boolean controlBridgeInitialized;
    private static int menuOpenCooldown;
    private static int efbOpenCooldown;

    /**
     * Keybinds applied to untouched keys on a fresh install. Customised keys are never
     * overwritten (we check {@link KeyMapping#isDefault()} first).
     */
    private static final Map<String, Integer> KEY_DEFAULTS = Map.ofEntries(
            Map.entry("key.better_elytra_flight.open_menu", GLFW.GLFW_KEY_I),
            Map.entry("key.better_elytra_flight.open_efb", GLFW.GLFW_KEY_O),
            Map.entry("key.better_elytra_flight.toggle_ils", GLFW.GLFW_KEY_KP_1),
            Map.entry("key.better_elytra_flight.toggle_hud", GLFW.GLFW_KEY_H),
            Map.entry("key.category.flightassistant.main.toggle_enabled", GLFW.GLFW_KEY_KP_DIVIDE),
            Map.entry("key.category.flightassistant.main.open_flightassistant_setup", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.category.flightassistant.main.autopilot_disconnect", GLFW.GLFW_KEY_UNKNOWN),
            // 26.14.3: left Alt belongs to the vehicle platform's free look, so FlightAssistant's
            // manual-takeover override ships unbound instead of fighting it for the same key.
            Map.entry("key.category.flightassistant.main.global_automation_override", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.category.flightassistant.main.hide_current_alert", GLFW.GLFW_KEY_KP_0),
            Map.entry("key.category.flightassistant.main.show_hidden_alert", GLFW.GLFW_KEY_UNKNOWN));

    public static BetterElytraConfig config() {
        return config;
    }

    public static KeyMapping openMenuKey() {
        return openMenuKey;
    }

    public static KeyMapping ilsToggleKey() {
        return ilsToggleKey;
    }

    public static KeyMapping efbKey() {
        return efbKey;
    }

    public static KeyMapping hudToggleKey() {
        return hudToggleKey;
    }

    /** True when the pressed key is the configured single-key EFB toggle. */
    public static boolean isEfbKey(int key) {
        if (efbKey == null) {
            return false;
        }
        return KeyMappingHelper.getBoundKeyOf(efbKey).getValue() == key;
    }

    /** Prevents a closing keypress from being consumed as a fresh EFB open click. */
    public static void suppressEfbOpen() {
        efbOpenCooldown = 3;
    }

    /** True when the pressed key is the configured single-key menu toggle. */
    public static boolean isMenuToggleKey(int key) {
        if (openMenuKey == null) {
            return false;
        }
        return KeyMappingHelper.getBoundKeyOf(openMenuKey).getValue() == key;
    }

    /** Prevents a closing keypress from being consumed as a fresh open click on the next tick. */
    public static void suppressMenuOpen() {
        menuOpenCooldown = 3;
    }

    @Override
    public void onInitializeClient() {
        Defaults.seed();
        config = BetterElytraConfig.load();

        FlightAssistantBridge.init();
        // Optional: Fly Me to the Mcoo telemetry feeds the full-data HUD while the player pilots one
        // of its vehicles. Without the mod (or with an old build) the HUD stays in basic mode.
        FmtmTelemetryBridge.init();
        NavDataStore.initClient();
        PlanManager.loadCurrent();
        AirportDistanceHud.register();
        TerrainTileStore.reload();
        TerrainSyncClient.initClient();
        if (config.airbusAlertSounds) {
            FlightAssistantBridge.setAirbusAlertSounds(true);
        }

        KeyMapping.Category category = KeyMapping.Category.register(BetterElytraFlight.id("main"));
        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.better_elytra_flight.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_I,
                category));
        ilsToggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.better_elytra_flight.toggle_ils",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_KP_1,
                category));
        efbKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.better_elytra_flight.open_efb",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                category));
        hudToggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.better_elytra_flight.toggle_hud",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                category));

        CalloutEngine engine = new CalloutEngine(config);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            engine.tick(minecraft);
            IlsController.tick();
            if (!controlBridgeInitialized) {
                // FlightAssistant registers its computers on CLIENT_STARTED, after our initializer.
                controlBridgeInitialized = true;
                FlightAssistantControlBridge.init();
            }
            FlightAssistantBridge.tickPersistence();
            if (!keybindsSuppressed) {
                keybindsSuppressed = true;
                applyKeybindDefaults(minecraft);
                KeyCombos.applyAll(minecraft);
            }
            while (openMenuKey.consumeClick()) {
                if (minecraft.gui.screen() == null && menuOpenCooldown <= 0) {
                    ScreenSwitch.show(minecraft, createConfiguredScreen(null));
                }
            }
            if (menuOpenCooldown > 0) {
                menuOpenCooldown--;
            }
            while (efbKey.consumeClick()) {
                if (minecraft.gui.screen() == null && efbOpenCooldown <= 0) {
                    ScreenSwitch.show(minecraft, new dev.betterelytra.gui.EfbScreen(null));
                }
            }
            if (efbOpenCooldown > 0) {
                efbOpenCooldown--;
            }
            while (ilsToggleKey.consumeClick()) {
                if (minecraft.gui.screen() == null) {
                    IlsController.setEnabled(!IlsController.isEnabled());
                }
            }
            while (hudToggleKey.consumeClick()) {
                // Same switch the panels expose: FlightAssistant's global HUD flag, persisted.
                if (minecraft.gui.screen() == null && FlightAssistantBridge.isReady()) {
                    FlightAssistantBridge.setGlobalBoolean("hudEnabled",
                            !FlightAssistantBridge.getGlobalBoolean("hudEnabled"));
                }
            }
            openDebugScreen(minecraft);
            if ("hub".equals(System.getProperty("betterelytra.debugOpen"))) {
                dev.betterelytra.gui.DebugShot.maybeTake("hub");
            }
        });

        HiOreSupport.registerSwitcherEntry();
        BetterElytraFlight.LOGGER.info("[{}] ready", BetterElytraFlight.MOD_NAME);
    }

    public static net.minecraft.client.gui.screens.Screen createConfiguredScreen(net.minecraft.client.gui.screens.Screen parent) {
        if (config != null && "hardcore".equals(config.uiMode)) {
            return new HardcorePanelScreen(parent);
        }
        var hiOre = HiOreSupport.createSimpleScreen(parent);
        if (hiOre != null) {
            return hiOre;
        }
        return new HardcorePanelScreen(parent);
    }

    private static void applyKeybindDefaults(Minecraft minecraft) {
        boolean changed = false;
        for (KeyMapping mapping : minecraft.options.keyMappings) {
            if ("key.category.flightassistant.main.open_flightassistant_setup".equals(mapping.getName())) {
                if (!KeyMappingHelper.getBoundKeyOf(mapping).equals(InputConstants.UNKNOWN)) {
                    mapping.setKey(InputConstants.UNKNOWN);
                    changed = true;
                }
                continue;
            }
            Integer code = KEY_DEFAULTS.get(mapping.getName());
            if (code == null || !mapping.isDefault()) {
                continue;
            }
            InputConstants.Key desired = InputConstants.Type.KEYSYM.getOrCreate(code);
            if (!KeyMappingHelper.getBoundKeyOf(mapping).equals(desired)) {
                mapping.setKey(desired);
                changed = true;
            }
        }
        if (changed) {
            KeyMapping.resetMapping();
            minecraft.options.save();
            BetterElytraFlight.LOGGER.info("Applied bundled default keybinds");
        }
    }

    private static void openDebugScreen(net.minecraft.client.Minecraft minecraft) {
        String target = System.getProperty("betterelytra.debugOpen");
        if (target == null || debugOpened) {
            return;
        }
        if (++debugTicks > 60 && minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
            debugOpened = true;
            if ("sounds".equals(target)) {
                logSoundResolution(minecraft);
                return;
            }
            net.minecraft.client.gui.screens.Screen screen = switch (target) {
                case "fa" -> FlightAssistantBridge.createConfigScreen(null);
                case "fapanel" -> FlightAssistantBridge.createSetupScreen();
                case "hardcore" -> new HardcorePanelScreen(null);
                case "hub" -> {
                    dev.hiore.adapter262.HiOreModHubScreen.open(null);
                    yield null;
                }
                case "plan" -> new dev.betterelytra.gui.FlightPlanMapScreen(null);
                case "profile" -> new dev.betterelytra.gui.FlightPlanProfileScreen(null, PlanManager.current());
                case "efb" -> new dev.betterelytra.gui.EfbScreen(null,
                        Integer.getInteger("betterelytra.debugEfbTab", 0));
                case "simple" -> HiOreSupport.createSimpleScreen(null);
                case "hiore" -> HiOreSupport.createSimpleScreen(null);
                default -> createConfiguredScreen(null);
            };
            BetterElytraFlight.LOGGER.info("debug screen '{}' -> {}", target, screen);
            if (screen != null) {
                ScreenSwitch.show(minecraft, screen);
            }
        }
    }

    private static void logSoundResolution(net.minecraft.client.Minecraft minecraft) {
        for (int threshold : dev.betterelytra.callout.CalloutHeights.VALUES) {
            net.minecraft.resources.Identifier id = BetterElytraFlight.id(Integer.toString(threshold));
            BetterElytraFlight.LOGGER.info("sound {} -> {}", id, minecraft.getSoundManager().getSoundEvent(id));
        }
        for (String name : new String[]{"stall", "pull_up", "panel_switch"}) {
            net.minecraft.resources.Identifier id = BetterElytraFlight.id(name);
            BetterElytraFlight.LOGGER.info("sound {} -> {}", id, minecraft.getSoundManager().getSoundEvent(id));
        }
    }
}
