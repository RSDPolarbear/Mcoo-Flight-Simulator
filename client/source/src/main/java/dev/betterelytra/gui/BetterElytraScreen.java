package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.callout.CalloutHeights;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.integration.BarrelRollBridge;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.keybind.KeyCombos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/**
 * The unified settings screen: page 1 covers altitude callouts plus FlightAssistant,
 * page 2 covers the stripped-down Do a Barrel Roll camera roll.
 */
public final class BetterElytraScreen extends Screen {
    private static final int TAB_Y = 26;
    private static final int CONTENT_TOP = 52;
    private static final int BOTTOM_MARGIN = 30;
    private static final int ROW = 20;
    private static final int ROW_GAP = 4;

    private final Screen parent;
    private final BetterElytraConfig config;
    private final List<Label> labels = new ArrayList<>();
    private final Map<KeyMapping, Button> keybindButtons = new LinkedHashMap<>();

    private int page;
    private int flightSubPage;
    private int scroll;
    private int contentHeight;
    private int rowY;
    private KeyMapping listening;

    public BetterElytraScreen(Screen parent) {
        this(parent, 0);
    }

    public BetterElytraScreen(Screen parent, int page) {
        super(Component.translatable("screen.better_elytra_flight.title"));
        this.parent = parent;
        this.page = Mth.clamp(page, 0, 1);
        this.config = BetterElytraFlightClient.config();
    }

    private record Label(Component text, int x, int y) {
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.labels.clear();
        this.keybindButtons.clear();
        this.listening = null;

        this.addRenderableWidget(Button.builder(Component.literal("硬核面板"), button -> {
            this.config.uiMode = "hardcore";
            this.config.save();
            if (this.minecraft != null) {
                this.minecraft.setScreenAndShow(new HardcorePanelScreen(this));
            }
        }).bounds(6, 6, 112, 18).build());

        int center = this.width / 2;
        int tabGap = 4;
        int tabWidth = Math.min(120, (this.width - 40 - tabGap) / 2);
        int totalTabs = tabWidth * 2 + tabGap;
        int tabStart = center - totalTabs / 2;
        for (int i = 0; i < 2; i++) {
            int tab = i;
            this.addRenderableWidget(Button.builder(tabText(i), button -> this.switchPage(tab))
                    .bounds(tabStart + i * (tabWidth + tabGap), TAB_Y, tabWidth, ROW).build());
        }

        if (this.page == 0) {
            if (this.flightSubPage == 1) {
                this.buildAlertsPage();
            } else {
                this.buildFlightPage();
            }
        } else {
            this.buildRollPage();
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                .bounds(center - 60, this.height - 26, 120, ROW).build());

        this.contentHeight = Math.max(0, this.rowY + this.scroll - CONTENT_TOP);
    }

    private void scheduleRebuild() {
        if (this.minecraft != null) {
            this.minecraft.execute(this::rebuildWidgets);
        }
    }

    private void switchPage(int newPage) {
        if (this.page == newPage) {
            if (newPage == 0 && this.flightSubPage == 1) {
                this.flightSubPage = 0;
                this.scroll = 0;
                this.scheduleRebuild();
            }
            return;
        }
        this.page = newPage;
        this.flightSubPage = 0;
        this.scroll = 0;
        this.scheduleRebuild();
    }

    private Component tabText(int index) {
        Component name = Component.translatable(index == 0
                ? "screen.better_elytra_flight.tab.flight"
                : "screen.better_elytra_flight.tab.roll");
        if (this.page == index) {
            return Component.literal("▶ ").withStyle(ChatFormatting.YELLOW).append(name.copy().withStyle(ChatFormatting.WHITE));
        }
        return name.copy().withStyle(ChatFormatting.GRAY);
    }

    private int left() {
        return Math.max(8, this.width / 2 - 200);
    }

    private int contentWidth() {
        return Math.min(400, this.width - 16);
    }

    private boolean inViewport(int y, int height) {
        return y >= CONTENT_TOP - 4 && y + height <= this.height - BOTTOM_MARGIN;
    }

    private void header(String key) {
        if (this.rowY > CONTENT_TOP - this.scroll) {
            this.rowY += 4;
        }
        this.labels.add(new Label(Component.translatable(key).withStyle(ChatFormatting.AQUA), this.left(), this.rowY));
        this.rowY += 14;
    }

