package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.integration.BarrelRollBridge;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.hiore.adapter262.HiOreHost;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.ControlSize;
import dev.hiore.components.IWidgetFactory;
import dev.hiore.components.IconKey;
import dev.hiore.components.IconRegistry;
import dev.hiore.components.IconSpec;
import dev.hiore.components.KeyConflictPolicy;
import dev.hiore.components.LabelOverflow;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreButton;
import dev.hiore.components.OreIconButton;
import dev.hiore.components.OreIcons;
import dev.hiore.components.OreKeybind;
import dev.hiore.components.OreLabel;
import dev.hiore.components.OreScrollPane;
import dev.hiore.components.OreSlider;
import dev.hiore.components.OreSurface;
import dev.hiore.components.OreToggle;
import dev.hiore.components.OreTabs;
import dev.hiore.components.OreWidget;
import dev.hiore.components.ScrollBarPolicy;
import dev.hiore.components.SliderMode;
import dev.hiore.components.SurfaceVariant;
import dev.hiore.components.TextAlign;
import dev.hiore.components.layout.OreLayoutGroup;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.core.geom.Insets;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ButtonVariant;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * HiOre simple panel built directly against the public widget API, following the
 * official example's fixed-width scroll-content pattern.
 */
public final class HiOreSimpleScreen extends Screen {
    private static final int CONTENT_WIDTH =
            SizeToken.SCENE_WIDE.value() - Space.XXS.value() * 2;
    private static final IconKey TAB_ICON_SETTINGS = IconKey.of("elytra_flight_simulator:settings");
    private static final IconKey TAB_ICON_ABOUT = IconKey.of("elytra_flight_simulator:about");

    private final Screen parent;
    private final BetterElytraConfig config;
    private final List<SliderBinding> sliders = new ArrayList<>();
    private HiOreHost host;
    private OreLayoutGroup contentHost;
    private OreWidget settingsPage;
    private OreWidget aboutPage;

    public HiOreSimpleScreen(Screen parent) {
        super(Component.translatable("screen.better_elytra_flight.title"));
        this.parent = parent;
        this.config = BetterElytraFlightClient.config();
    }

    @Override
    protected void init() {
        if (this.host != null) {
            this.host.unmount();
            this.host = null;
        }
        this.clearWidgets();
        this.sliders.clear();

        IWidgetFactory<OreWidget> factory = this::buildRoot;
        SceneModel model = new SceneModel(
                SizeToken.SCENE_WIDE,
                SizeToken.MODAL_W_MD,
                OreTokens.DARK,
                Space.XXS,
                Space.SM,
                List.of(factory));
        this.host = HiOreHost.mount(this, model);
    }

    private OreWidget buildRoot(ComponentContext context) {
        OreLayoutGroup root = new OreLayoutGroup(context, LayoutStyle.Direction.COLUMN);
        root.style().width(CONTENT_WIDTH).gap(Space.XXS.value()).flexGrow(1.0f);

        OreLabel title = new OreLabel(context, new LiteralText("Mcoo Flight Simulator · 简单面板"),
                TypeRole.HEADING, LabelOverflow.ELLIPSIS, SizeToken.MODAL_W_SM.value());
        title.style().width(SizeToken.MODAL_W_SM.value());
        OreButton hardcore = new OreButton(context, ButtonVariant.DANGER, ControlSize.SM,
                new LiteralText("硬核面板"), this::openHardcore);
        hardcore.style().width(SizeToken.MODAL_OK_W.value());
        OreIconButton modSwitcher = new OreIconButton(context, OreIcons.MENU, 16,
                this::openModSwitcher);
        modSwitcher.setHitPadding(4f);
        OreLayoutGroup headerLeading = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        headerLeading.style().alignItems(LayoutStyle.Align.CENTER).gap(Space.SM.value());
        headerLeading.addChild(modSwitcher);
        headerLeading.addChild(title);
        OreLayoutGroup header = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        header.style()
                .height(SizeToken.CONTROL_HEIGHT_LG.value())
                .flexShrink(0f)
                .alignItems(LayoutStyle.Align.CENTER)
                .justifyContent(LayoutStyle.Justify.SPACE_BETWEEN)
                .gap(Space.SM.value())
                // The MENU bitmap has a 2px margin inside its 16x16 box; pull the row 2px left
                // so the glyph lines up with the content text below.
                .padding(new Insets(0f, Space.SM.value(), 0f,
                        Space.XS.value() + Space.XXS.value()));
        header.addChild(headerLeading);
        header.addChild(hardcore);
        root.addChild(header);

        registerTabIcons();
        OreTabs tabs = new OreTabs(context, OreTabs.TabPlacement.TOP, List.of(
                OreTabs.Tab.of(new LiteralText("设置"), TAB_ICON_SETTINGS),
                OreTabs.Tab.of(new LiteralText("关于"), TAB_ICON_ABOUT)));
        tabs.style().width(CONTENT_WIDTH).height(SizeToken.TAB_HEIGHT.value()).flexShrink(0f);
        tabs.setSizing(OreTabs.TabSizing.AUTO);
        tabs.setOnSelect(this::selectTab);
        root.addChild(tabs);

        this.contentHost = new OreLayoutGroup(context, LayoutStyle.Direction.COLUMN);
        this.contentHost.style().width(CONTENT_WIDTH).gap(0f).flexGrow(1.0f);
        this.settingsPage = this.buildSettingsPage(context);
        this.aboutPage = this.buildAboutPage(context);
        this.contentHost.addChild(this.settingsPage);
        root.addChild(this.contentHost);
        return root;
    }

