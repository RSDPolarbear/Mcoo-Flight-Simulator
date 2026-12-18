package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.callout.CalloutHeights;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.flightplan.IlsController;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.keybind.KeyCombos;
import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.gui.panel.BindSpot;
import dev.betterelytra.gui.panel.PanelButton;
import dev.betterelytra.gui.panel.PanelKnob;
import dev.betterelytra.gui.panel.PanelStyle;
import dev.betterelytra.gui.panel.PanelSwitch;
import dev.betterelytra.gui.panel.PanelTextField;
import dev.betterelytra.gui.panel.ThreeWaySwitch;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.integration.FlightAssistantControlBridge;
import dev.betterelytra.integration.PilotView;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Aircraft-style switch panel: every module is laid out on one flat surface, no tabs or
 * sub-pages. The key-bind sockets sit at the bottom and are reached by dragging/scrolling.
 */
public final class HardcorePanelScreen extends Screen {
    private static final int DESIGN_WIDTH = 640;
    private static final int DESIGN_HEIGHT = 360;
    private static final int TOP = 26;
    private static final int MARGIN = 3;
    private static final int GAP = 2;
    private static final int MODE_WIDTH = 60;
    private static final int MODE_HEIGHT = 16;
    private static final int MODE_RED = 0xFFB3261E;
    private static final int MODE_RED_HOVER = 0xFFD84343;
    private static final int MODE_TEXT = 0xFFFFFFFF;
    /** HiOre cross-mod menu entry drawn in the top bar, mirroring the simple panel's hamburger. */
    private static final int MENU_X = 4;
    private static final int MENU_Y = 5;
    private static final int MENU_SIZE = 16;
    private static final int MENU_HOVER = 0x33FFFFFF;

    private static final int CALLOUT_HEIGHT = 84;
    private static final int MID_HEIGHT = 132;
    private static final int PLAN_HEIGHT = 36;
    private static final int DISPLAY_HEIGHT = 86;
    private static final int COMPUTER_HEIGHT = 86;
    private static final int KEYBIND_HEADER = 14;
    private static final int KEYBIND_ROW = 18;
    private static final int KEYBIND_FOOTER = 6;
    private static final String FA_SETUP_KEY =
            "key.category.flightassistant.main.open_flightassistant_setup";
    private static final String FA_MASTER_KEY =
            "key.category.flightassistant.main.toggle_enabled";

    private final Screen parent;
    private final BetterElytraConfig config;
    private final List<Card> cards = new ArrayList<>();
    private final List<TextLabel> labels = new ArrayList<>();
    private final MiniRouteMap routeMap = new MiniRouteMap();

    private int scroll;
    private int contentHeight;
    private int maxScroll;
    private double originX;
    private double originY;
    private double uiScale = 1.0;
    private KeyMapping listening;
    private boolean dragging;
    private double dragLastY;
    private String toast = "";
    private long toastUntil;

    private record Card(int x, int y, int width, int height, Component title) {
    }

    private record TextLabel(Component text, int x, int y) {
    }

    public HardcorePanelScreen(Screen parent) {
        super(Component.literal("COCKPIT PANEL"));
        this.parent = parent;
        this.config = BetterElytraFlightClient.config();
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.cards.clear();
        this.labels.clear();
        this.uiScale = Math.min(1.0, Math.min(
                (double) this.width / DESIGN_WIDTH,
                (double) this.height / DESIGN_HEIGHT));
        this.uiScale = Math.max(0.01, this.uiScale);
        this.originX = (this.width - DESIGN_WIDTH * this.uiScale) / 2.0;
        this.originY = (this.height - DESIGN_HEIGHT * this.uiScale) / 2.0;
        this.layout();        if (Boolean.getBoolean("betterelytra.debugLog")) {
            dev.betterelytra.BetterElytraFlight.LOGGER.info("panel init: scroll={} max={} screen={}x{} scale={} origin={},{} widgets={}",
                    this.scroll, this.maxScroll, this.width, this.height, this.uiScale,
                    this.originX, this.originY, this.children().size());
        }
    }