    private void buildAlertsPage() {
        int left = this.left();
        int width = this.contentWidth();
        this.rowY = CONTENT_TOP - this.scroll;

        this.button(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.menu.back_flight"),
                button -> {
                    this.flightSubPage = 0;
                    this.scroll = 0;
                    this.scheduleRebuild();
                });
        this.rowY += ROW + ROW_GAP + 4;

        this.header("screen.better_elytra_flight.section.callouts");
        int half = (width - ROW_GAP) / 2;
        this.toggle(left, this.rowY, half, Component.translatable("screen.better_elytra_flight.callouts_enabled"),
                this.config.enabled, value -> {
                    this.config.enabled = value;
                    this.config.save();
                });
        this.slider(left + half + ROW_GAP, this.rowY, half, Component.translatable("screen.better_elytra_flight.volume"),
                0.0, 1.0, this.config.volume, value -> Component.literal(Math.round(value * 100) + "%"),
                value -> this.config.volume = value, () -> this.config.save());
        this.rowY += ROW + ROW_GAP;

        int cell = (width - ROW_GAP * 6) / 7;
        for (int i = 0; i < CalloutHeights.VALUES.length; i++) {
            int threshold = CalloutHeights.VALUES[i];
            this.toggle(left + i * (cell + ROW_GAP), this.rowY, cell, Component.literal(Integer.toString(threshold)),
                    this.config.isCalloutEnabled(threshold), value -> {
                        this.config.setCalloutEnabled(threshold, value);
                        this.config.save();
                    });
        }
        this.rowY += ROW + ROW_GAP + 4;

        this.header("screen.better_elytra_flight.section.alert_sounds");
        this.toggle(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.airbus_sounds"),
                this.config.airbusAlertSounds && FlightAssistantBridge.isReady(), value -> {
                    this.config.airbusAlertSounds = value;
                    this.config.save();
                    FlightAssistantBridge.setAirbusAlertSounds(value);
                });
        if (!FlightAssistantBridge.isReady()) {
            this.labels.add(new Label(Component.translatable("screen.better_elytra_flight.fa_missing")
                    .withStyle(ChatFormatting.DARK_GRAY), left + 4, this.rowY + ROW + 2));
            this.rowY += ROW + 12;
        } else {
            this.rowY += ROW + ROW_GAP;
        }
    }

