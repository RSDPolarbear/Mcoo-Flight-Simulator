package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.gui.vue.SimplePanelAotScene;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.hiore.adapter262.HiOreModHubScreen;
import dev.hiore.adapter262.HiOreScreen;
import dev.hiore.adapter262.OreGuiScale;
import dev.hiore.api.FitPolicy;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.IWidgetFactory;
import dev.hiore.components.KeyConflictPolicy;
import dev.hiore.components.LabelOverflow;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreKeybind;
import dev.hiore.components.OreLabel;
import dev.hiore.components.OreWidget;
import dev.hiore.components.layout.OreLayoutGroup;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * Main settings panel, rebuilt on HiOre 2.0 with a Vue 3 AOT page (Modern theme).
 */
public final class HiOreSimpleScreen extends HiOreScreen {
    private static final int CONTENT_WIDTH =
            SizeToken.HUB_WIDTH.value() - Space.LG.value() * 2;

    private final Screen parent;
    private final BetterElytraConfig config;
    private final SimplePanelAotScene page;
    private boolean modMenuPending;

    public HiOreSimpleScreen(Screen parent) {
        this(parent, false);
    }

    public HiOreSimpleScreen(Screen parent, boolean openModMenuOnMount) {
        this(parent, createPage(parent), openModMenuOnMount);
    }

    private HiOreSimpleScreen(Screen parent, SimplePanelAotScene page, boolean openModMenuOnMount) {
        super(Component.translatable("screen.better_elytra_flight.title"), parent,
                page.scene().withFit(FitPolicy.NONE, Space.NONE));
        this.parent = parent;
        this.config = BetterElytraFlightClient.config();
        this.page = page;
        this.modMenuPending = openModMenuOnMount;
    }

    private static SimplePanelAotScene createPage(Screen parent) {
        BetterElytraConfig config = BetterElytraFlightClient.config();
        boolean faReady = FlightAssistantBridge.isReady();
        SimplePanelAotScene page = new SimplePanelAotScene(
                faReady,
                faReady && FlightAssistantBridge.getGlobalBoolean("modEnabled"),
                faReady && FlightAssistantBridge.getGlobalBoolean("hudEnabled"),
                faReady && FlightAssistantBridge.getGlobalBoolean("safetyEnabled"),
                faReady ? FlightAssistantBridge.getAlertVolume() : 1.0f,
                config.enabled,
                (float) config.volume,
                config.isCalloutEnabled(100),
                config.isCalloutEnabled(50),
                config.isCalloutEnabled(40),
                config.isCalloutEnabled(30),
                config.isCalloutEnabled(20),
                config.isCalloutEnabled(10),
                config.isCalloutEnabled(5),
                config.airbusAlertSounds && faReady,
                modVersion(),
                Integer.getInteger("betterelytra.debugSimpleTab", 0),
                new PanelHost(parent));
        page.slot("keybinds", HiOreSimpleScreen::buildKeybindPane);
        return page;
    }

    @Override
    protected void init() {
        super.init();
        if (Boolean.getBoolean("betterelytra.debugLog")) {
            BetterElytraFlight.LOGGER.info("simple panel init: screen={}x{} ore={}x{}",
                    this.width, this.height, OreGuiScale.width(), OreGuiScale.height());
            BetterElytraFlight.LOGGER.info("simple panel window: fb={}x{} guiScale={}",
                    Minecraft.getInstance().getWindow().getWidth(),
                    Minecraft.getInstance().getWindow().getHeight(),
                    Minecraft.getInstance().getWindow().getGuiScale());
            BetterElytraFlight.LOGGER.info("simple panel scene: transparent={} fit={} root={}",
                    this.page.scene().transparentRoot(), this.page.scene().fitPolicy(),
                    host() == null ? "no-host" : host().scene().root().getClass().getSimpleName());
        }
        if (this.modMenuPending) {
            this.modMenuPending = false;
            if (host() != null && host().isMounted()) {
                Minecraft.getInstance().execute(() -> {
                    if (host() != null && host().isMounted()) {
                        host().openModSwitcher(HiOreSupport.SCREEN_ID);
                    }
                });
            }
        }
        syncPage();
    }

    @Override
    public void tick() {
        super.tick();
        syncPage();
        DebugShot.maybeTake("simple");
    }

    private void syncPage() {
        if (host() != null && host().isMounted()) {
            this.page.sync(host().scene().tree());
        }
    }