    private void layout() {
        int totalWidth = DESIGN_WIDTH - MARGIN * 2;

        int keybindHeight = this.keybindCardHeight();
        this.contentHeight = TOP + Math.max(DISPLAY_HEIGHT, COMPUTER_HEIGHT) + GAP + CALLOUT_HEIGHT + GAP
                + MID_HEIGHT + GAP + keybindHeight + MARGIN;
        this.maxScroll = Math.max(0, this.contentHeight - (DESIGN_HEIGHT - 4 - TOP));
        this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll);

        int y = TOP - this.scroll;
        int displayWidth = Math.min(300, (int) (totalWidth * 0.48));
        int computerWidth = totalWidth - displayWidth - GAP;

        this.cards.add(new Card(MARGIN, y, displayWidth, DISPLAY_HEIGHT, Component.literal("DISPLAYS")));
        this.buildModules(MARGIN, y, displayWidth, FlightAssistantControlBridge.displayModules(), true);

        int computersX = MARGIN + displayWidth + GAP;
        this.cards.add(new Card(computersX, y, computerWidth, COMPUTER_HEIGHT, Component.literal("COMPUTERS")));
        this.buildModules(computersX, y, computerWidth, FlightAssistantControlBridge.computerModules(), false);

        int topY = y + Math.max(DISPLAY_HEIGHT, COMPUTER_HEIGHT) + GAP;
        int calloutWidth = 310;
        int fdWidth = totalWidth - calloutWidth - GAP;
        this.cards.add(new Card(MARGIN, topY, calloutWidth, CALLOUT_HEIGHT, Component.literal("CALL OUTS")));
        this.buildCallouts(MARGIN, topY, calloutWidth);
        this.cards.add(new Card(MARGIN + calloutWidth + GAP, topY, fdWidth, CALLOUT_HEIGHT, Component.literal("FLIGHT DIRECTOR")));
        this.buildFlightAssistant(MARGIN + calloutWidth + GAP, topY, fdWidth);

        int midY = topY + CALLOUT_HEIGHT + GAP;
        int autoWidth = 300;
        int planWidth = totalWidth - autoWidth - GAP;
        int autoX = MARGIN;
        this.cards.add(new Card(autoX, midY, autoWidth, MID_HEIGHT, Component.literal("AUTOFLIGHT")));
        this.buildAutoflight(autoX, midY, autoWidth);

        int planX = autoX + autoWidth + GAP;
        this.cards.add(new Card(planX, midY, planWidth, MID_HEIGHT, Component.literal("FLIGHT PLAN")));
        this.buildFlightPlan(planX, midY, planWidth);

