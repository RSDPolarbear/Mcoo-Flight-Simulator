package dev.betterelytra;

import com.mojang.blaze3d.platform.InputConstants;
import dev.betterelytra.callout.CalloutEngine;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.config.Defaults;
import dev.betterelytra.gui.BetterElytraScreen;
import dev.betterelytra.gui.HiOreSupport;
import dev.betterelytra.gui.HardcorePanelScreen;
import dev.betterelytra.hud.AirportDistanceHud;
import dev.betterelytra.map.TerrainSyncClient;
import dev.betterelytra.map.TerrainTileStore;
import dev.betterelytra.integration.BarrelRollBridge;
import dev.betterelytra.nav.NavDataStore;
import dev.betterelytra.flightplan.IlsController;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.integration.FlightAssistantControlBridge;
import dev.betterelytra.integration.ThrustStepController;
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
 * optional FlightAssistant / Do a Barrel Roll bridges.
 */
public final class BetterElytraFlightClient implements ClientModInitializer {
    private static BetterElytraConfig config;
    private static KeyMapping openMenuKey;
    private static KeyMapping ilsToggleKey;
    private static KeyMapping efbKey;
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
            Map.entry("key.category.flightassistant.main.toggle_enabled", GLFW.GLFW_KEY_KP_DIVIDE),
            Map.entry("key.category.flightassistant.main.open_flightassistant_setup", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.category.flightassistant.main.autopilot_disconnect", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.category.flightassistant.main.global_automation_override", GLFW.GLFW_KEY_LEFT_ALT),
            Map.entry("key.category.flightassistant.main.hide_current_alert", GLFW.GLFW_KEY_KP_0),
            Map.entry("key.category.flightassistant.main.show_hidden_alert", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.category.flightassistant.thrust.set_idle", GLFW.GLFW_KEY_LEFT),
            Map.entry("key.category.flightassistant.thrust.decrease_thrust", GLFW.GLFW_KEY_DOWN),
            Map.entry("key.category.flightassistant.thrust.increase_thrust", GLFW.GLFW_KEY_UP),
            Map.entry("key.category.flightassistant.thrust.set_toga", GLFW.GLFW_KEY_RIGHT),
            Map.entry("key.do_a_barrel_roll.toggle_enabled", GLFW.GLFW_KEY_KP_MULTIPLY),
            Map.entry("key.do_a_barrel_roll.pitch_up", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.pitch_down", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.yaw_left", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.yaw_right", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.roll_left", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.roll_right", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.thrust_forward", GLFW.GLFW_KEY_UNKNOWN),
            Map.entry("key.do_a_barrel_roll.thrust_backward", GLFW.GLFW_KEY_UNKNOWN));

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
        BarrelRollBridge.init();
        NavDataStore.initClient();
        PlanManager.loadCurrent();
        AirportDistanceHud.register();
        TerrainTileStore.reload();
        TerrainSyncClient.initClient();
        BarrelRollBridge.enforceStrippedConfig(config.bankingEnabled);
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

        CalloutEngine engine = new CalloutEngine(config);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            engine.tick(minecraft);
            IlsController.tick();
            ThrustStepController.tick(minecraft);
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
                BarrelRollBridge.suppressRemovedKeybinds();
            }
            while (openMenuKey.consumeClick()) {
                if (minecraft.gui.screen() == null && menuOpenCooldown <= 0) {
                    minecraft.setScreenAndShow(createConfiguredScreen(null));
                }
            }
            if (menuOpenCooldown > 0) {
                menuOpenCooldown--;
            }
            while (efbKey.consumeClick()) {
                if (minecraft.gui.screen() == null && efbOpenCooldown <= 0) {
                    minecraft.setScreenAndShow(new dev.betterelytra.gui.EfbScreen(null));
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
            openDebugScreen(minecraft);
        });

        BetterElytraFlight.LOGGER.info("[{}] ready", BetterElytraFlight.MOD_NAME);
    }

    public static net.minecraft.client.gui.screens.Screen createConfiguredScreen(net.minecraft.client.gui.screens.Screen parent) {
        if (config != null && "hardcore".equals(config.uiMode)) {
            return new HardcorePanelScreen(parent);
        }
        if (HiOreSupport.isAvailable() && !Boolean.getBoolean("betterelytra.disableHiOre")) {
            var hiOre = HiOreSupport.createSimpleScreen(parent);
            if (hiOre != null) {
                return hiOre;
            }
        }
        return new BetterElytraScreen(parent);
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
                case "plan" -> new dev.betterelytra.gui.FlightPlanMapScreen(null);
                case "profile" -> new dev.betterelytra.gui.FlightPlanProfileScreen(null, PlanManager.current());
                case "efb" -> new dev.betterelytra.gui.EfbScreen(null,
                        Integer.getInteger("betterelytra.debugEfbTab", 0));
                case "simple" -> new BetterElytraScreen(null, Integer.getInteger("betterelytra.debugPage", 0));
                case "hiore" -> HiOreSupport.createSimpleScreen(null);
                default -> {
                    if (config != null && "hardcore".equals(config.uiMode)) {
                        yield new HardcorePanelScreen(null);
                    }
                    yield new BetterElytraScreen(null, Integer.getInteger("betterelytra.debugPage", 0));
                }
            };
            BetterElytraFlight.LOGGER.info("debug screen '{}' -> {}", target, screen);
            if (screen != null) {
                minecraft.setScreenAndShow(screen);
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
