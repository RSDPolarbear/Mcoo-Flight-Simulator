package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.gui.vue.SimplePanelAotScene;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.hiore.adapter262.HiOreModHubScreen;
import dev.hiore.adapter262.HiOreScreen;
import dev.hiore.adapter262.HiOreScreenRegistry;
import dev.hiore.adapter262.OreFonts;
import dev.hiore.adapter262.OreGuiScale;
import dev.hiore.api.FitPolicy;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.IWidgetFactory;
import dev.hiore.components.KeyCodes;
import dev.hiore.components.KeyConflictPolicy;
import dev.hiore.components.LabelOverflow;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreKeybind;
import dev.hiore.components.OreLabel;
import dev.hiore.components.OreModSwitcherDrawer;
import dev.hiore.components.OreWidget;
import dev.hiore.components.OverlayManager;
import dev.hiore.components.layout.OreLayoutGroup;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.TextMetrics;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import ru.octol1ttle.flightassistant.FAMcooConfigApi;
import ru.octol1ttle.flightassistant.config.options.GlobalOptions;
import ru.octol1ttle.flightassistant.config.options.SafetyOptions;

import java.util.ArrayList;
import java.util.List;

/**
 * Main settings panel, rebuilt on HiOre 2.0 with a Vue 3 AOT page and the
 * navy / HUD-green sidebar-and-card theme.
 */
public final class HiOreSimpleScreen extends HiOreScreen {
    private static final int CONTENT_WIDTH =
            SizeToken.HUB_WIDTH.value() - Space.LG.value() * 2;
    private static final int SIDEBAR_WIDTH = SizeToken.TAB_WIDTH_MD.value();
    private static final int MAIN_WIDTH = CONTENT_WIDTH - SIDEBAR_WIDTH - Space.SM.value();
    private static final int KEYBIND_WIDTH = MAIN_WIDTH - Space.SM.value() * 2;

    private final Screen parent;
    private final BetterElytraConfig config;
    private final SimplePanelAotScene page;
    private final SceneModel innerScene;
    private final ScaledPanelView.Holder scaledView;
    private boolean modMenuPending;
    private OreFonts.Snapshot fontSnapshot;
    private boolean initialized;
    private int rememberedTab;

    public HiOreSimpleScreen(Screen parent) {
        this(parent, false, 0, 0);
    }

    public HiOreSimpleScreen(Screen parent, boolean openModMenuOnMount) {
        this(parent, openModMenuOnMount, 0, 0);
    }

    public HiOreSimpleScreen(Screen parent, int initialTab, int initialFaTab) {
        this(parent, false, initialTab, initialFaTab);
    }

    private HiOreSimpleScreen(Screen parent, boolean openModMenuOnMount, int initialTab, int initialFaTab) {
        this(prepare(parent, initialTab, initialFaTab), openModMenuOnMount, initialTab);
    }

    private HiOreSimpleScreen(Prepared prepared, boolean openModMenuOnMount, int initialTab) {
        super(Component.translatable("screen.better_elytra_flight.title"), prepared.parent(),
                prepared.scene(), SimplePanelTheme.THEME);
        this.parent = prepared.parent();
        this.config = BetterElytraFlightClient.config();
        this.page = prepared.page();
        this.innerScene = prepared.innerScene();
        this.scaledView = prepared.view();
        this.modMenuPending = openModMenuOnMount;
        this.rememberedTab = effectiveMainTab(initialTab);
    }

    /**
     * Wraps the AOT page in an outer scene with the original 512x288 canvas and CONTAIN fit, but
     * renders and drives the actual page inside a 75%-scale {@link ScaledPanelView}. The design
     * size, sidebar/card layout and all page code stay untouched. The inner PANEL root keeps its
     * dark backdrop inside the scaled menu bounds, while the area around that panel stays
     * transparent so the game remains visible outside it.
     */
    private static Prepared prepare(Screen parent, int initialTab, int initialFaTab) {
        SimplePanelAotScene page = createPage(parent, initialTab, initialFaTab);
        SceneModel innerScene = page.scene();
        ScaledPanelView.Holder view = new ScaledPanelView.Holder();
        List<IWidgetFactory<? extends OreWidget>> entries = new ArrayList<>(1);
        entries.add(context -> new ScaledPanelView(context, innerScene, view));
        SceneModel scene = new SceneModel(SizeToken.HUB_WIDTH, SizeToken.HUB_HEIGHT,
                SimplePanelTheme.THEME, Space.NONE, Space.NONE, entries)
                .withFit(FitPolicy.CONTAIN, Space.SM)
                .withTransparentRoot();
        return new Prepared(parent, page, innerScene, view, scene);
    }