    @Override
    public void onClose() {
        this.config.save();
        if (this.host() != null) {
            this.host().unmount();
        }
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer("elytra_flight_simulator")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private static OreWidget buildKeybindPane(ComponentContext context) {
        OreLayoutGroup columns = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        columns.style().width(CONTENT_WIDTH).gap(Space.SM.value()).alignItems(LayoutStyle.Align.START);
        OreLayoutGroup left = new OreLayoutGroup(context, LayoutStyle.Direction.COLUMN);
        left.style().gap(Space.SM.value()).flexGrow(1f);
        OreLayoutGroup right = new OreLayoutGroup(context, LayoutStyle.Direction.COLUMN);
        right.style().gap(Space.SM.value()).flexGrow(1f);
        List<KeyMapping> mappings = visibleKeybinds();
        int half = (mappings.size() + 1) / 2;
        for (int i = 0; i < half; i++) {
            addKeybind(context, left, mappings.get(i));
        }
        for (int i = half; i < mappings.size(); i++) {
            addKeybind(context, right, mappings.get(i));
        }
        columns.addChild(left);
        columns.addChild(right);

        return columns;
    }

    private static void addKeybind(ComponentContext context, OreLayoutGroup column, KeyMapping mapping) {
        int code = KeyMappingHelper.getBoundKeyOf(mapping).getValue();
        int width = (CONTENT_WIDTH - Space.SM.value()) / 2;
        OreLabel label = new OreLabel(context,
                new LiteralText(Component.translatable(mapping.getName()).getString()),
                TypeRole.CAPTION, LabelOverflow.ELLIPSIS, width);
        label.style().width(width);
        OreKeybind keybind = new OreKeybind(context, KeyConflictPolicy.WARN);
        keybind.style().width(width);
        keybind.setKeyCode(code);
        keybind.setOnChanged(newCode -> {
            mapping.setKey(InputConstants.Type.KEYSYM.getOrCreate(newCode));
            KeyMapping.resetMapping();
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null) {
                minecraft.options.save();
            }
        });
        column.addChild(label);
        column.addChild(keybind);
    }

    private static List<KeyMapping> visibleKeybinds() {
        List<KeyMapping> mappings = new ArrayList<>();
        if (BetterElytraFlightClient.openMenuKey() != null) {
            mappings.add(BetterElytraFlightClient.openMenuKey());
        }
        if (BetterElytraFlightClient.hudToggleKey() != null) {
            mappings.add(BetterElytraFlightClient.hudToggleKey());
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            for (KeyMapping mapping : minecraft.options.keyMappings) {
                if (mapping.getName().startsWith("key.category.flightassistant.")
                        && !isHiddenKeybind(mapping.getName())) {
                    mappings.add(mapping);
                }
            }
        }
        return mappings;
    }

    private static boolean isHiddenKeybind(String name) {
        return "key.category.flightassistant.main.open_flightassistant_setup".equals(name)
                || "key.category.flightassistant.main.autopilot_disconnect".equals(name)
                || "key.category.flightassistant.main.hide_current_alert".equals(name)
                || "key.category.flightassistant.main.show_hidden_alert".equals(name)
                || "key.category.flightassistant.main.global_automation_override".equals(name)
                || "key.better_elytra_flight.toggle_ils".equals(name);
    }

    private static final class PanelHost implements SimplePanelAotScene.Host {
        private final Screen parent;

        private PanelHost(Screen parent) {
            this.parent = parent;
        }

        private static BetterElytraConfig config() {
            return BetterElytraFlightClient.config();
        }

        @Override
        public void setFaEnabled(boolean value) {
            FlightAssistantBridge.setGlobalBoolean("modEnabled", value);
        }

        @Override
        public void setFaHud(boolean value) {
            FlightAssistantBridge.setGlobalBoolean("hudEnabled", value);
        }

        @Override
        public void setFaSafety(boolean value) {
            FlightAssistantBridge.setGlobalBoolean("safetyEnabled", value);
        }

        @Override
        public void setFaVolume(float value) {
            FlightAssistantBridge.setAlertVolume(value);
        }

        @Override
        public void setCalloutsEnabled(boolean value) {
            BetterElytraConfig config = config();
            config.enabled = value;
            config.save();
        }

        @Override
        public void setCalloutVolume(float value) {
            BetterElytraConfig config = config();
            config.volume = value;
            config.save();
        }

        @Override
        public void setCallout(int threshold, boolean value) {
            BetterElytraConfig config = config();
            config.setCalloutEnabled(threshold, value);
            config.save();
        }

        @Override
        public void setAirbus(boolean value) {
            BetterElytraConfig config = config();
            config.airbusAlertSounds = value;
            config.save();
            FlightAssistantBridge.setAirbusAlertSounds(value);
        }

        @Override
        public void openFaSettings() {
            Screen screen = FlightAssistantBridge.createConfigScreen(currentScreen());
            if (screen != null) {
                Minecraft.getInstance().setScreenAndShow(screen);
            }
        }

        @Override
        public void openModHub() {
            HiOreModHubScreen.open(currentScreen());
        }

        @Override
        public void openHardcore() {
            BetterElytraConfig config = config();
            config.uiMode = "hardcore";
            config.save();
            Minecraft.getInstance().setScreenAndShow(new HardcorePanelScreen(null));
        }

        @Override
        public void close() {
            Minecraft.getInstance().setScreenAndShow(this.parent);
        }

        private static Screen currentScreen() {
            return Minecraft.getInstance().gui.screen();
        }
    }
}
