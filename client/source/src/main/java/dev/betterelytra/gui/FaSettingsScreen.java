package dev.betterelytra.gui;

import dev.hiore.adapter262.HiOreHost;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.ControlSize;
import dev.hiore.components.IWidgetFactory;
import dev.hiore.components.LabelOverflow;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreButton;
import dev.hiore.components.OreLabel;
import dev.hiore.components.OreScrollPane;
import dev.hiore.components.OreSurface;
import dev.hiore.components.OreToggle;
import dev.hiore.components.OreWidget;
import dev.hiore.components.ScrollBarPolicy;
import dev.hiore.components.SurfaceVariant;
import dev.hiore.components.layout.OreLayoutGroup;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.core.geom.Insets;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ButtonVariant;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.octol1ttle.flightassistant.FAMcooConfigApi;
import ru.octol1ttle.flightassistant.config.options.GlobalOptions;
import ru.octol1ttle.flightassistant.config.options.SafetyOptions;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * FlightAssistant settings on the HiOre single-page layout. Replaces the YACL screen:
 * the per-flight-state display tabs are gone (the HUD uses a fixed basic profile), so
 * only global switches and the alert/protection options remain.
 */
public final class FaSettingsScreen extends Screen {
    private static final int CONTENT_WIDTH =
            SizeToken.SCENE_WIDE.value() - Space.XXS.value() * 2;
    private static final int CARD_INNER_WIDTH = CONTENT_WIDTH - Space.SM.value() * 4;
    private static final int CONTROL_WIDTH = SizeToken.TAB_WIDTH_LG.value();

    private static final String[] ALERT_MODE_LABELS = {"警告 + 注意", "警告", "注意", "关闭"};
    private static final String[] ALERT_METHOD_LABELS = {"屏幕 + 声音", "仅声音", "仅屏幕"};

    private final Screen parent;
    private HiOreHost host;
    private GlobalOptions global;
    private SafetyOptions safety;

