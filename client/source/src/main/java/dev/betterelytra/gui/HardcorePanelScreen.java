package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.callout.CalloutHeights;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.flightplan.IlsController;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.gui.panel.BindSpot;
import dev.betterelytra.gui.panel.PanelButton;
import dev.betterelytra.gui.panel.PanelCard;
import dev.betterelytra.gui.panel.PanelKnob;
import dev.betterelytra.gui.panel.PanelLabel;
import dev.betterelytra.gui.panel.PanelOverlay;
import dev.betterelytra.gui.panel.PanelStyle;
import dev.betterelytra.gui.panel.PanelSwitch;
import dev.betterelytra.gui.panel.PanelTopBar;
import dev.betterelytra.gui.panel.ThreeWaySwitch;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.integration.FlightAssistantControlBridge;
import dev.betterelytra.integration.PilotView;
import dev.betterelytra.nav.NavDataStore;
import dev.hiore.adapter262.Fabric26Clipboard;
import dev.hiore.adapter262.Fabric26GameObjectRenderer;
import dev.hiore.adapter262.Fabric26KeybindBridge;
import dev.hiore.adapter262.Fabric26ResourceProvider;
import dev.hiore.adapter262.Fabric26SoundBridge;
import dev.hiore.adapter262.Fabric26TextFieldHost;
import dev.hiore.adapter262.Fabric26TextMeasurer;
import dev.hiore.adapter262.Fabric26TextSource;
import dev.hiore.adapter262.Fabric26TimeSource;
import dev.hiore.adapter262.HiOreScreen;
import dev.hiore.api.FitPolicy;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.InputValidation;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreIconButton;
import dev.hiore.components.OreIcons;
import dev.hiore.components.OreScrollPane;
import dev.hiore.components.OreTextField;
import dev.hiore.components.OreWidget;
import dev.hiore.components.ScrollBarPolicy;
import dev.hiore.components.layout.OreLayoutGroup;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ButtonAppearance;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.FormAppearance;
import dev.hiore.theme.OreTheme;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.Space;
import dev.hiore.theme.ToggleAppearance;
import dev.hiore.theme.TypeRole;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Aircraft-style switch panel: every module is laid out on one flat surface, no tabs or
 * sub-pages. HiOre 2.0 gives it the same layout/input/scale host as the rest of the mod while the
 * custom widgets keep the original panel look.
 */
public final class HardcorePanelScreen extends HiOreScreen {
    private static final int DESIGN_WIDTH = 640;
    private static final int DESIGN_HEIGHT = 360;
    private static final int TOP = 26;
    private static final int MARGIN = 3;
    private static final int GAP = 2;
    private static final int MODE_WIDTH = 60;
    private static final int MODE_HEIGHT = 16;
    private static final int MENU_X = 4;
    private static final int MENU_Y = 5;
    private static final int MENU_SIZE = 16;
    private static final int CALLOUT_HEIGHT = 84;
    private static final int MID_HEIGHT = 132;
    private static final int DISPLAY_HEIGHT = 86;
    private static final int COMPUTER_HEIGHT = 86;
    // Dense module grids use slightly smaller legends so 4-5 character labels breathe inside
    // their six-column cells (vanilla fonts have a single fixed size, so this is a text transform).
    private static final float MODULE_LABEL_SCALE = 0.9f;
    private static final int KEYBIND_HEADER = 14;
    private static final int KEYBIND_ROW = 18;
    private static final int KEYBIND_FOOTER = 6;
    private static final String FA_MASTER_KEY =
            "key.category.flightassistant.main.toggle_enabled";