    private OreWidget buildSettingsPage(ComponentContext context) {
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().direction(LayoutStyle.Direction.COLUMN)
                .width(CONTENT_WIDTH)
                .gap(Space.SM.value())
                .padding(new Insets(Space.XS.value(), Space.SM.value(),
                        Space.SM.value(), Space.SM.value()));
        this.buildContent(context, content);

        OreScrollPane scroll = new OreScrollPane(context, content, ScrollBarPolicy.AUTO);
        scroll.style().width(CONTENT_WIDTH).height(Float.NaN).flexGrow(1.0f);
        return scroll;
    }

    private OreWidget buildAboutPage(ComponentContext context) {
        int inner = CONTENT_WIDTH - Space.SM.value() * 2;
        OreSurface card = new OreSurface(context, SurfaceVariant.CARD);
        card.style().direction(LayoutStyle.Direction.COLUMN)
                .width(CONTENT_WIDTH)
                .flexGrow(1.0f)
                .justifyContent(LayoutStyle.Justify.CENTER)
                .gap(Space.SM.value())
                .padding(new Insets(Space.SM.value(), Space.SM.value(),
                        Space.SM.value(), Space.SM.value()));

        card.addChild(this.centered(context, "MCOO FLIGHT SIMULATOR", TypeRole.TITLE, inner));
        card.addChild(this.centered(context, "v" + modVersion(), TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "面向 Minecraft 26.2 / Fabric 的客户端飞行模拟整合模组。", TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "把 Airbus 高度呼号、FlightAssistant 飞行辅助与精简后的 Do a Barrel Roll 收进同一个 jar。",
                TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "简单 / 硬核两套设置面板，支持 HiOre 跨模组界面切换。", TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "本项目以 GPL-3.0-only（GNU GPL v3.0）许可发布，不提供任何担保。", TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "内嵌 FlightAssistant 为 LGPL-3.0-only，Do a Barrel Roll 为 GPL-3.0。", TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "源码与许可证全文：github.com/RSDPolarbear/Mcoo-Flight-Simulator", TypeRole.BODY, inner));
        card.addChild(this.centered(context,
                "感谢 FlightAssistant、Do a Barrel Roll 提供飞行辅助与滚转实现；"
                        + "感谢 HiOre 提供跨模组 GUI 框架与界面组件。", TypeRole.BODY, inner));
        card.addChild(this.centered(context, "感谢 Mcoo 社区的测试与反馈。", TypeRole.BODY, inner));
        card.addChild(this.centered(context, "作者：RSDPolarbear & McooServers", TypeRole.BODY, inner));
        card.addChild(this.centered(context, "Copyright © McooServers", TypeRole.BODY, inner));

        return card;
    }