        int keyY = midY + MID_HEIGHT + GAP;
        this.cards.add(new Card(MARGIN, keyY, totalWidth, keybindHeight, Component.literal("KEY BIND")));
        this.buildKeybinds(MARGIN, keyY, totalWidth);
    }

    private void buildCallouts(int cardX, int cardY, int cardWidth) {
        int x0 = cardX + 6;
        int y0 = cardY + 14;
        int cellWidth = Math.min(36, (cardWidth - 12) / 8);

        this.addSwitch(x0, y0, cellWidth, 24, "总开关",
                () -> this.config.enabled, value -> {
                    this.config.enabled = value;
                    this.config.save();
                });
        for (int i = 0; i < CalloutHeights.VALUES.length; i++) {
            int threshold = CalloutHeights.VALUES[i];
            this.addSwitch(x0 + (i + 1) * cellWidth, y0, cellWidth, 24,
                    Integer.toString(threshold),
                    () -> this.config.isCalloutEnabled(threshold), value -> {
                        this.config.setCalloutEnabled(threshold, value);
                        this.config.save();
                    });
        }

        int secondY = y0 + 28;
        this.addSwitch(x0, secondY, 200, 38, "AIRBUS 音效",
                () -> FlightAssistantBridge.isReady() && this.config.airbusAlertSounds, value -> {
                    this.config.airbusAlertSounds = value;
                    this.config.save();
                    FlightAssistantBridge.setAirbusAlertSounds(value);
                });

        this.addKnob(x0 + 7 * cellWidth - 17, secondY, 34, 38, "音量", 0.0, 1.0,
                () -> this.config.volume, value -> {
                    this.config.volume = value;
                    this.config.save();
                }, value -> Math.round(value * 100) + "%");
    }

    private void buildFlightAssistant(int cardX, int cardY, int cardWidth) {
        int x0 = cardX + 4;
        int y0 = cardY + 14;
        int cellWidth = 84;

        this.addSwitch(x0, y0, cellWidth, 40, "FA 总开关",
                () -> FlightAssistantBridge.isReady() && FlightAssistantBridge.getGlobalBoolean("modEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("modEnabled", value));
        this.addSwitch(x0 + cellWidth, y0, cellWidth, 40, "HUD",
                () -> FlightAssistantBridge.isReady() && FlightAssistantBridge.getGlobalBoolean("hudEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("hudEnabled", value));
        this.addSwitch(x0 + 2 * cellWidth, y0, cellWidth, 40, "安全",
                () -> FlightAssistantBridge.isReady() && FlightAssistantBridge.getGlobalBoolean("safetyEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("safetyEnabled", value));

        this.addKnob(x0 + 3 * cellWidth + 4, y0, 44, 44, "告警音量", 0.0, 1.0,
                () -> FlightAssistantBridge.isReady() ? FlightAssistantBridge.getAlertVolume() : 1.0,
                value -> FlightAssistantBridge.setAlertVolume((float) value),
                value -> Math.round(value * 100) + "%");

        this.addButton(x0, y0 + 48, cardWidth - 8, 20, "FlightAssistant 设置", () -> {
            var screen = FlightAssistantBridge.createConfigScreen(this);
            if (screen != null && this.minecraft != null) {
                this.minecraft.setScreenAndShow(screen);
            }
        });
    }

    private void buildAutoflight(int cardX, int cardY, int cardWidth) {
        int y0 = cardY + 14;
        int directorWidth = 4 * 48;
        int directorX = cardX + (cardWidth - 8 - directorWidth) / 2;

        this.addSwitch(directorX, y0, 48, 22, "飞行指引",
                FlightAssistantControlBridge::getFlightDirectors, FlightAssistantControlBridge::setFlightDirectors);
        this.addSwitch(directorX + 52, y0, 48, 22, "自动油门",
                FlightAssistantControlBridge::getAutoThrust,
                value -> {
                    if (value && !this.allowAutoflightEngage("自动油门")) {
                        return;
                    }
                    FlightAssistantControlBridge.setAutoThrust(value);
                });
        this.addSwitch(directorX + 104, y0, 48, 22, "自动驾驶",
                FlightAssistantControlBridge::getAutopilot,
                value -> {
                    if (value && !this.allowAutoflightEngage("自动驾驶")) {
                        return;
                    }
                    FlightAssistantControlBridge.setAutopilot(value);
                });
        this.addSwitch(directorX + 156, y0, 48, 22, "盲降",
                IlsController::isEnabled, IlsController::setEnabled);

        int columnWidth = (cardWidth - 8) / 3;
        int switchWidth = 74;
        int blockWidth = 2 * columnWidth + switchWidth;
        int x0 = cardX + (cardWidth - blockWidth) / 2;
        int columnY = y0 + 26;
        this.addModeColumn(x0, columnY, switchWidth, "推力模式",
                new String[]{"进近", "剖面", "计划"},
                FlightAssistantControlBridge::getThrustMode, FlightAssistantControlBridge::setThrustMode);
        this.addModeColumn(x0 + columnWidth, columnY, switchWidth, "垂直模式",
                new String[]{"俯仰", "高度", "计划"},
                FlightAssistantControlBridge::getVerticalMode, FlightAssistantControlBridge::setVerticalMode);
        this.addModeColumn(x0 + 2 * columnWidth, columnY, switchWidth, "水平模式",
                new String[]{"航向", "坐标", "计划"},
                FlightAssistantControlBridge::getLateralMode, FlightAssistantControlBridge::setLateralMode);

        // Four thrust rows: manual approach speed, then the climb / cruise / descent power settings.
        int fieldY = y0 + 64;
        int rowHeight = 13;
        this.addField(x0, fieldY, "速度", FlightAssistantControlBridge.getTargetSpeed(), true,
                value -> FlightAssistantControlBridge.setTargetSpeed((int) value));
        this.addField(x0, fieldY + rowHeight, "巡航%", FlightAssistantControlBridge.getCruisePercent(), true,
                value -> FlightAssistantControlBridge.setCruisePercent((int) value));
        this.addField(x0, fieldY + rowHeight * 2, "爬升%", FlightAssistantControlBridge.getClimbPercent(), true,
                value -> FlightAssistantControlBridge.setClimbPercent((int) value));
        this.addField(x0, fieldY + rowHeight * 3, "下降%", FlightAssistantControlBridge.getDescendPercent(), true,
                value -> FlightAssistantControlBridge.setDescendPercent((int) value));

        int verticalX = x0 + columnWidth;
        this.addField(verticalX, fieldY, "俯仰", FlightAssistantControlBridge.getTargetPitch(), false,
                value -> FlightAssistantControlBridge.setTargetPitch((float) value));
        this.addField(verticalX, fieldY + rowHeight, "高度", FlightAssistantControlBridge.getTargetAltitude(), true,
                value -> FlightAssistantControlBridge.setTargetAltitude((int) value));

        int lateralX = x0 + 2 * columnWidth;
        this.addField(lateralX, fieldY, "航向", FlightAssistantControlBridge.getTargetHeading(), true,
                value -> FlightAssistantControlBridge.setTargetHeading((int) value));
        this.addField(lateralX, fieldY + rowHeight, "X", FlightAssistantControlBridge.getTargetX(), true,
                value -> FlightAssistantControlBridge.setTargetX((int) value));
        this.addField(lateralX, fieldY + rowHeight * 2, "Z", FlightAssistantControlBridge.getTargetZ(), true,
                value -> FlightAssistantControlBridge.setTargetZ((int) value));
    }

    private void addModeColumn(int x, int y, int width, String label, String[] options,
                               IntSupplier getter, IntConsumer setter) {
        Component[] labels = new Component[options.length];
        for (int i = 0; i < options.length; i++) {
            labels[i] = Component.literal(options[i]);
        }
        this.addRenderableWidget(new ThreeWaySwitch(x, y, width, 32, Component.literal(label), labels, getter, setter));
    }

    /**
     * Mcoo fork: the panel mirrors the core (FA) rule that autopilot / auto-throttle can only be
     * engaged while piloting an aircraft off the ground. The core setter enforces it as well; this
     * check only adds a hint so clicking the switch on the ground explains why nothing happened.
     */
    private boolean allowAutoflightEngage(String label) {
        if (!PilotView.inVehicle()) {
            this.showToast("只能在飞行载具中接通" + label);
            return false;
        }
        if (PilotView.onGround()) {
            this.showToast("离地后才能接通" + label);
            return false;
        }
        return true;
    }

    private void addField(int x, int y, String label, double value, boolean integer, DoubleConsumer setter) {
        this.labels.add(new TextLabel(Component.literal(label), x, y + 2));
        this.addRenderableWidget(new PanelTextField(x + 34, y, 40, 12, value, integer, setter));
    }

    private void buildFlightPlan(int cardX, int cardY, int cardWidth) {
        int x0 = cardX + 4;
        int y0 = cardY + 14;
        int inner = cardWidth - 8;
        // The route map takes a square on the right; the five action buttons shrink to the left.
        int mapSize = Math.min(MID_HEIGHT - 14, MiniRouteMap.MAX_SIZE);
        int buttonWidth = Math.max(80, inner - mapSize - GAP);
        int mapX = x0 + buttonWidth + GAP;
        this.routeMap.setBounds(mapX, y0, mapSize);

        this.addButton(x0, y0, buttonWidth, 20, "创建计划", () -> this.openScreen(new FlightPlanMapScreen(this)));
        this.addButton(x0, y0 + 24, buttonWidth, 20, "编辑当前", () -> this.openScreen(new FlightPlanMapScreen(this)));
        this.addButton(x0, y0 + 48, buttonWidth, 20, "保存", this::saveCurrentPlan);
        this.addButton(x0, y0 + 72, buttonWidth, 20, "载入", () -> this.openScreen(new FlightPlanListScreen(this)));
        this.addButton(x0, y0 + 96, buttonWidth, 20, "清除", this::clearCurrentPlan);
    }

    private void drawRouteMap(GuiGraphicsExtractor graphics) {
        RoutePlan plan = PlanManager.current();
        NavData data = NavDataStore.data();
        boolean pilot = PilotView.available();
        this.routeMap.render(graphics, this.font, plan, data, pilot,
                pilot ? PilotView.x() : 0.0,
                pilot ? PilotView.z() : 0.0,
                pilot ? PilotView.heading() : 0);
    }

    private void openScreen(Screen screen) {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(screen);
        }
    }

    private void saveCurrentPlan() {
        RoutePlan plan = PlanManager.current();
        if (plan == null) {
            this.showToast("没有可保存的飞行计划");
            return;
        }
        if (PlanManager.saveCurrent()) {
            this.showToast("已保存：" + plan.displayName());
        } else {
            this.showToast("保存失败");
        }
    }

    private void clearCurrentPlan() {
        PlanManager.clear();
        this.routeMap.invalidate();
        this.showToast("已清除飞行计划");
    }

    private void showToast(String message) {
        this.toast = message;
        this.toastUntil = System.currentTimeMillis() + 2500L;
    }

    private void buildModules(int cardX, int cardY, int cardWidth,
                              List<FlightAssistantControlBridge.ModuleRef> modules, boolean displays) {
        int x0 = cardX + 4;
        int y0 = cardY + 14;
        final int maxRows = 3;
        int columns = 6;
        if (modules.size() > columns * maxRows) {
            // Other mods can register extra FlightAssistant modules (for example Do a Barrel Roll's
            // roll / thrust computers). Widen the grid instead of letting a fourth row spill out of
            // the card and over the card below.
            columns = (modules.size() + maxRows - 1) / maxRows;
        }
        int cellWidth = Math.max(24, (cardWidth - 8) / columns);
        int cellHeight = 24;

        if (modules.isEmpty()) {
            this.labels.add(new TextLabel(Component.literal("未检测到 FlightAssistant"), x0, y0));
            return;
        }
        for (int i = 0; i < modules.size(); i++) {
            var module = modules.get(i);
            int column = i % columns;
            int row = i / columns;
            String label = this.fitLabel(module.label().getString(), cellWidth - 4);
            this.addSwitch(x0 + column * cellWidth, y0 + row * cellHeight, cellWidth, cellHeight, label,
                    () -> FlightAssistantControlBridge.isEnabled(module),
                    value -> FlightAssistantControlBridge.setEnabled(module, value));
        }
    }

    /** Truncates a module label so it cannot overrun a narrower grid cell. */
    private String fitLabel(String text, int width) {
        if (this.font == null || text == null || this.font.width(text) <= width) {
            return text;
        }
        String ellipsis = "…";
        int budget = Math.max(0, width - this.font.width(ellipsis));
        return this.font.plainSubstrByWidth(text, budget) + ellipsis;
    }

    /**
     * Keybind card contents, in display order (two columns, filled left to right). The panel's own
     * keys come first, then the FA keys; the FA master switch sits next to the panel key because
     * the two are the ones players change most.
     */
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
                        && !FA_SETUP_KEY.equals(name)
                        && !FA_MASTER_KEY.equals(name)) {
                    mappings.add(mapping);
                }
            }
        }
        return mappings;
    }

    /** Card height that just fits the keybind rows, so the card does not end in empty space. */
    private int keybindCardHeight() {
        int rows = Math.max(1, (this.keybindMappings().size() + 1) / 2);
        return KEYBIND_HEADER + rows * KEYBIND_ROW + KEYBIND_FOOTER;
    }

    private void buildKeybinds(int cardX, int cardY, int cardWidth) {
        List<KeyMapping> mappings = this.keybindMappings();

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
            Component label = Component.literal(prefix).append(Component.translatable(mapping.getName()));
            BindSpot spot = new BindSpot(x0 + column * (spotWidth + gap), y0 + row * KEYBIND_ROW,
                    spotWidth, spotHeight, mapping, label, () -> this.listening == mapping,
                    () -> {
                        this.listening = mapping;
                    });
            this.addRenderableWidget(spot);
        }
    }

    private void addSwitch(int x, int y, int width, int height, String label,
                           BooleanSupplier getter, Consumer<Boolean> setter) {
        this.addRenderableWidget(new PanelSwitch(x, y, width, height, Component.literal(label), getter, setter));
    }

    private void addKnob(int x, int y, int width, int height, String label, double min, double max,
                         DoubleSupplier getter, DoubleConsumer setter, DoubleFunction<String> format) {
        this.addRenderableWidget(new PanelKnob(x, y, width, height, Component.literal(label), min, max, getter, setter, format));
    }

    private void addButton(int x, int y, int width, int height, String label, Runnable onClick) {
        this.addRenderableWidget(new PanelButton(x, y, width, height, Component.literal(label), onClick));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int designMouseX = this.toDesignX(mouseX);
        int designMouseY = this.toDesignY(mouseY);

        graphics.pose().pushMatrix();
        graphics.pose().translate((float) this.originX, (float) this.originY);
        graphics.pose().scale((float) this.uiScale);

        graphics.enableScissor(0, TOP, DESIGN_WIDTH, DESIGN_HEIGHT - 4);
        for (Card card : this.cards) {
            this.drawCard(graphics, card);
        }
        for (TextLabel label : this.labels) {
            graphics.text(this.font, label.text(), label.x(), label.y(), PanelStyle.TEXT_DIM, true);
        }
        this.drawRouteMap(graphics);
        super.extractRenderState(graphics, designMouseX, designMouseY, partialTick);
        graphics.disableScissor();

        this.drawTopBar(graphics, designMouseX, designMouseY);
        if (System.currentTimeMillis() < this.toastUntil) {
            int width = this.font.width(this.toast) + 16;
            int x = DESIGN_WIDTH / 2 - width / 2;
            int y = DESIGN_HEIGHT - 18;
            graphics.fill(x, y - 2, x + width, y + 12, 0xDD11161C);
            graphics.centeredText(this.font, Component.literal(this.toast), DESIGN_WIDTH / 2, y, PanelStyle.ACCENT);
        }
        if (this.listening != null) {
            graphics.centeredText(this.font, Component.literal("按 Esc 取消 · 按下新按键"),
                    DESIGN_WIDTH / 2, DESIGN_HEIGHT - 16, PanelStyle.ACCENT);
        }
        graphics.pose().popMatrix();
    }

    private int toDesignX(double screenX) {
        return (int) Math.floor((screenX - this.originX) / this.uiScale);
    }

    private int toDesignY(double screenY) {
        return (int) Math.floor((screenY - this.originY) / this.uiScale);
    }

    private void drawCard(GuiGraphicsExtractor graphics, Card card) {
        if (card.y() + card.height() < TOP || card.y() > DESIGN_HEIGHT) {
            return;
        }
        PanelStyle.plate(graphics, card.x(), card.y(), card.width(), card.height());
        graphics.fill(card.x() + 1, card.y() + 1, card.x() + card.width() - 1, card.y() + 11, PanelStyle.PLATE_DARK);
        graphics.fill(card.x() + 1, card.y() + 11, card.x() + card.width() - 1, card.y() + 12, PanelStyle.EDGE_DARK);
        for (int lineY = card.y() + 14; lineY < card.y() + card.height() - 2; lineY += 4) {
            graphics.fill(card.x() + 2, lineY, card.x() + card.width() - 2, lineY + 1, 0x06FFFFFF);
        }
        PanelStyle.screw(graphics, card.x() + 2, card.y() + 2);
        PanelStyle.screw(graphics, card.x() + card.width() - 5, card.y() + 2);
        PanelStyle.screw(graphics, card.x() + 2, card.y() + card.height() - 5);
        PanelStyle.screw(graphics, card.x() + card.width() - 5, card.y() + card.height() - 5);
        graphics.text(this.font, card.title(), card.x() + 7, card.y() + 2, PanelStyle.TEXT_TITLE, true);
    }

    private void drawTopBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, DESIGN_WIDTH, TOP, 0xFF0B0E11);
        graphics.fill(0, TOP - 1, DESIGN_WIDTH, TOP, PanelStyle.EDGE_LIGHT);
        this.drawMenuButton(graphics, mouseX, mouseY);
        graphics.centeredText(this.font, Component.literal("FLIGHT PANEL"), DESIGN_WIDTH / 2, 3, PanelStyle.TEXT_TITLE);
        graphics.centeredText(this.font, Component.literal("Mcoo Flight Simulator"), DESIGN_WIDTH / 2, 13, PanelStyle.TEXT_DIM);

        int modeX = this.modeX();
        boolean hovered = this.isInside(mouseX, mouseY, modeX, 4, MODE_WIDTH, MODE_HEIGHT);
        graphics.fill(modeX, 4, modeX + MODE_WIDTH, 4 + MODE_HEIGHT,
                hovered ? MODE_RED_HOVER : MODE_RED);
        graphics.fill(modeX, 4, modeX + MODE_WIDTH, 5, 0xFFE57373);
        graphics.fill(modeX, 4 + MODE_HEIGHT - 1, modeX + MODE_WIDTH, 4 + MODE_HEIGHT, 0xFF6B1510);
        PanelStyle.textCentered(graphics, this.font, "SIMPLE",
                modeX + MODE_WIDTH / 2, 8, MODE_TEXT);
    }

    private int modeX() {
        return DESIGN_WIDTH - MARGIN - MODE_WIDTH;
    }

    /**
     * Top-left hamburger: the same HiOre cross-mod switcher entry the simple panel has in its
     * title bar. The hardcore panel is not a HiOre scene, so HiOre's drawer cannot be opened on
     * top of it; the button hands over to the HiOre simple panel with the drawer already open and
     * keeps this panel as the parent, so dismissing the simple panel comes straight back here.
     */
    private void drawMenuButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.isInside(mouseX, mouseY, MENU_X, MENU_Y, MENU_SIZE, MENU_SIZE)) {
            graphics.fill(MENU_X, MENU_Y, MENU_X + MENU_SIZE, MENU_Y + MENU_SIZE, MENU_HOVER);
        }
        int left = MENU_X + 3;
        int right = MENU_X + MENU_SIZE - 3;
        for (int bar = 0; bar < 3; bar++) {
            int barY = MENU_Y + 4 + bar * 3;
            graphics.fill(left, barY, right, barY + 1, PanelStyle.TEXT_TITLE);
        }
    }

    private void openModMenu() {
        if (this.minecraft == null) {
            return;
        }
        Screen menu = HiOreSupport.createSimpleScreenWithModMenu(this);
        if (menu == null) {
            this.showToast("HiOre 未安装，无法打开模组菜单");
            return;
        }
        this.config.save();
        this.minecraft.setScreenAndShow(menu);
    }

    private boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void switchToSimple() {
        this.config.uiMode = "simple";
        this.config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(BetterElytraFlightClient.createConfiguredScreen(this.parent));
        }
    }

    private MouseButtonEvent toDesign(MouseButtonEvent event) {
        return new MouseButtonEvent(
                (event.x() - this.originX) / this.uiScale,
                (event.y() - this.originY) / this.uiScale,
                event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent designEvent = this.toDesign(event);
        if (designEvent.button() == 0 && this.isInside(designEvent.x(), designEvent.y(),
                MENU_X, MENU_Y, MENU_SIZE, MENU_SIZE)) {
            this.openModMenu();
            return true;
        }
        if (designEvent.button() == 0 && this.isInside(designEvent.x(), designEvent.y(),
                this.modeX(), 4, MODE_WIDTH, MODE_HEIGHT)) {
            this.switchToSimple();
            return true;
        }
        // The mini map eats its own drag before the panel's drag-to-scroll handler sees it.
        if (designEvent.button() == 0 && designEvent.y() >= TOP && designEvent.y() <= DESIGN_HEIGHT - 4
                && this.routeMap.contains(designEvent.x(), designEvent.y())) {
            this.routeMap.beginDrag(designEvent.x(), designEvent.y());
            return true;
        }
        boolean overWidget = false;
        for (var child : this.children()) {
            if (child.isMouseOver(designEvent.x(), designEvent.y())) {
                overWidget = true;
                break;
            }
        }
        boolean handled = super.mouseClicked(designEvent, doubleClick);
        if (!overWidget && designEvent.button() == 0
                && designEvent.y() >= TOP && designEvent.y() <= DESIGN_HEIGHT - 4) {
            this.dragging = true;
            this.dragLastY = designEvent.y();
            return true;
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        MouseButtonEvent designEvent = this.toDesign(event);
        PanelKnob active = PanelKnob.activeDrag();
        if (active != null) {
            active.dragTo(designEvent.y());
            return true;
        }
        if (this.routeMap.isDragging()) {
            this.routeMap.dragTo(designEvent.x(), designEvent.y());
            return true;
        }
        if (this.dragging) {
            this.applyDragScroll(designEvent.y());
            return true;
        }
        return super.mouseDragged(designEvent, dragX / this.uiScale, dragY / this.uiScale);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        double designY = (mouseY - this.originY) / this.uiScale;
        if (this.dragging) {
            this.applyDragScroll(designY);
        }
        super.mouseMoved((mouseX - this.originX) / this.uiScale, designY);
    }

    private void applyDragScroll(double mouseY) {
        int next = Mth.clamp((int) (this.scroll + (this.dragLastY - mouseY)), 0, this.maxScroll);
        this.dragLastY = mouseY;
        if (next != this.scroll) {
            this.scroll = next;
            this.rebuildWidgets();
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        PanelKnob active = PanelKnob.activeDrag();
        if (active != null) {
            active.stopDrag();
        }
        this.routeMap.endDrag();
        this.dragging = false;
        return super.mouseReleased(this.toDesign(event));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double designX = (mouseX - this.originX) / this.uiScale;
        double designY = (mouseY - this.originY) / this.uiScale;
        if (designY >= TOP && designY <= DESIGN_HEIGHT - 4 && this.maxScroll > 0) {
            int next = Mth.clamp((int) (this.scroll - scrollY * 20.0), 0, this.maxScroll);
            if (next != this.scroll) {
                this.scroll = next;
                this.rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(designX, designY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.listening != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                this.listening = null;
                return true;
            }
            KeyMapping mapping = this.listening;
            this.listening = null;
            KeyCombos.bind(mapping, List.of(event.key()), this.minecraft);
            this.rebuildWidgets();
            return true;
        }
        if (!(this.getFocused() instanceof EditBox)
                && dev.betterelytra.BetterElytraFlightClient.isMenuToggleKey(event.key())) {
            dev.betterelytra.BetterElytraFlightClient.suppressMenuOpen();
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(null);
        }
    }
}