    private record Prepared(Screen parent, SimplePanelAotScene page, SceneModel innerScene,
                            ScaledPanelView.Holder view, SceneModel scene) {
    }

    private static SimplePanelAotScene createPage(Screen parent, int initialTab, int initialFaTab) {
        BetterElytraConfig config = BetterElytraFlightClient.config();
        boolean faReady = FlightAssistantBridge.isReady();
        int tab = effectiveMainTab(initialTab);
        int faTab = Math.max(0, Math.min(6,
                Integer.getInteger("betterelytra.debugFaTab", initialFaTab)));
        SimplePanelAotScene page = new SimplePanelAotScene(
                faReady,
                faReady && FlightAssistantBridge.getGlobalBoolean("modEnabled"),
                faReady && FlightAssistantBridge.getGlobalBoolean("hudEnabled"),
                faReady && FlightAssistantBridge.getGlobalBoolean("safetyEnabled"),
                faReady ? FlightAssistantBridge.getAlertVolume() : 1.0f,
                currentFaSettings(),
                faTab,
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
                tab,
                new PanelHost(parent));
        page.slot("keybinds", HiOreSimpleScreen::buildKeybindPane);
        page.slot("brand", HiOreSimpleScreen::buildBrandMeta);
        return page;
    }

    private static SimplePanelAotScene.Settings currentFaSettings() {
        if (!FlightAssistantBridge.isReady()) {
            return new SimplePanelAotScene.Settings(
                    false, false, 0, false,
                    0, 0, false, false,
                    0, false, false, false,
                    0, 0, false, false, false,
                    0, 0, false, false, false,
                    false, 0, 0, 0,
                    false, false, false);
        }
        GlobalOptions global = FAMcooConfigApi.global();
        SafetyOptions safety = FAMcooConfigApi.safety();
        return new SimplePanelAotScene.Settings(
                global.getAutomationsAllowedInOverlays(),
                safety.getConsiderInvulnerability(),
                safety.getElytraDurabilityAlertMode().ordinal(),
                safety.getElytraAutoOpen(),
                safety.getStallAlertMode().ordinal(),
                safety.getStallAlertMethod().ordinal(),
                safety.getStallLimitPitch(),
                safety.getStallAutoThrust(),
                safety.getVoidAlertMode().ordinal(),
                safety.getVoidLimitPitch(),
                safety.getVoidAutoThrust(),
                safety.getVoidAutoPitch(),
                safety.getSinkRateAlertMode().ordinal(),
                safety.getSinkRateAlertMethod().ordinal(),
                safety.getSinkRateLimitPitch(),
                safety.getSinkRateAutoThrust(),
                safety.getSinkRateAutoPitch(),
                safety.getObstacleAlertMode().ordinal(),
                safety.getObstacleAlertMethod().ordinal(),
                safety.getObstacleLimitPitch(),
                safety.getObstacleAutoThrust(),
                safety.getObstacleAutoPitch(),
                safety.getAltitudeLossAlert(),
                safety.getAltitudeLossAlertMethod().ordinal(),
                safety.getBelowGlideSlopeAlertMode().ordinal(),
                safety.getBelowGlideSlopeAlertMethod().ordinal(),
                safety.getFireworkExplosiveAlert(),
                safety.getFireworkLockExplosive(),
                safety.getFireworkLockObstacles());
    }

    @Override
    protected void init() {
        registerScaledKeyboardForwarding();
        boolean reentering = this.initialized;
        enterSimpleFont();
        super.init();
        if (Boolean.getBoolean("betterelytra.debugLog")) {
            BetterElytraFlight.LOGGER.info("simple panel init: screen={}x{} ore={}x{}",
                    this.width, this.height, OreGuiScale.width(), OreGuiScale.height());
            BetterElytraFlight.LOGGER.info("simple panel window: fb={}x{} guiScale={}",
                    Minecraft.getInstance().getWindow().getWidth(),
                    Minecraft.getInstance().getWindow().getHeight(),
                    Minecraft.getInstance().getWindow().getGuiScale());
            BetterElytraFlight.LOGGER.info("simple panel scene: innerTransparent={} innerFit={} scale={} root={}",
                    this.innerScene.transparentRoot(), this.innerScene.fitPolicy(),
                    ScaledPanelView.SCALE,
                    host() == null ? "no-host" : host().scene().root().getClass().getSimpleName());
        }
        if (this.modMenuPending) {
            this.modMenuPending = false;
            if (host() != null && host().isMounted()) {
                Minecraft.getInstance().execute(() -> {
                    if (host() != null && host().isMounted()) {
                        openSwitcherPanel();
                    }
                });
            }
        }
        syncPage();
        if (reentering) {
            resyncConditionalContent();
        }
        this.initialized = true;
    }