    private static final OreTheme THEME = OreTokens.DARK.derive()
            .formAppearance(FormAppearance.FLAT)
            .buttonAppearance(ButtonAppearance.FLAT)
            .toggleAppearance(ToggleAppearance.FLAT)
            .override(ColorRole.SURFACE_BASE, PanelStyle.BG)
            .override(ColorRole.SURFACE_CARD, PanelStyle.PLATE)
            .override(ColorRole.SURFACE_SUNKEN, PanelStyle.PLATE_DARK)
            .override(ColorRole.SURFACE_RAISED_DEFAULT, PanelStyle.PLATE_HOVER)
            .override(ColorRole.SURFACE_RAISED_HOVER, 0xFF39424A)
            .override(ColorRole.SURFACE_RAISED_PRESSED, PanelStyle.PLATE_DARK)
            .override(ColorRole.ACCENT_DEFAULT, PanelStyle.ACCENT)
            .override(ColorRole.ACCENT_HOVER, 0xFFFFC66D)
            .override(ColorRole.ACCENT_PRESSED, 0xFFD99A32)
            .override(ColorRole.ACCENT_HIGHLIGHT, 0xFFFFE0A3)
            .override(ColorRole.BORDER_OUTER, PanelStyle.EDGE_DARK)
            .override(ColorRole.TEXT_PRIMARY, PanelStyle.TEXT_TITLE)
            .override(ColorRole.TEXT_SECONDARY, PanelStyle.TEXT)
            .override(ColorRole.TEXT_MUTED, PanelStyle.TEXT_DIM)
            .override(ColorRole.FOCUS_RING, PanelStyle.ACCENT)
            .override(ColorRole.SELECTION, 0x66FFB74D)
            .override(ColorRole.SCROLL_TRACK, 0x40000000)
            .override(ColorRole.SCROLL_THUMB, 0xFF6E7073)
            .override(ColorRole.SCROLL_THUMB_HOVER, 0xFF8A8C8F)
            .build();

    private final Screen parent;
    private final BetterElytraConfig config;
    private final List<BindSpot> bindSpots = new ArrayList<>();
    private PanelRouteMap routeMap;
    private boolean panelBuilt;
    private String toast = "";
    private long toastUntil;

    public HardcorePanelScreen(Screen parent) {
        super(Component.literal("COCKPIT PANEL"), parent, createScene(), THEME);
        this.parent = parent;
        this.config = BetterElytraFlightClient.config();
    }

    private static SceneModel createScene() {
        return SceneBuilder.create(DESIGN_WIDTH, DESIGN_HEIGHT)
                .theme(THEME)
                .padding(Space.NONE)
                .gap(Space.NONE)
                .fitPolicy(FitPolicy.CONTAIN)
                .minFitScale(0.1f)
                .maxFitScale(1.0f)
                .fitMargin(0f)
                .build()
                .withTransparentRoot();
    }