    private void buildFlightPage() {
        int left = this.left();
        int width = this.contentWidth();
        this.rowY = CONTENT_TOP - this.scroll;
        int half = (width - ROW_GAP) / 2;

        this.header("screen.better_elytra_flight.section.flightassistant");
        int third = (width - ROW_GAP * 2) / 3;
        boolean faReady = FlightAssistantBridge.isReady();
        this.toggle(left, this.rowY, third, Component.translatable("screen.better_elytra_flight.fa_mod"),
                faReady && FlightAssistantBridge.getGlobalBoolean("modEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("modEnabled", value));
        this.toggle(left + third + ROW_GAP, this.rowY, third, Component.translatable("screen.better_elytra_flight.fa_hud"),
                faReady && FlightAssistantBridge.getGlobalBoolean("hudEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("hudEnabled", value));
        this.toggle(left + (third + ROW_GAP) * 2, this.rowY, third, Component.translatable("screen.better_elytra_flight.fa_safety"),
                faReady && FlightAssistantBridge.getGlobalBoolean("safetyEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("safetyEnabled", value));
        this.rowY += ROW + ROW_GAP;

        this.slider(left, this.rowY, half, Component.translatable("screen.better_elytra_flight.alert_volume"),
                0.0, 1.0, FlightAssistantBridge.isReady() ? FlightAssistantBridge.getAlertVolume() : 1.0,
                value -> Component.literal(Math.round(value * 100) + "%"),
                value -> FlightAssistantBridge.setAlertVolume((float) value), () -> {
                });
        Button faConfig = this.button(left + half + ROW_GAP, this.rowY, half,
                Component.translatable("screen.better_elytra_flight.open_fa_config"), button -> {
                    Screen screen = FlightAssistantBridge.createConfigScreen(this);
                    if (screen != null) {
                        this.minecraft.setScreenAndShow(screen);
                    }
                });
        faConfig.active = FlightAssistantBridge.isPresent();
        this.rowY += ROW + ROW_GAP + 4;

        this.button(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.menu.alerts"),
                button -> {
                    this.flightSubPage = 1;
                    this.scroll = 0;
                    this.scheduleRebuild();
                });
        this.rowY += ROW + ROW_GAP + 4;

        this.header("screen.better_elytra_flight.section.keybinds");
        List<KeyMapping> mappings = new ArrayList<>();
        if (BetterElytraFlightClient.openMenuKey() != null) {
            mappings.add(BetterElytraFlightClient.openMenuKey());
        }
        if (BetterElytraFlightClient.ilsToggleKey() != null
                && !isHiddenSimpleKeybind(BetterElytraFlightClient.ilsToggleKey().getName())) {
            mappings.add(BetterElytraFlightClient.ilsToggleKey());
        }
        if (this.minecraft != null) {
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                if (mapping.getName().startsWith("key.category.flightassistant.")
                        && !isHiddenSimpleKeybind(mapping.getName())) {
                    mappings.add(mapping);
                }
            }
        }
        this.keybindGrid(left, width, mappings);
    }

    private static boolean isHiddenSimpleKeybind(String name) {
        return "key.category.flightassistant.main.open_flightassistant_setup".equals(name)
                || "key.category.flightassistant.main.autopilot_disconnect".equals(name)
                || "key.category.flightassistant.main.hide_current_alert".equals(name)
                || "key.category.flightassistant.main.show_hidden_alert".equals(name)
                || "key.category.flightassistant.main.global_automation_override".equals(name)
                || "key.better_elytra_flight.toggle_ils".equals(name);
    }

    private static boolean isHiddenRollKeybind(String name) {
        return switch (name) {
            case "key.do_a_barrel_roll.pitch_up",
                 "key.do_a_barrel_roll.pitch_down",
                 "key.do_a_barrel_roll.yaw_left",
                 "key.do_a_barrel_roll.yaw_right",
                 "key.do_a_barrel_roll.roll_left",
                 "key.do_a_barrel_roll.roll_right" -> true;
            default -> false;
        };
    }

    private void buildRollPage() {
        int left = this.left();
        int width = this.contentWidth();
        int half = (width - ROW_GAP) / 2;
        this.rowY = CONTENT_TOP - this.scroll;

        this.header("screen.better_elytra_flight.section.roll");
        boolean dabrReady = BarrelRollBridge.isReady();
        this.toggle(left, this.rowY, half, Component.translatable("screen.better_elytra_flight.roll_enabled"),
                dabrReady && BarrelRollBridge.getBoolean("getModEnabled"),
                value -> BarrelRollBridge.setBoolean("setModEnabled", value));
        this.toggle(left + half + ROW_GAP, this.rowY, half, Component.translatable("screen.better_elytra_flight.roll_banking"),
                dabrReady && this.config.bankingEnabled, value -> {
                    this.config.bankingEnabled = value;
                    this.config.save();
                    BarrelRollBridge.setBoolean("setEnableBanking", value);
                });
        this.rowY += ROW + ROW_GAP;

        this.labels.add(new Label(Component.translatable("screen.better_elytra_flight.roll_note")
                .withStyle(ChatFormatting.DARK_GRAY), left, this.rowY));
        this.rowY += 14;
        if (!dabrReady) {
            this.labels.add(new Label(Component.translatable("screen.better_elytra_flight.dabr_missing")
                    .withStyle(ChatFormatting.DARK_GRAY), left, this.rowY));
            this.rowY += 12;
        }

        this.header("screen.better_elytra_flight.section.sensitivity");
        this.sensitivitySlider(left, width, "pitch", "getDesktopPitch", "setDesktopPitch");
        this.sensitivitySlider(left, width, "yaw", "getDesktopYaw", "setDesktopYaw");
        this.sensitivitySlider(left, width, "roll", "getDesktopRoll", "setDesktopRoll");
        this.smoothingSlider(left, width, "pitch", "getSmoothingPitch", "setSmoothingPitch");
        this.smoothingSlider(left, width, "yaw", "getSmoothingYaw", "setSmoothingYaw");
        this.smoothingSlider(left, width, "roll", "getSmoothingRoll", "setSmoothingRoll");

        this.toggle(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.roll_invert_pitch"),
                dabrReady && BarrelRollBridge.getBoolean("getInvertPitch"),
                value -> BarrelRollBridge.setBoolean("setInvertPitch", value));
        this.rowY += ROW + ROW_GAP + 4;

        this.header("screen.better_elytra_flight.section.controller");
        this.controllerSlider(left, width, "pitch", "getControllerPitch", "setControllerPitch");
        this.controllerSlider(left, width, "yaw", "getControllerYaw", "setControllerYaw");
        this.controllerSlider(left, width, "roll", "getControllerRoll", "setControllerRoll");
        this.labels.add(new Label(Component.translatable("screen.better_elytra_flight.controller.note")
                .withStyle(ChatFormatting.DARK_GRAY), left + 4, this.rowY));
        this.rowY += 14 + ROW_GAP;

        this.header("screen.better_elytra_flight.section.keybinds");
        List<KeyMapping> mappings = new ArrayList<>();
        if (this.minecraft != null) {
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                String name = mapping.getName();
                if (name.startsWith("key.do_a_barrel_roll.")
                        && !name.equals("key.do_a_barrel_roll.open_config")
                        && !name.equals("key.do_a_barrel_roll.toggle_thrust")
                        && !name.equals("key.do_a_barrel_roll.thrust_forward")
                        && !name.equals("key.do_a_barrel_roll.thrust_backward")
                        && !isHiddenRollKeybind(name)) {
                    mappings.add(mapping);
                }
            }
        }
        if (BetterElytraFlightClient.openMenuKey() != null) {
            mappings.add(BetterElytraFlightClient.openMenuKey());
        }
        this.keybindGrid(left, width, mappings);
    }

    private void sensitivitySlider(int left, int width, String labelKey, String getter, String setter) {
        double value = BarrelRollBridge.isReady() ? BarrelRollBridge.getDouble(getter) : 1.0;
        this.slider(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.sensitivity." + labelKey),
                0.1, 3.0, value, actual -> Component.literal(String.format("%.2f", actual)),
                actual -> BarrelRollBridge.setDouble(setter, actual), () -> {
                });
        this.rowY += ROW + ROW_GAP;
    }

    /**
     * Do a Barrel Roll's smoothing (damping) sliders. 0 = no damping, 5 = heavy damping;
     * this mirrors the 0.0-5.0 step 0.1 sliders in DaBR's own screen.
     */
    private void smoothingSlider(int left, int width, String labelKey, String getter, String setter) {
        double value = BarrelRollBridge.isReady() ? BarrelRollBridge.getDouble(getter) : 0.0;
        this.slider(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.damping." + labelKey),
                0.0, 5.0, value, actual -> Component.literal(String.format("%.1f", actual)),
                actual -> BarrelRollBridge.setDouble(setter, Math.round(actual * 10.0) / 10.0), () -> {
                });
        this.rowY += ROW + ROW_GAP;
    }

    private void controllerSlider(int left, int width, String labelKey, String getter, String setter) {
        double value = BarrelRollBridge.isReady() ? BarrelRollBridge.getDouble(getter) : 1.0;
        this.slider(left, this.rowY, width, Component.translatable("screen.better_elytra_flight.controller." + labelKey),
                0.1, 3.0, value, actual -> Component.literal(String.format("%.2f", actual)),
                actual -> BarrelRollBridge.setDouble(setter, actual), () -> {
                });
        this.rowY += ROW + ROW_GAP;
    }

    private void keybindGrid(int left, int width, List<KeyMapping> mappings) {
        if (mappings.isEmpty()) {
            this.labels.add(new Label(Component.translatable("screen.better_elytra_flight.no_keybinds")
                    .withStyle(ChatFormatting.DARK_GRAY), left + 4, this.rowY));
            this.rowY += 14;
            return;
        }
        int columnWidth = (width - ROW_GAP) / 2;
        for (int i = 0; i < mappings.size(); i++) {
            int column = i % 2;
            int row = i / 2;
            int x = left + column * (columnWidth + ROW_GAP);
            int y = this.rowY + row * (ROW + ROW_GAP);
            this.keybind(x, y, columnWidth, mappings.get(i));
        }
        this.rowY += ((mappings.size() + 1) / 2) * (ROW + ROW_GAP);
    }

    private void keybind(int x, int y, int width, KeyMapping mapping) {
        if (!this.inViewport(y, ROW)) {
            return;
        }
        Button button = Button.builder(keybindText(mapping), pressed -> {
            this.listening = mapping;
            pressed.setMessage(Component.translatable("screen.better_elytra_flight.press_key")
                    .withStyle(ChatFormatting.YELLOW));
        }).bounds(x, y, width, ROW).build();
        this.keybindButtons.put(mapping, button);
        this.addRenderableWidget(button);
    }

    private Component keybindText(KeyMapping mapping) {
        return Component.translatable(mapping.getName()).copy().withStyle(ChatFormatting.WHITE)
                .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                .append(KeyCombos.display(mapping).copy().withStyle(ChatFormatting.GRAY));
    }

    private void toggle(int x, int y, int width, Component label, boolean initial, Consumer<Boolean> onChange) {
        if (!this.inViewport(y, ROW)) {
            return;
        }
        final boolean[] state = {initial};
        Button button = Button.builder(toggleText(label, initial), pressed -> {
            state[0] = !state[0];
            pressed.setMessage(toggleText(label, state[0]));
            onChange.accept(state[0]);
        }).bounds(x, y, width, ROW).build();
        this.addRenderableWidget(button);
    }

    private Component toggleText(Component label, boolean enabled) {
        return label.copy().withStyle(ChatFormatting.WHITE)
                .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(enabled ? "screen.better_elytra_flight.on" : "screen.better_elytra_flight.off")
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private Button button(int x, int y, int width, Component label, Button.OnPress onPress) {
        Button button = Button.builder(label, onPress).bounds(x, y, width, ROW).build();
        if (this.inViewport(y, ROW)) {
            this.addRenderableWidget(button);
        }
        return button;
    }

    private void slider(int x, int y, int width, Component label, double min, double max, double value,
                        DoubleFunction<Component> format, DoubleConsumer onChange, Runnable onCommit) {
        if (!this.inViewport(y, ROW)) {
            return;
        }
        this.addRenderableWidget(new ValueSlider(x, y, width, label, min, max, value, format, onChange, onCommit));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.listening != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                this.listening = null;
                this.scheduleRebuild();
                return true;
            }
            KeyMapping mapping = this.listening;
            this.listening = null;
            KeyCombos.bind(mapping, List.of(event.key()), this.minecraft);
            this.scheduleRebuild();
            return true;
        }
        if (dev.betterelytra.BetterElytraFlightClient.isMenuToggleKey(event.key())) {
            dev.betterelytra.BetterElytraFlightClient.suppressMenuOpen();
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int viewport = this.height - BOTTOM_MARGIN - CONTENT_TOP;
        int max = Math.max(0, this.contentHeight - viewport);
        if (max > 0 && mouseY >= CONTENT_TOP - 4 && mouseY <= this.height - BOTTOM_MARGIN) {
            int next = Mth.clamp((int) (this.scroll - scrollY * 24.0), 0, max);
            if (next != this.scroll) {
                this.scroll = next;
                this.rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelLeft = this.left() - 10;
        int panelRight = this.left() + this.contentWidth() + 10;
        int panelTop = TAB_Y + ROW + 4;
        int panelBottom = this.height - BOTTOM_MARGIN;
        graphics.fill(panelLeft, panelTop, panelRight, panelBottom, 0x66000000);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
        for (Label label : this.labels) {
            if (label.y() >= CONTENT_TOP - 12 && label.y() + 10 <= this.height - BOTTOM_MARGIN) {
                graphics.text(this.font, label.text(), label.x(), label.y(), 0xFFFFFFFF);
            }
        }
        int viewport = this.height - BOTTOM_MARGIN - CONTENT_TOP;
        if (this.contentHeight > viewport) {
            int barHeight = Math.max(16, viewport * viewport / Math.max(1, this.contentHeight));
            int barY = CONTENT_TOP + (int) ((viewport - barHeight)
                    * (this.scroll / (float) Math.max(1, this.contentHeight - viewport)));
            graphics.fill(this.width - 8, CONTENT_TOP, this.width - 3, this.height - BOTTOM_MARGIN, 0x50000000);
            graphics.fill(this.width - 8, barY, this.width - 3, barY + barHeight, 0xFFB0B0B0);
        }
        if (this.listening != null) {
            graphics.centeredText(this.font, Component.translatable("screen.better_elytra_flight.press_key_hint")
                    .withStyle(ChatFormatting.YELLOW), this.width / 2, this.height - 42, 0xFFFFFFFF);
        }
    }

    @Override
    public void onClose() {
        this.config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    private static final class ValueSlider extends AbstractSliderButton {
        private final Component label;
        private final double min;
        private final double max;
        private final DoubleFunction<Component> format;
        private final DoubleConsumer onChange;
        private final Runnable onCommit;

        private ValueSlider(int x, int y, int width, Component label, double min, double max, double value,
                            DoubleFunction<Component> format, DoubleConsumer onChange, Runnable onCommit) {
            super(x, y, width, ROW, Component.empty(), max == min ? 0.0 : (Mth.clamp(value, min, max) - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.format = format;
            this.onChange = onChange;
            this.onCommit = onCommit;
            this.updateMessage();
        }

        private double actual() {
            return this.min + this.value * (this.max - this.min);
        }

        @Override
        protected void updateMessage() {
            this.setMessage(this.label.copy().withStyle(ChatFormatting.WHITE)
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(this.format.apply(this.actual())));
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(this.actual());
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            this.onCommit.run();
        }
    }
}