    @Override
    public void removed() {
        leaveSimpleFont();
        super.removed();
    }

    @Override
    protected boolean blurBackground() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        // Keep the live game visible outside the panel instead of painting a full-window backdrop;
        // the scaled inner PANEL root supplies the dark menu background within its own bounds.
        // The title screen has no live world, so show the panorama there (the hardcore panel does
        // the same); in-world this method intentionally draws nothing.
        if (this.minecraft != null && this.minecraft.level == null) {
            this.extractPanorama(extractor, partialTick);
        }
    }

    @Override
    public void tick() {
        super.tick();
        syncPage();
        DebugShot.maybeTake("simple");
    }

    /**
     * The outer tree only contains the scale wrapper, and its keyboard dispatch consumes Tab and
     * arrow keys for its own focus traversal. Forward key/char events to the embedded page first
     * (the listener is registered before HiOre mounts the outer host) so the scaled page keeps
     * the same focus navigation, text input and key-binding capture as before.
     */
    private void registerScaledKeyboardForwarding() {
        ScreenKeyboardEvents.allowKeyPress(this).register((screen, event) ->
                !forwardKey(IInputEvent.Kind.KEY_DOWN, event.key(), event.modifiers()));
        ScreenKeyboardEvents.allowKeyRelease(this).register((screen, event) ->
                !forwardKey(IInputEvent.Kind.KEY_UP, event.key(), event.modifiers()));
        ScreenKeyboardEvents.allowCharType(this).register((screen, event) ->
                !forwardChar(event.codepoint()));
    }

    private boolean forwardKey(IInputEvent.Kind kind, int key, int modifiers) {
        ScaledPanelView view = activeScaledView();
        return view != null && view.tree().dispatch(new InputEvent(kind,
                0f, 0f, key, modifiers, 0));
    }

    private boolean forwardChar(int codepoint) {
        ScaledPanelView view = activeScaledView();
        return view != null && view.tree().dispatch(new InputEvent(IInputEvent.Kind.CHAR_TYPED,
                0f, 0f, codepoint, 0, codepoint));
    }

    private ScaledPanelView activeScaledView() {
        if (host() == null || !host().isMounted()) {
            return null;
        }
        return this.scaledView.get();
    }

    private void syncPage() {
        ScaledPanelView view = activeScaledView();
        if (view != null) {
            this.page.sync(view.tree());
        }
    }

    /**
     * A HiOre Vue AOT page does not repopulate its conditional groups when the same
     * SceneModel is instantiated again after a screen was unmounted and reopened. Every
     * conditional element would stay empty (the brand and static sidebar buttons remain).
     * Switching through two main tabs forces the generated visibility cache to rebuild
     * all groups, then returns to the tab the player was on.
     */
    private void resyncConditionalContent() {
        int target = clampMainTab(this.rememberedTab);
        pressMainTab((target + 1) % 4);
        pressMainTab(target);
        this.rememberedTab = target;
        syncPage();
    }

    private void pressMainTab(int index) {
        String id = switch (index) {
            case 0 -> "main-tab-fa";
            case 1 -> "main-tab-callouts";
            case 2 -> "main-tab-keybinds";
            default -> "main-tab-about";
        };
        OreWidget button = this.page.control(id);
        if (button != null) {
            button.keyPressed(KeyCodes.ENTER, 0);
        }
    }

    private void openSwitcherPanel() {
        ScaledPanelView view = activeScaledView();
        if (view == null) {
            return;
        }
        // HiOreHost.openModSwitcher pushes onto the outer host tree, which is deliberately not
        // scaled. Push the drawer into the embedded page's own overlay manager instead so the
        // cross-mod switcher renders and receives input at the same scale as the page.
        OverlayManager overlays = view.tree().overlayManager();
        for (OreWidget overlay : overlays.overlays()) {
            if (overlay instanceof OreModSwitcherDrawer existing && existing.isOpen()) {
                existing.setOpen(false);
                overlays.remove(existing);
                return;
            }
        }
        List<OreModSwitcherDrawer.Item> items = new ArrayList<>();
        for (HiOreScreenRegistry.Entry entry : HiOreScreenRegistry.availableEntries()) {
            items.add(new OreModSwitcherDrawer.Item(entry.id(), entry.title(), entry.icon(),
                    entry.textureIconId(), entry.id().equals(HiOreSupport.SCREEN_ID)));
        }
        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(view.context(), items,
                id -> HiOreScreenRegistry.open(id), () -> {
                });
        overlays.push(drawer, OverlayManager.Layer.MODAL);
        drawer.setOpen(true);
    }

    private static int effectiveMainTab(int initialTab) {
        return clampMainTab(Integer.getInteger("betterelytra.debugSimpleTab", initialTab));
    }

    private static int clampMainTab(int tab) {
        return Math.max(0, Math.min(3, tab));
    }

    @Override
    public void onClose() {
        this.config.save();
        if (FlightAssistantBridge.isReady()) {
            FAMcooConfigApi.save();
        }
        if (this.host() != null) {
            this.host().unmount();
        }
        leaveSimpleFont();
        if (this.minecraft != null) {
            ScreenSwitch.show(this.minecraft, this.parent);
        }
    }

    private void enterSimpleFont() {
        if (this.fontSnapshot == null) {
            this.fontSnapshot = OreFonts.snapshot();
        }
        if (!OreFonts.isHdFontActive()) {
            OreFonts.setBodyFamily(OreFonts.Family.HARMONY);
        }
    }

    private void leaveSimpleFont() {
        if (this.fontSnapshot != null) {
            OreFonts.restore(this.fontSnapshot);
            this.fontSnapshot = null;
        }
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer("elytra_flight_simulator")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private static OreWidget buildKeybindPane(ComponentContext context) {
        OreLayoutGroup columns = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        columns.style().width(KEYBIND_WIDTH).gap(Space.SM.value()).alignItems(LayoutStyle.Align.START);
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

    private static OreWidget buildBrandMeta(ComponentContext context) {
        return new BrandMetaLabel(context, "FLIGHT SIMULATOR v" + modVersion());
    }

    /**
     * The brand line stays on one narrow sidebar row. HiOre's HD font uses fixed per-role
     * logical sizes, so a smaller theme font cannot fit the full name and version; this widget
     * scales the whole measured caption run down only as far as needed to fit the rail width.
     */
    private static final class BrandMetaLabel extends OreWidget {
        private static final int WIDTH = SizeToken.TAB_WIDTH_SM.value();
        private static final int TARGET_WIDTH = WIDTH - Space.XXS.value() * 2;

        private final IText text;
        private final TextMetrics metrics;
        private final float scale;

        private BrandMetaLabel(ComponentContext context, String value) {
            super(context);
            this.text = new LiteralText(value);
            this.metrics = context.textMeasurer().measure(this.text, TypeRole.CAPTION, 0f);
            this.scale = metrics.width() > TARGET_WIDTH && metrics.width() > 0
                    ? TARGET_WIDTH / (float) metrics.width() : 1f;
            style().width(WIDTH).height(context.theme().type(TypeRole.CAPTION).lineHeight());
        }

        @Override
        public void renderForeground(IRenderContext ctx) {
            float scaledInkHeight = metrics.inkHeight() * scale;
            float inkCenter = bounds().y() + bounds().height() * 0.5f;
            float lineTop = inkCenter - metrics.inkTop() * scale - scaledInkHeight * 0.5f;
            ctx.pushTransform(bounds().x(), lineTop, scale);
            try {
                ctx.submitText(text, 0f, 0f, TypeRole.CAPTION, ColorRole.TEXT_SECONDARY);
            } finally {
                ctx.popTransform();
            }
        }
    }

    private static void addKeybind(ComponentContext context, OreLayoutGroup column, KeyMapping mapping) {
        int code = KeyMappingHelper.getBoundKeyOf(mapping).getValue();
        int width = (KEYBIND_WIDTH - Space.SM.value()) / 2;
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
        public void setBoolean(String key, boolean value) {
            if (!FlightAssistantBridge.isReady()) {
                return;
            }
            GlobalOptions global = FAMcooConfigApi.global();
            SafetyOptions safety = FAMcooConfigApi.safety();
            switch (key) {
                case "automationsAllowedInOverlays" -> global.setAutomationsAllowedInOverlays(value);
                case "considerInvulnerability" -> safety.setConsiderInvulnerability(value);
                case "elytraAutoOpen" -> safety.setElytraAutoOpen(value);
                case "stallLimitPitch" -> safety.setStallLimitPitch(value);
                case "stallAutoThrust" -> safety.setStallAutoThrust(value);
                case "voidLimitPitch" -> safety.setVoidLimitPitch(value);
                case "voidAutoThrust" -> safety.setVoidAutoThrust(value);
                case "voidAutoPitch" -> safety.setVoidAutoPitch(value);
                case "sinkRateLimitPitch" -> safety.setSinkRateLimitPitch(value);
                case "sinkRateAutoThrust" -> safety.setSinkRateAutoThrust(value);
                case "sinkRateAutoPitch" -> safety.setSinkRateAutoPitch(value);
                case "obstacleLimitPitch" -> safety.setObstacleLimitPitch(value);
                case "obstacleAutoThrust" -> safety.setObstacleAutoThrust(value);
                case "obstacleAutoPitch" -> safety.setObstacleAutoPitch(value);
                case "altitudeLossAlert" -> safety.setAltitudeLossAlert(value);
                case "fireworkExplosiveAlert" -> safety.setFireworkExplosiveAlert(value);
                case "fireworkLockExplosive" -> safety.setFireworkLockExplosive(value);
                case "fireworkLockObstacles" -> safety.setFireworkLockObstacles(value);
                default -> {
                }
            }
            FAMcooConfigApi.save();
        }

        @Override
        public void setInt(String key, int value) {
            if (!FlightAssistantBridge.isReady()) {
                return;
            }
            SafetyOptions safety = FAMcooConfigApi.safety();
            switch (key) {
                case "elytraDurabilityAlertMode" ->
                        safety.setElytraDurabilityAlertMode(alertMode(value));
                case "stallAlertMode" -> safety.setStallAlertMode(alertMode(value));
                case "stallAlertMethod" -> safety.setStallAlertMethod(alertMethod(value));
                case "voidAlertMode" -> safety.setVoidAlertMode(alertMode(value));
                case "sinkRateAlertMode" -> safety.setSinkRateAlertMode(alertMode(value));
                case "sinkRateAlertMethod" -> safety.setSinkRateAlertMethod(alertMethod(value));
                case "obstacleAlertMode" -> safety.setObstacleAlertMode(alertMode(value));
                case "obstacleAlertMethod" -> safety.setObstacleAlertMethod(alertMethod(value));
                case "altitudeLossAlertMethod" -> safety.setAltitudeLossAlertMethod(alertMethod(value));
                case "belowGlideSlopeAlertMode" -> safety.setBelowGlideSlopeAlertMode(alertMode(value));
                case "belowGlideSlopeAlertMethod" ->
                        safety.setBelowGlideSlopeAlertMethod(alertMethod(value));
                default -> {
                }
            }
            FAMcooConfigApi.save();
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
        public void setTab(int tab) {
            Screen current = currentScreen();
            if (current instanceof HiOreSimpleScreen simple) {
                simple.rememberedTab = clampMainTab(tab);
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
            ScreenSwitch.show(Minecraft.getInstance(), new HardcorePanelScreen(null));
        }

        @Override
        public void openSwitcher() {
            Screen current = currentScreen();
            if (current instanceof HiOreSimpleScreen simple) {
                simple.openSwitcherPanel();
            }
        }

        @Override
        public void close() {
            ScreenSwitch.show(Minecraft.getInstance(), this.parent);
        }

        private static Screen currentScreen() {
            return Minecraft.getInstance().gui.screen();
        }

        private static SafetyOptions.AlertMode alertMode(int index) {
            SafetyOptions.AlertMode[] values = SafetyOptions.AlertMode.values();
            return values[Math.max(0, Math.min(values.length - 1, index))];
        }

        private static SafetyOptions.AlertMethod alertMethod(int index) {
            SafetyOptions.AlertMethod[] values = SafetyOptions.AlertMethod.values();
            return values[Math.max(0, Math.min(values.length - 1, index))];
        }
    }
}