    @Override
    protected boolean blurBackground() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        if (this.minecraft != null && this.minecraft.level == null) {
            this.extractPanorama(extractor, partialTick);
        }
    }

    @Override
    protected void init() {
        super.init();
        if (Boolean.getBoolean("betterelytra.debugLog")) {
            dev.betterelytra.BetterElytraFlight.LOGGER.info(
                    "hardcore panel init: screen={}x{} fb={}x{} guiScale={}",
                    this.width, this.height,
                    Minecraft.getInstance().getWindow().getWidth(),
                    Minecraft.getInstance().getWindow().getHeight(),
                    Minecraft.getInstance().getWindow().getGuiScale());
        }
        if (!this.panelBuilt || host() == null || !host().isMounted()
                || host().scene().root().children().isEmpty()) {
            buildPanel();
            this.panelBuilt = true;
        }
    }

    @Override
    public void tick() {
        super.tick();
        DebugShot.maybeTake("hardcore");
    }

    private static ComponentContext createContext(OreTheme theme) {
        Fabric26TextSource textSource = new Fabric26TextSource();
        Fabric26TextMeasurer measurer = new Fabric26TextMeasurer(textSource, theme);
        Fabric26GameObjectRenderer gameObjects = new Fabric26GameObjectRenderer();
        Fabric26TimeSource timeSource = new Fabric26TimeSource();
        ComponentContext context = new ComponentContext(theme, textSource, measurer,
                new Fabric26Clipboard(), new Fabric26SoundBridge(), new Fabric26KeybindBridge(),
                timeSource, gameObjects)
                .setResourceProvider(new Fabric26ResourceProvider(theme));
        context.setTextInputFactory(limit -> new Fabric26TextFieldHost(limit));
        return context;
    }

    private void buildPanel() {
        ComponentContext ctx = createContext(THEME);
        OreWidget root = host().scene().root();
        this.bindSpots.clear();

        int totalWidth = DESIGN_WIDTH - MARGIN * 2;
        int keybindHeight = keybindCardHeight();
        int contentHeight = Math.max(DISPLAY_HEIGHT, COMPUTER_HEIGHT) + GAP + CALLOUT_HEIGHT + GAP
                + MID_HEIGHT + GAP + keybindHeight + MARGIN;

        OreLayoutGroup content = new OreLayoutGroup(ctx, LayoutStyle.Direction.COLUMN);
        content.style().width(DESIGN_WIDTH).height(contentHeight).gap(0f);
        OreScrollPane scroll = new OreScrollPane(ctx, content, ScrollBarPolicy.AUTO);
        scroll.style().position(LayoutStyle.Position.ABSOLUTE).left(0).top(TOP)
                .width(DESIGN_WIDTH).height(DESIGN_HEIGHT - 4 - TOP);
        scroll.setBackgroundVisible(false);
        root.addChild(scroll);

        int y = 0;
        // Align the DISPLAYS break with the CALL OUTS column and leave five-character module
        // labels (e.g. 飞行指引器 / 自动化模式) inside their 6-column switch cells.
        int displayWidth = 310;
        int computerWidth = totalWidth - displayWidth - GAP;

        addCard(content, ctx, MARGIN, y, displayWidth, DISPLAY_HEIGHT, "DISPLAYS");
        buildModules(content, ctx, MARGIN, y, displayWidth,
                FlightAssistantControlBridge.displayModules());
        int computersX = MARGIN + displayWidth + GAP;
        addCard(content, ctx, computersX, y, computerWidth, COMPUTER_HEIGHT, "COMPUTERS");
        buildModules(content, ctx, computersX, y, computerWidth,
                FlightAssistantControlBridge.computerModules());

        int topY = y + Math.max(DISPLAY_HEIGHT, COMPUTER_HEIGHT) + GAP;
        int calloutWidth = 310;
        int fdWidth = totalWidth - calloutWidth - GAP;
        addCard(content, ctx, MARGIN, topY, calloutWidth, CALLOUT_HEIGHT, "CALL OUTS");
        buildCallouts(content, ctx, MARGIN, topY, calloutWidth);
        addCard(content, ctx, MARGIN + calloutWidth + GAP, topY, fdWidth, CALLOUT_HEIGHT,
                "FLIGHT DIRECTOR");
        buildFlightAssistant(content, ctx, MARGIN + calloutWidth + GAP, topY, fdWidth);

        int midY = topY + CALLOUT_HEIGHT + GAP;
        int autoWidth = 300;
        int planWidth = totalWidth - autoWidth - GAP;
        addCard(content, ctx, MARGIN, midY, autoWidth, MID_HEIGHT, "AUTOFLIGHT");
        buildAutoflight(content, ctx, MARGIN, midY, autoWidth);
        this.routeMap = null;
        addCard(content, ctx, MARGIN + autoWidth + GAP, midY, planWidth, MID_HEIGHT, "FLIGHT PLAN");
        buildFlightPlan(content, ctx, MARGIN + autoWidth + GAP, midY, planWidth);

        int keyY = midY + MID_HEIGHT + GAP;
        addCard(content, ctx, MARGIN, keyY, totalWidth, keybindHeight, "KEY BIND");
        buildKeybinds(content, ctx, MARGIN, keyY, totalWidth);

        PanelTopBar topBar = new PanelTopBar(ctx, DESIGN_WIDTH, TOP);
        root.addChild(topBar);
        OreIconButton menu = new OreIconButton(ctx, OreIcons.MENU, 16, this::openModMenu);
        menu.style().position(LayoutStyle.Position.ABSOLUTE).left(MENU_X).top(MENU_Y)
                .width(MENU_SIZE).height(MENU_SIZE);
        menu.setHitPadding(4f);
        root.addChild(menu);
        PanelButton simple = new PanelButton(ctx, DESIGN_WIDTH - MARGIN - MODE_WIDTH, 4,
                MODE_WIDTH, MODE_HEIGHT, new LiteralText("SIMPLE"), this::switchToSimple, true);
        root.addChild(simple);

        PanelOverlay overlay = new PanelOverlay(ctx, DESIGN_WIDTH, DESIGN_HEIGHT,
                () -> System.currentTimeMillis() < this.toastUntil ? this.toast : "",
                this::keyHint);
        root.addChild(overlay);
        root.markDirty();
    }

    private String keyHint() {
        for (BindSpot spot : this.bindSpots) {
            if (spot.isListening()) {
                return "按 Esc 取消 · 按下新按键";
            }
        }
        return "";
    }

    private static void addCard(OreLayoutGroup content, ComponentContext ctx, int x, int y,
                                int width, int height, String title) {
        content.addChild(new PanelCard(ctx, x, y, width, height, new LiteralText(title)));
    }

    private static void addSwitch(OreLayoutGroup content, ComponentContext ctx, int x, int y,
                                  int width, int height, String label, BooleanSupplier getter,
                                  Consumer<Boolean> setter) {
        content.addChild(new PanelSwitch(ctx, x, y, width, height, new LiteralText(label), getter, setter));
    }

    private static void addButton(OreLayoutGroup content, ComponentContext ctx, int x, int y,
                                  int width, int height, String label, Runnable onClick) {
        content.addChild(new PanelButton(ctx, x, y, width, height, new LiteralText(label), onClick));
    }

    private static void addKnob(OreLayoutGroup content, ComponentContext ctx, int x, int y,
                                int width, int height, String label, double min, double max,
                                DoubleSupplier getter, DoubleConsumer setter, DoubleFunction<String> format) {
        content.addChild(new PanelKnob(ctx, x, y, width, height, new LiteralText(label),
                min, max, getter, setter, format));
    }

    private void buildModules(OreLayoutGroup content, ComponentContext ctx, int cardX, int cardY,
                              int cardWidth, List<FlightAssistantControlBridge.ModuleRef> modules) {
        int x0 = cardX + 4;
        int y0 = cardY + 14;
        final int maxRows = 3;
        int columns = 6;
        if (modules.size() > columns * maxRows) {
            columns = (modules.size() + maxRows - 1) / maxRows;
        }
        int cellWidth = Math.max(24, (cardWidth - 8) / columns);
        int cellHeight = 24;

        if (modules.isEmpty()) {
            content.addChild(new PanelLabel(ctx, x0, y0, cardWidth - 8, 12,
                    new LiteralText("未检测到 FlightAssistant"), PanelStyle.TEXT_DIM));
            return;
        }
        for (int i = 0; i < modules.size(); i++) {
            var module = modules.get(i);
            int column = i % columns;
            int row = i / columns;
            String label = fitLabel(ctx, module.label().getString(), cellWidth - 4);
            content.addChild(new PanelSwitch(ctx, x0 + column * cellWidth, y0 + row * cellHeight,
                    cellWidth, cellHeight, new LiteralText(label),
                    () -> FlightAssistantControlBridge.isEnabled(module),
                    value -> FlightAssistantControlBridge.setEnabled(module, value), MODULE_LABEL_SCALE));
        }
    }

    private static String fitLabel(ComponentContext ctx, String text, int width) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        int full = ctx.textMeasurer().measure(new LiteralText(text), TypeRole.BODY, 0f).width();
        if (full <= width) {
            return text;
        }
        String ellipsis = "…";
        int budget = Math.max(0, width
                - ctx.textMeasurer().measure(new LiteralText(ellipsis), TypeRole.BODY, 0f).width());
        for (int end = text.length() - 1; end > 0; end--) {
            String candidate = text.substring(0, end);
            if (ctx.textMeasurer().measure(new LiteralText(candidate), TypeRole.BODY, 0f).width() <= budget) {
                return candidate + ellipsis;
            }
        }
        return ellipsis;
    }

    private void buildCallouts(OreLayoutGroup content, ComponentContext ctx, int cardX, int cardY,
                               int cardWidth) {
        int x0 = cardX + 6;
        int y0 = cardY + 14;
        int cellWidth = Math.min(36, (cardWidth - 12) / 8);

        addSwitch(content, ctx, x0, y0, cellWidth, 24, "总开关",
                () -> this.config.enabled, value -> {
                    this.config.enabled = value;
                    this.config.save();
                });
        for (int i = 0; i < CalloutHeights.VALUES.length; i++) {
            int threshold = CalloutHeights.VALUES[i];
            addSwitch(content, ctx, x0 + (i + 1) * cellWidth, y0, cellWidth, 24,
                    Integer.toString(threshold),
                    () -> this.config.isCalloutEnabled(threshold), value -> {
                        this.config.setCalloutEnabled(threshold, value);
                        this.config.save();
                    });
        }

        int secondY = y0 + 28;
        addSwitch(content, ctx, x0, secondY, 200, 38, "AIRBUS 音效",
                () -> FlightAssistantBridge.isReady() && this.config.airbusAlertSounds, value -> {
                    this.config.airbusAlertSounds = value;
                    this.config.save();
                    FlightAssistantBridge.setAirbusAlertSounds(value);
                });
        addKnob(content, ctx, x0 + 7 * cellWidth - 17, secondY, 34, 38, "音量", 0.0, 1.0,
                () -> this.config.volume, value -> {
                    this.config.volume = value;
                    this.config.save();
                }, value -> Math.round(value * 100) + "%");
    }

    private void buildFlightAssistant(OreLayoutGroup content, ComponentContext ctx, int cardX,
                                      int cardY, int cardWidth) {
        int x0 = cardX + 4;
        int y0 = cardY + 14;
        int cellWidth = 84;

        addSwitch(content, ctx, x0, y0, cellWidth, 40, "FA 总开关",
                () -> FlightAssistantBridge.isReady()
                        && FlightAssistantBridge.getGlobalBoolean("modEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("modEnabled", value));
        addSwitch(content, ctx, x0 + cellWidth, y0, cellWidth, 40, "HUD",
                () -> FlightAssistantBridge.isReady()
                        && FlightAssistantBridge.getGlobalBoolean("hudEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("hudEnabled", value));
        addSwitch(content, ctx, x0 + 2 * cellWidth, y0, cellWidth, 40, "安全",
                () -> FlightAssistantBridge.isReady()
                        && FlightAssistantBridge.getGlobalBoolean("safetyEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("safetyEnabled", value));
        addKnob(content, ctx, x0 + 3 * cellWidth + 4, y0, 44, 44, "告警音量", 0.0, 1.0,
                () -> FlightAssistantBridge.isReady()
                        ? FlightAssistantBridge.getAlertVolume() : 1.0,
                value -> FlightAssistantBridge.setAlertVolume((float) value),
                value -> Math.round(value * 100) + "%");
        addButton(content, ctx, x0, y0 + 48, cardWidth - 8, 20, "FlightAssistant 设置", () -> {
            Screen screen = FlightAssistantBridge.createConfigScreen(Minecraft.getInstance().gui.screen());
            if (screen != null) {
                ScreenSwitch.show(Minecraft.getInstance(), screen);
            }
        });
    }

    private void buildAutoflight(OreLayoutGroup content, ComponentContext ctx, int cardX, int cardY,
                                 int cardWidth) {
        int y0 = cardY + 14;
        int directorWidth = 4 * 48;
        int directorX = cardX + (cardWidth - 8 - directorWidth) / 2;

        addSwitch(content, ctx, directorX, y0, 48, 22, "飞行指引",
                FlightAssistantControlBridge::getFlightDirectors,
                FlightAssistantControlBridge::setFlightDirectors);
        addSwitch(content, ctx, directorX + 52, y0, 48, 22, "自动油门",
                FlightAssistantControlBridge::getAutoThrust,
                value -> {
                    if (value && !allowAutoflightEngage("自动油门")) {
                        return;
                    }
                    FlightAssistantControlBridge.setAutoThrust(value);
                });
        addSwitch(content, ctx, directorX + 104, y0, 48, 22, "自动驾驶",
                FlightAssistantControlBridge::getAutopilot,
                value -> {
                    if (value && !allowAutoflightEngage("自动驾驶")) {
                        return;
                    }
                    FlightAssistantControlBridge.setAutopilot(value);
                });
        addSwitch(content, ctx, directorX + 156, y0, 48, 22, "盲降",
                IlsController::isEnabled, IlsController::setEnabled);

        int columnWidth = (cardWidth - 8) / 3;
        int switchWidth = 74;
        int blockWidth = 2 * columnWidth + switchWidth;
        int x0 = cardX + (cardWidth - blockWidth) / 2;
        int columnY = y0 + 26;
        addModeColumn(content, ctx, x0, columnY, switchWidth, "推力模式",
                new String[]{"进近", "剖面", "计划"},
                FlightAssistantControlBridge::getThrustMode, FlightAssistantControlBridge::setThrustMode);
        addModeColumn(content, ctx, x0 + columnWidth, columnY, switchWidth, "垂直模式",
                new String[]{"俯仰", "高度", "计划"},
                FlightAssistantControlBridge::getVerticalMode, FlightAssistantControlBridge::setVerticalMode);
        addModeColumn(content, ctx, x0 + 2 * columnWidth, columnY, switchWidth, "水平模式",
                new String[]{"航向", "坐标", "计划"},
                FlightAssistantControlBridge::getLateralMode, FlightAssistantControlBridge::setLateralMode);

        int fieldY = y0 + 64;
        int rowHeight = 13;
        addField(content, ctx, x0, fieldY, "速度",
                FlightAssistantControlBridge.getTargetSpeed(), true,
                value -> FlightAssistantControlBridge.setTargetSpeed((int) value));
        addField(content, ctx, x0, fieldY + rowHeight, "巡航%",
                FlightAssistantControlBridge.getCruisePercent(), true,
                value -> FlightAssistantControlBridge.setCruisePercent((int) value));
        addField(content, ctx, x0, fieldY + rowHeight * 2, "爬升%",
                FlightAssistantControlBridge.getClimbPercent(), true,
                value -> FlightAssistantControlBridge.setClimbPercent((int) value));
        addField(content, ctx, x0, fieldY + rowHeight * 3, "下降%",
                FlightAssistantControlBridge.getDescendPercent(), true,
                value -> FlightAssistantControlBridge.setDescendPercent((int) value));

        int verticalX = x0 + columnWidth;
        addField(content, ctx, verticalX, fieldY, "俯仰",
                FlightAssistantControlBridge.getTargetPitch(), false,
                value -> FlightAssistantControlBridge.setTargetPitch((float) value));
        addField(content, ctx, verticalX, fieldY + rowHeight, "高度",
                FlightAssistantControlBridge.getTargetAltitude(), true,
                value -> FlightAssistantControlBridge.setTargetAltitude((int) value));

        int lateralX = x0 + 2 * columnWidth;
        addField(content, ctx, lateralX, fieldY, "航向",
                FlightAssistantControlBridge.getTargetHeading(), true,
                value -> FlightAssistantControlBridge.setTargetHeading((int) value));
        addField(content, ctx, lateralX, fieldY + rowHeight, "X",
                FlightAssistantControlBridge.getTargetX(), true,
                value -> FlightAssistantControlBridge.setTargetX((int) value));
        addField(content, ctx, lateralX, fieldY + rowHeight * 2, "Z",
                FlightAssistantControlBridge.getTargetZ(), true,
                value -> FlightAssistantControlBridge.setTargetZ((int) value));
    }

    private void addModeColumn(OreLayoutGroup content, ComponentContext ctx, int x, int y, int width,
                               String label, String[] options, IntSupplier getter, IntConsumer setter) {
        content.addChild(new ThreeWaySwitch(ctx, x, y, width, 32, new LiteralText(label),
                options, getter, setter));
    }

    private boolean allowAutoflightEngage(String label) {
        if (!PilotView.inVehicle()) {
            showToast("只能在飞行载具中接通" + label);
            return false;
        }
        if (PilotView.onGround()) {
            showToast("离地后才能接通" + label);
            return false;
        }
        return true;
    }

    private void addField(OreLayoutGroup content, ComponentContext ctx, int x, int y, String label,
                          double value, boolean integer, DoubleConsumer setter) {
        content.addChild(new PanelLabel(ctx, x, y + 1, 32, 12, new LiteralText(label),
                PanelStyle.TEXT_DIM));
        OreTextField field = new OreTextField(ctx,
                integer ? InputValidation.INT : InputValidation.FLOAT, 8);
        field.style().position(LayoutStyle.Position.ABSOLUTE).left(x + 34).top(y)
                .width(40).height(12);
        field.setText(formatFieldValue(value, integer));
        field.setOnChange(text -> {
            if (text == null || text.isEmpty() || "-".equals(text) || ".".equals(text)
                    || "-.".equals(text)) {
                return;
            }
            try {
                double parsed = Double.parseDouble(text);
                setter.accept(integer ? Math.round(parsed) : parsed);
            } catch (NumberFormatException ignored) {
                // Keep the previous value while the player is typing.
            }
        });
        content.addChild(field);
    }

    private static String formatFieldValue(double value, boolean integer) {
        if (integer) {
            return Integer.toString((int) Math.round(value));
        }
        if (value == Math.rint(value)) {
            return Integer.toString((int) value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private void buildFlightPlan(OreLayoutGroup content, ComponentContext ctx, int cardX, int cardY,
                                 int cardWidth) {
        int x0 = cardX + 4;
        int y0 = cardY + 14;
        int inner = cardWidth - 8;
        int mapSize = Math.min(MID_HEIGHT - 14, MiniRouteMap.MAX_SIZE);
        int buttonWidth = Math.max(80, inner - mapSize - GAP);
        int mapX = x0 + buttonWidth + GAP;
        // The card title strip occupies the top 12px. Center the map in the remaining body so
        // it aligns vertically with the five-button column.
        int contentTop = 12;
        int mapY = cardY + contentTop + Math.max(0, (MID_HEIGHT - contentTop - mapSize) / 2);
        this.routeMap = new PanelRouteMap(ctx, mapX, mapY, mapSize);
        content.addChild(this.routeMap);

        addButton(content, ctx, x0, y0, buttonWidth, 20, "创建计划",
                () -> openScreen(new FlightPlanMapScreen(this)));
        addButton(content, ctx, x0, y0 + 24, buttonWidth, 20, "编辑当前",
                () -> openScreen(new FlightPlanMapScreen(this)));
        addButton(content, ctx, x0, y0 + 48, buttonWidth, 20, "保存", this::saveCurrentPlan);
        addButton(content, ctx, x0, y0 + 72, buttonWidth, 20, "载入",
                () -> openScreen(new FlightPlanListScreen(this)));
        addButton(content, ctx, x0, y0 + 96, buttonWidth, 20, "清除", this::clearCurrentPlan);
    }

    private void openScreen(Screen screen) {
        ScreenSwitch.show(Minecraft.getInstance(), screen);
    }

    private void saveCurrentPlan() {
        RoutePlan plan = PlanManager.current();
        if (plan == null) {
            showToast("没有可保存的飞行计划");
            return;
        }
        if (PlanManager.saveCurrent()) {
            showToast("已保存：" + plan.displayName());
        } else {
            showToast("保存失败");
        }
    }

    private void clearCurrentPlan() {
        PlanManager.clear();
        if (this.routeMap != null) {
            this.routeMap.invalidate();
        }
        showToast("已清除飞行计划");
    }

    private void showToast(String message) {
        this.toast = message;
        this.toastUntil = System.currentTimeMillis() + 2500L;
    }

    private List<KeyMapping> keybindMappings() {
        List<KeyMapping> mappings = new ArrayList<>();
        if (BetterElytraFlightClient.openMenuKey() != null) {
            mappings.add(BetterElytraFlightClient.openMenuKey());
        }
        KeyMapping faMaster = null;
        if (this.minecraft != null) {
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                if (FA_MASTER_KEY.equals(mapping.getName())) {
                    faMaster = mapping;
                    break;
                }
            }
        }
        if (faMaster != null) {
            mappings.add(faMaster);
        }
        if (BetterElytraFlightClient.hudToggleKey() != null) {
            mappings.add(BetterElytraFlightClient.hudToggleKey());
        }
        if (BetterElytraFlightClient.ilsToggleKey() != null) {
            mappings.add(BetterElytraFlightClient.ilsToggleKey());
        }
        if (this.minecraft != null) {
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                String name = mapping.getName();
                if (name.startsWith("key.category.flightassistant.")
                        && !FA_MASTER_KEY.equals(name)
                        && !"key.category.flightassistant.main.open_flightassistant_setup".equals(name)) {
                    mappings.add(mapping);
                }
            }
        }
        return mappings;
    }

    private int keybindCardHeight() {
        int rows = Math.max(1, (keybindMappings().size() + 1) / 2);
        return KEYBIND_HEADER + rows * KEYBIND_ROW + KEYBIND_FOOTER;
    }

    private void buildKeybinds(OreLayoutGroup content, ComponentContext ctx, int cardX, int cardY,
                               int cardWidth) {
        List<KeyMapping> mappings = keybindMappings();
        int x0 = cardX + 4;
        int y0 = cardY + KEYBIND_HEADER;
        int gap = 3;
        int spotWidth = (cardWidth - 8 - gap) / 2;
        int spotHeight = KEYBIND_ROW - 2;
        for (int i = 0; i < mappings.size(); i++) {
            KeyMapping mapping = mappings.get(i);
            int column = i % 2;
            int row = i / 2;
            String prefix = mapping.getName().startsWith("key.category.flightassistant.") ? "FA · " : "";
            String label = prefix + Component.translatable(mapping.getName()).getString();
            BindSpot spot = new BindSpot(ctx,
                    x0 + column * (spotWidth + gap), y0 + row * KEYBIND_ROW,
                    spotWidth, spotHeight, mapping, new LiteralText(label));
            this.bindSpots.add(spot);
            content.addChild(spot);
        }
    }

    private boolean isAnyBindingListening() {
        for (BindSpot spot : this.bindSpots) {
            if (spot.isListening()) {
                return true;
            }
        }
        return false;
    }

    private void openModMenu() {
        if (host() != null) {
            host().openModSwitcher(HiOreSupport.SCREEN_ID);
        }
    }

    private void switchToSimple() {
        this.config.uiMode = "simple";
        this.config.save();
        ScreenSwitch.show(Minecraft.getInstance(), BetterElytraFlightClient.createConfiguredScreen(null));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isAnyBindingListening()
                && !(this.getFocused() instanceof EditBox)
                && BetterElytraFlightClient.isMenuToggleKey(event.key())) {
            BetterElytraFlightClient.suppressMenuOpen();
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.config.save();
        ScreenSwitch.show(Minecraft.getInstance(), null);
    }
}