    public FaSettingsScreen(Screen parent) {
        super(Component.literal("FlightAssistant 设置"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (this.host != null) {
            this.host.unmount();
            this.host = null;
        }
        this.clearWidgets();
        this.global = FAMcooConfigApi.global();
        this.safety = FAMcooConfigApi.safety();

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

        OreLabel title = new OreLabel(context, new LiteralText("FlightAssistant 设置"),
                TypeRole.HEADING, LabelOverflow.ELLIPSIS, SizeToken.MODAL_W_SM.value());
        title.style().width(SizeToken.MODAL_W_SM.value());
        OreLayoutGroup header = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        header.style()
                .height(SizeToken.CONTROL_HEIGHT_LG.value())
                .flexShrink(0f)
                .alignItems(LayoutStyle.Align.CENTER)
                .justifyContent(LayoutStyle.Justify.SPACE_BETWEEN)
                .padding(new Insets(0f, Space.SM.value(), 0f, Space.XS.value()));
        header.addChild(title);
        root.addChild(header);

        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().direction(LayoutStyle.Direction.COLUMN)
                .width(CONTENT_WIDTH)
                .gap(Space.SM.value())
                .padding(new Insets(Space.XS.value(), Space.SM.value(),
                        Space.SM.value(), Space.SM.value()));
        this.buildContent(context, content);

        OreScrollPane scroll = new OreScrollPane(context, content, ScrollBarPolicy.AUTO);
        scroll.style().width(CONTENT_WIDTH).height(0f).flexGrow(1.0f).flexShrink(1.0f);
        root.addChild(scroll);
        return root;
    }

    private void buildContent(ComponentContext context, OreSurface content) {
        this.heading(context, content, "通用");
        OreSurface general = this.columnCard(context);
        this.toggle(context, general, "允许自动化（自动驾驶和飞行保护）在 GUI 中运行",
                this.global.getAutomationsAllowedInOverlays(),
                value -> this.global.setAutomationsAllowedInOverlays(value));
        this.toggle(context, general, "考虑无敌状态", this.safety.getConsiderInvulnerability(),
                value -> this.safety.setConsiderInvulnerability(value));
        content.addChild(general);

        this.heading(context, content, "鞘翅");
        OreSurface elytra = this.columnCard(context);
        this.alertMode(context, elytra, "鞘翅耐久警报", this.safety.getElytraDurabilityAlertMode(),
                value -> this.safety.setElytraDurabilityAlertMode(value));
        this.toggle(context, elytra, "自动打开鞘翅", this.safety.getElytraAutoOpen(),
                value -> this.safety.setElytraAutoOpen(value));
        content.addChild(elytra);

        this.heading(context, content, "失速");
        OreSurface stall = this.columnCard(context);
        this.alertMode(context, stall, "失速警报", this.safety.getStallAlertMode(),
                value -> this.safety.setStallAlertMode(value));
        this.alertMethod(context, stall, "警报方式", this.safety.getStallAlertMethod(),
                value -> this.safety.setStallAlertMethod(value));
        this.toggle(context, stall, "限制俯仰", this.safety.getStallLimitPitch(),
                value -> this.safety.setStallLimitPitch(value));
        this.toggle(context, stall, "自动推力", this.safety.getStallAutoThrust(),
                value -> this.safety.setStallAutoThrust(value));
        content.addChild(stall);

        this.heading(context, content, "虚空");
        OreSurface voidCard = this.columnCard(context);
        this.alertMode(context, voidCard, "虚空警报", this.safety.getVoidAlertMode(),
                value -> this.safety.setVoidAlertMode(value));
        this.toggle(context, voidCard, "限制俯仰", this.safety.getVoidLimitPitch(),
                value -> this.safety.setVoidLimitPitch(value));
        this.toggle(context, voidCard, "自动推力", this.safety.getVoidAutoThrust(),
                value -> this.safety.setVoidAutoThrust(value));
        this.toggle(context, voidCard, "自动俯仰", this.safety.getVoidAutoPitch(),
                value -> this.safety.setVoidAutoPitch(value));
        content.addChild(voidCard);

        this.heading(context, content, "下沉率");
        OreSurface sinkRate = this.columnCard(context);
        this.alertMode(context, sinkRate, "下沉率警报", this.safety.getSinkRateAlertMode(),
                value -> this.safety.setSinkRateAlertMode(value));
        this.alertMethod(context, sinkRate, "警报方式", this.safety.getSinkRateAlertMethod(),
                value -> this.safety.setSinkRateAlertMethod(value));
        this.toggle(context, sinkRate, "限制俯仰", this.safety.getSinkRateLimitPitch(),
                value -> this.safety.setSinkRateLimitPitch(value));
        this.toggle(context, sinkRate, "自动推力", this.safety.getSinkRateAutoThrust(),
                value -> this.safety.setSinkRateAutoThrust(value));
        this.toggle(context, sinkRate, "自动俯仰", this.safety.getSinkRateAutoPitch(),
                value -> this.safety.setSinkRateAutoPitch(value));
        content.addChild(sinkRate);

        this.heading(context, content, "障碍物");
        OreSurface obstacle = this.columnCard(context);
        this.alertMode(context, obstacle, "障碍物警报", this.safety.getObstacleAlertMode(),
                value -> this.safety.setObstacleAlertMode(value));
        this.alertMethod(context, obstacle, "警报方式", this.safety.getObstacleAlertMethod(),
                value -> this.safety.setObstacleAlertMethod(value));
        this.toggle(context, obstacle, "限制俯仰", this.safety.getObstacleLimitPitch(),
                value -> this.safety.setObstacleLimitPitch(value));
        this.toggle(context, obstacle, "自动推力", this.safety.getObstacleAutoThrust(),
                value -> this.safety.setObstacleAutoThrust(value));
        this.toggle(context, obstacle, "自动俯仰", this.safety.getObstacleAutoPitch(),
                value -> this.safety.setObstacleAutoPitch(value));
        content.addChild(obstacle);

        this.heading(context, content, "高度损失与下滑道");
        OreSurface approach = this.columnCard(context);
        this.toggle(context, approach, "高度损失警报", this.safety.getAltitudeLossAlert(),
                value -> this.safety.setAltitudeLossAlert(value));
        this.alertMethod(context, approach, "高度损失警报方式", this.safety.getAltitudeLossAlertMethod(),
                value -> this.safety.setAltitudeLossAlertMethod(value));
        this.alertMode(context, approach, "下滑道警报", this.safety.getBelowGlideSlopeAlertMode(),
                value -> this.safety.setBelowGlideSlopeAlertMode(value));
        this.alertMethod(context, approach, "下滑道警报方式", this.safety.getBelowGlideSlopeAlertMethod(),
                value -> this.safety.setBelowGlideSlopeAlertMethod(value));
        content.addChild(approach);

        this.heading(context, content, "烟花");
        OreSurface fireworks = this.columnCard(context);
        this.toggle(context, fireworks, "爆炸警报", this.safety.getFireworkExplosiveAlert(),
                value -> this.safety.setFireworkExplosiveAlert(value));
        this.toggle(context, fireworks, "锁定爆炸", this.safety.getFireworkLockExplosive(),
                value -> this.safety.setFireworkLockExplosive(value));
        this.toggle(context, fireworks, "锁定障碍物", this.safety.getFireworkLockObstacles(),
                value -> this.safety.setFireworkLockObstacles(value));
        content.addChild(fireworks);

        OreButton back = new OreButton(context, ButtonVariant.PRIMARY, ControlSize.LG,
                new LiteralText("返回"), this::returnToParent);
        back.style().width(CONTENT_WIDTH - Space.SM.value() * 2).flexGrow(0.0f);
        content.addChild(back);
    }

    private void heading(ComponentContext context, OreSurface parent, String text) {
        int width = CONTENT_WIDTH - Space.MD.value() * 2;
        OreLabel label = new OreLabel(context, new LiteralText(text), TypeRole.HEADING,
                LabelOverflow.ELLIPSIS, width);
        label.style().width(width);
        parent.addChild(label);
    }

    private OreSurface columnCard(ComponentContext context) {
        OreSurface card = new OreSurface(context, SurfaceVariant.CARD);
        card.style().direction(LayoutStyle.Direction.COLUMN)
                .gap(Space.XS.value())
                .padding(new Insets(Space.SM.value(), Space.SM.value(),
                        Space.SM.value(), Space.SM.value()));
        return card;
    }

    private void toggle(ComponentContext context, OreSurface card, String text,
                        boolean value, Consumer<Boolean> setter) {
        OreLayoutGroup row = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        row.style().width(CARD_INNER_WIDTH)
                .alignItems(LayoutStyle.Align.CENTER)
                .justifyContent(LayoutStyle.Justify.SPACE_BETWEEN)
                .gap(Space.XS.value());
        int labelWidth = CARD_INNER_WIDTH - 36;
        OreLabel label = new OreLabel(context, new LiteralText(text), TypeRole.CAPTION,
                LabelOverflow.ELLIPSIS, labelWidth);
        label.style().width(labelWidth).flexGrow(1.0f);
        OreToggle toggle = new OreToggle(context);
        toggle.setOn(value);
        toggle.setOnChanged(changed -> {
            setter.accept(changed);
            FAMcooConfigApi.save();
        });
        row.addChild(label);
        row.addChild(toggle);
        card.addChild(row);
    }

    private void alertMode(ComponentContext context, OreSurface card, String text,
                           SafetyOptions.AlertMode current, Consumer<SafetyOptions.AlertMode> setter) {
        this.cycle(context, card, text, ALERT_MODE_LABELS, current.ordinal(),
                index -> setter.accept(SafetyOptions.AlertMode.values()[index]));
    }

    private void alertMethod(ComponentContext context, OreSurface card, String text,
                             SafetyOptions.AlertMethod current,
                             Consumer<SafetyOptions.AlertMethod> setter) {
        this.cycle(context, card, text, ALERT_METHOD_LABELS, current.ordinal(),
                index -> setter.accept(SafetyOptions.AlertMethod.values()[index]));
    }

    private void cycle(ComponentContext context, OreSurface card, String text,
                       String[] options, int initial, IntConsumer setter) {
        OreLayoutGroup row = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        row.style().width(CARD_INNER_WIDTH)
                .alignItems(LayoutStyle.Align.CENTER)
                .justifyContent(LayoutStyle.Justify.SPACE_BETWEEN)
                .gap(Space.XS.value())
                .padding(new Insets(0f, Space.SM.value(), 0f, 0f));
        int cycleLabelWidth = CARD_INNER_WIDTH - Space.SM.value() - CONTROL_WIDTH - Space.XS.value();
        OreLabel label = new OreLabel(context, new LiteralText(text), TypeRole.CAPTION,
                LabelOverflow.ELLIPSIS, cycleLabelWidth);
        label.style().width(cycleLabelWidth).flexGrow(1.0f);

        int start = Math.max(0, Math.min(options.length - 1, initial));
        int[] current = {start};
        OreButton[] holder = new OreButton[1];
        holder[0] = new OreButton(context, ButtonVariant.SECONDARY, ControlSize.SM,
                new LiteralText(options[start]), () -> {
                    current[0] = (current[0] + 1) % options.length;
                    setter.accept(current[0]);
                    FAMcooConfigApi.save();
                    holder[0].setText(new LiteralText(options[current[0]]));
                });
        holder[0].style().width(CONTROL_WIDTH);
        row.addChild(label);
        row.addChild(holder[0]);
        card.addChild(row);
    }

    private void returnToParent() {
        FAMcooConfigApi.save();
        if (this.host != null) {
            this.host.unmount();
            this.host = null;
        }
        if (this.minecraft != null && this.parent != null) {
            this.minecraft.setScreenAndShow(this.parent);
        } else {
            this.onClose();
        }
    }

    @Override
    public void onClose() {
        FAMcooConfigApi.save();
        if (this.host != null) {
            this.host.unmount();
            this.host = null;
        }
        super.onClose();
    }
}