    private OreLabel centered(ComponentContext context, String text, TypeRole role, int width) {
        OreLabel label = new OreLabel(context, new LiteralText(text), role,
                LabelOverflow.WRAP, width, 4, TextAlign.CENTER);
        label.style().width(width);
        return label;
    }

    private void selectTab(int index) {
        if (this.contentHost == null) {
            return;
        }
        OreWidget target = index == 1 ? this.aboutPage : this.settingsPage;
        if (target == null || this.contentHost.children().contains(target)) {
            return;
        }
        while (!this.contentHost.children().isEmpty()) {
            this.contentHost.removeChild(this.contentHost.children().get(0));
        }
        this.contentHost.addChild(target);
        this.contentHost.markDirty();
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer("elytra_flight_simulator")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private static void registerTabIcons() {
        if (!IconRegistry.isRegistered(TAB_ICON_SETTINGS)) {
            IconRegistry.register(TAB_ICON_SETTINGS, IconSpec.ofStrings(
                    "................",
                    ".....######.....",
                    "....########....",
                    "...##.####.##...",
                    "..###.####.###..",
                    "..############..",
                    ".###..####..###.",
                    ".###..####..###.",
                    ".###..####..###.",
                    "..############..",
                    "..###.####.###..",
                    "...##.####.##...",
                    "....########....",
                    ".....######.....",
                    "................",
                    "................"));
        }
        if (!IconRegistry.isRegistered(TAB_ICON_ABOUT)) {
            IconRegistry.register(TAB_ICON_ABOUT, IconSpec.ofStrings(
                    "................",
                    ".....######.....",
                    "...##......##...",
                    "..#....##....#..",
                    ".#.....##.....#.",
                    ".#............#.",
                    ".#.....##.....#.",
                    ".#.....##.....#.",
                    ".#.....##.....#.",
                    ".#.....##.....#.",
                    ".#............#.",
                    "..#..........#..",
                    "...##......##...",
                    ".....######.....",
                    "................",
                    "................"));
        }
    }

    private void buildContent(ComponentContext context, OreSurface content) {
        this.heading(context, content, "飞行辅助");
        OreSurface flight = this.groupCard(context);
        this.toggle(context, flight, "FA 总开关",
                FlightAssistantBridge.isReady() && FlightAssistantBridge.getGlobalBoolean("modEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("modEnabled", value));
        this.toggle(context, flight, "HUD",
                FlightAssistantBridge.isReady() && FlightAssistantBridge.getGlobalBoolean("hudEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("hudEnabled", value));
        this.toggle(context, flight, "安全功能",
                FlightAssistantBridge.isReady() && FlightAssistantBridge.getGlobalBoolean("safetyEnabled"),
                value -> FlightAssistantBridge.setGlobalBoolean("safetyEnabled", value));
        content.addChild(flight);
        this.sliderLine(context, content, "告警音量", 0.0, 1.0,
                FlightAssistantBridge.isReady() ? FlightAssistantBridge.getAlertVolume() : 1.0,
                value -> FlightAssistantBridge.setAlertVolume(value.floatValue()), true, 0);
        if (FlightAssistantBridge.isReady()) {
            OreButton fa = new OreButton(context, ButtonVariant.SECONDARY, ControlSize.LG,
                    new LiteralText("打开 FA 设置"), () -> {
                        Screen screen = FlightAssistantBridge.createConfigScreen(this);
                        if (screen != null && this.minecraft != null) {
                            this.minecraft.setScreenAndShow(screen);
                        }
                    });
            fa.style().width(CONTENT_WIDTH - Space.SM.value() * 2).flexGrow(0.0f);
            content.addChild(fa);
        }

        this.heading(context, content, "高度呼号");
        this.toggleWide(context, content, "高度呼号总开关", this.config.enabled, value -> {
            this.config.enabled = value;
            this.config.save();
        });
        this.sliderLine(context, content, "呼号音量", 0.0, 1.0, this.config.volume, value -> {
            this.config.volume = value;
            this.config.save();
        }, true, 0);

        OreSurface callout1 = this.groupCard(context);
        this.toggle(context, callout1, "100", this.config.isCalloutEnabled(100), value -> setCallout(100, value));
        this.toggle(context, callout1, "50", this.config.isCalloutEnabled(50), value -> setCallout(50, value));
        this.toggle(context, callout1, "40", this.config.isCalloutEnabled(40), value -> setCallout(40, value));
        this.toggle(context, callout1, "30", this.config.isCalloutEnabled(30), value -> setCallout(30, value));
        content.addChild(callout1);
        OreSurface callout2 = this.groupCard(context);
        this.toggle(context, callout2, "20", this.config.isCalloutEnabled(20), value -> setCallout(20, value));
        this.toggle(context, callout2, "10", this.config.isCalloutEnabled(10), value -> setCallout(10, value));
        this.toggle(context, callout2, "5", this.config.isCalloutEnabled(5), value -> setCallout(5, value));
        this.toggle(context, callout2, "Airbus", this.config.airbusAlertSounds
                && FlightAssistantBridge.isReady(), value -> {
            this.config.airbusAlertSounds = value;
            this.config.save();
            FlightAssistantBridge.setAirbusAlertSounds(value);
        });
        content.addChild(callout2);

        this.heading(context, content, "滚筒飞行");
        OreSurface roll = this.groupCard(context);
        this.toggle(context, roll, "启用滚筒", BarrelRollBridge.isReady()
                && BarrelRollBridge.getBoolean("getModEnabled"),
                value -> BarrelRollBridge.setBoolean("setModEnabled", value));
        this.toggle(context, roll, "倾斜转弯", this.config.bankingEnabled, value -> {
            this.config.bankingEnabled = value;
            this.config.save();
            BarrelRollBridge.setBoolean("setEnableBanking", value);
        });
        this.toggle(context, roll, "反转俯仰", BarrelRollBridge.isReady()
                && BarrelRollBridge.getBoolean("getInvertPitch"),
                value -> BarrelRollBridge.setBoolean("setInvertPitch", value));
        content.addChild(roll);

        OreSurface sensitivity = this.columnCard(context);
        this.dabrSlider(context, sensitivity, "俯仰灵敏度", 0.1, 3.0, "getDesktopPitch", "setDesktopPitch", 2);
        this.dabrSlider(context, sensitivity, "偏航灵敏度", 0.1, 3.0, "getDesktopYaw", "setDesktopYaw", 2);
        this.dabrSlider(context, sensitivity, "横滚灵敏度", 0.1, 3.0, "getDesktopRoll", "setDesktopRoll", 2);
        content.addChild(sensitivity);
        OreSurface smoothing = this.columnCard(context);
        this.dabrSlider(context, smoothing, "俯仰平滑", 0.0, 5.0, "getSmoothingPitch", "setSmoothingPitch", 1);
        this.dabrSlider(context, smoothing, "偏航平滑", 0.0, 5.0, "getSmoothingYaw", "setSmoothingYaw", 1);
        this.dabrSlider(context, smoothing, "横滚平滑", 0.0, 5.0, "getSmoothingRoll", "setSmoothingRoll", 1);
        content.addChild(smoothing);
        OreSurface controller = this.columnCard(context);
        this.dabrSlider(context, controller, "手柄俯仰", 0.1, 3.0, "getControllerPitch", "setControllerPitch", 2);
        this.dabrSlider(context, controller, "手柄偏航", 0.1, 3.0, "getControllerYaw", "setControllerYaw", 2);
        this.dabrSlider(context, controller, "手柄横滚", 0.1, 3.0, "getControllerRoll", "setControllerRoll", 2);
        content.addChild(controller);

        this.heading(context, content, "按键");
        OreSurface keybinds = this.columnCard(context);
        OreLayoutGroup keyColumns = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        keyColumns.gap(Space.SM).style().alignItems(LayoutStyle.Align.START);
        OreLayoutGroup left = new OreLayoutGroup(context, LayoutStyle.Direction.COLUMN);
        left.gap(Space.SM).style().flexGrow(1.0f);
        OreLayoutGroup right = new OreLayoutGroup(context, LayoutStyle.Direction.COLUMN);
        right.gap(Space.SM).style().flexGrow(1.0f);
        List<KeyMapping> mappings = this.visibleKeybinds();
        for (int i = 0; i < Math.min(4, mappings.size()); i++) {
            this.keybind(context, left, mappings.get(i));
        }
        for (int i = 4; i < mappings.size(); i++) {
            this.keybind(context, right, mappings.get(i));
        }
        keyColumns.addChild(left);
        keyColumns.addChild(right);
        keybinds.addChild(keyColumns);
        content.addChild(keybinds);

        OreButton done = new OreButton(context, ButtonVariant.PRIMARY, ControlSize.LG,
                new LiteralText("完成"), this::onClose);
        done.style().width(CONTENT_WIDTH - Space.SM.value() * 2).flexGrow(0.0f);
        content.addChild(done);
    }

    private void heading(ComponentContext context, OreSurface parent, String text) {
        OreLabel label = new OreLabel(context, new LiteralText(text), TypeRole.HEADING,
                LabelOverflow.ELLIPSIS, CONTENT_WIDTH - Space.MD.value() * 2);
        label.style().width(CONTENT_WIDTH - Space.MD.value() * 2);
        parent.addChild(label);
    }

    private OreSurface groupCard(ComponentContext context) {
        OreSurface card = new OreSurface(context, SurfaceVariant.CARD);
        card.style().direction(LayoutStyle.Direction.ROW)
                .gap(Space.XS.value())
                .padding(new Insets(Space.XXS.value(), Space.XS.value(),
                        Space.XXS.value(), Space.XS.value()));
        return card;
    }

    private OreSurface columnCard(ComponentContext context) {
        OreSurface card = new OreSurface(context, SurfaceVariant.CARD);
        card.style().direction(LayoutStyle.Direction.COLUMN)
                .gap(Space.XS.value())
                .padding(new Insets(Space.XXS.value(), Space.SM.value(),
                        Space.XXS.value(), Space.SM.value()));
        return card;
    }

    private void toggle(ComponentContext context, OreSurface row, String text,
                        boolean value, Consumer<Boolean> setter) {
        this.toggle(context, row, text, value, setter, SizeToken.MODAL_OK_W.value());
    }

    private void toggleWide(ComponentContext context, OreSurface row, String text,
                            boolean value, Consumer<Boolean> setter) {
        this.toggle(context, row, text, value, setter, SizeToken.MODAL_W_MD.value());
    }

    private void toggle(ComponentContext context, OreSurface row, String text,
                        boolean value, Consumer<Boolean> setter, int labelWidth) {
        OreLabel label = new OreLabel(context, new LiteralText(text), TypeRole.CAPTION,
                LabelOverflow.ELLIPSIS, labelWidth);
        label.style().width(labelWidth).flexGrow(1.0f);
        OreToggle toggle = new OreToggle(context);
        toggle.setOn(value);
        toggle.setOnChanged(setter);
        OreSurface optionSurface = new OreSurface(context, SurfaceVariant.CARD);
        optionSurface.style().direction(LayoutStyle.Direction.ROW)
                .alignItems(LayoutStyle.Align.CENTER)
                .justifyContent(LayoutStyle.Justify.SPACE_BETWEEN)
                .flexGrow(1.0f)
                .gap(Space.XS.value())
                .padding(new Insets(Space.XXS.value(), Space.XS.value(),
                        Space.XXS.value(), Space.XS.value()));
        optionSurface.addChild(label);
        optionSurface.addChild(toggle);
        row.addChild(optionSurface);
    }

    private void sliderLine(ComponentContext context, OreSurface parent, String labelText,
                            double min, double max, double value,
                            Consumer<Double> setter, boolean percent, int decimals) {
        OreLayoutGroup line = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        line.style().alignItems(LayoutStyle.Align.CENTER).gap(Space.XS.value());
        OreLabel nameLabel = new OreLabel(context, new LiteralText(labelText), TypeRole.BODY,
                LabelOverflow.ELLIPSIS, SizeToken.TAB_WIDTH_MD.value());
        nameLabel.style().width(SizeToken.TAB_WIDTH_MD.value());
        OreLabel valueLabel = new OreLabel(context, new LiteralText(""), TypeRole.BODY,
                LabelOverflow.CLIP, SizeToken.MODAL_OK_W.value(), 1, TextAlign.END);
        valueLabel.style().width(SizeToken.MODAL_OK_W.value());
        OreSlider slider = new OreSlider(context, SliderMode.CONTINUOUS);
        slider.style().width(SizeToken.SLIDER_WIDTH.value())
                .height(SizeToken.CONTROL_HEIGHT_SM.value());
        slider.setValue((float) Math.max(0.0, Math.min(1.0, (value - min) / (max - min))));
        SliderBinding binding = new SliderBinding(min, max, percent, decimals, setter);
        binding.widget = slider;
        binding.label = valueLabel;
        this.sliders.add(binding);
        slider.setOnChanged(actual -> {
            double actualValue = min + actual * (max - min);
            setter.accept(actualValue);
            binding.updateLabel(actual);
        });
        line.addChild(nameLabel);
        line.addChild(valueLabel);
        line.addChild(slider);
        parent.addChild(line);
        binding.updateLabel(slider.value());
    }

    private void dabrSlider(ComponentContext context, OreSurface parent, String label,
                            double min, double max, String getter, String setter, int decimals) {
        double value = BarrelRollBridge.isReady() ? BarrelRollBridge.getDouble(getter) : 1.0;
        this.sliderLine(context, parent, label, min, max, value,
                actual -> BarrelRollBridge.setDouble(setter, actual), false, decimals);
    }

    private void keybind(ComponentContext context, OreLayoutGroup column, KeyMapping mapping) {
        int code = KeyMappingHelper.getBoundKeyOf(mapping).getValue();
        OreLabel label = new OreLabel(context,
                new LiteralText(Component.translatable(mapping.getName()).getString()),
                TypeRole.CAPTION, LabelOverflow.ELLIPSIS, SizeToken.SLIDER_WIDTH.value());
        label.style().width(SizeToken.SLIDER_WIDTH.value());
        OreKeybind keybind = new OreKeybind(context, KeyConflictPolicy.WARN);
        keybind.style().width(SizeToken.SLIDER_WIDTH.value());
        keybind.setKeyCode(code);
        keybind.setOnChanged(newCode -> {
            mapping.setKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(newCode));
            KeyMapping.resetMapping();
            if (this.minecraft != null) {
                this.minecraft.options.save();
            }
        });
        column.addChild(label);
        column.addChild(keybind);
    }


    private void openModSwitcher() {
        if (this.host != null) {
            this.host.openModSwitcher(HiOreSupport.SCREEN_ID);
        }
    }

    private void openHardcore() {
        this.config.uiMode = "hardcore";
        this.config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(new HardcorePanelScreen(this));
        }
    }

    private void setCallout(int threshold, boolean value) {
        this.config.setCalloutEnabled(threshold, value);
        this.config.save();
    }

    private List<KeyMapping> visibleKeybinds() {
        List<KeyMapping> mappings = new ArrayList<>();
        if (BetterElytraFlightClient.openMenuKey() != null) {
            mappings.add(BetterElytraFlightClient.openMenuKey());
        }
        if (BetterElytraFlightClient.ilsToggleKey() != null) {
            mappings.add(BetterElytraFlightClient.ilsToggleKey());
        }
        if (this.minecraft != null) {
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                if (mapping.getName().startsWith("key.category.flightassistant.")
                        && !isHiddenKeybind(mapping.getName())) {
                    mappings.add(mapping);
                }
            }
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

    @Override
    public void onClose() {
        if (this.host != null) {
            this.host.unmount();
            this.host = null;
        }
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    private static final class SliderBinding {
        private final double min;
        private final double max;
        private final boolean percent;
        private final int decimals;
        private final Consumer<Double> setter;
        private OreSlider widget;
        private OreLabel label;
        private String lastText = "";

        private SliderBinding(double min, double max, boolean percent, int decimals,
                              Consumer<Double> setter) {
            this.min = min;
            this.max = max;
            this.percent = percent;
            this.decimals = decimals;
            this.setter = setter;
        }

        private void updateLabel(float normalized) {
            if (this.label == null) {
                return;
            }
            double actual = this.min + normalized * (this.max - this.min);
            String text = this.percent
                    ? Math.round(normalized * 100.0f) + "%"
                    : String.format(Locale.ROOT, "%." + this.decimals + "f", actual);
            if (!text.equals(this.lastText)) {
                this.label.setText(new LiteralText(text));
                this.label.markDirty();
                this.lastText = text;
            }
        }
    }
}
