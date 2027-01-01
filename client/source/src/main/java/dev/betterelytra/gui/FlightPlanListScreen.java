package dev.betterelytra.gui;

import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.flightplan.RoutePlan;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class FlightPlanListScreen extends Screen {
    private final Screen parent;
    private List<RoutePlan> plans;
    private RoutePlan selected;
    private RoutePlan pendingDelete;

    public FlightPlanListScreen(Screen parent) {
        super(Component.literal("载入飞行计划"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.plans = PlanManager.savedPlans();
        if (this.selected != null && this.plans.stream().noneMatch(plan -> plan.displayName().equals(this.selected.displayName()))) {
            this.selected = null;
            this.pendingDelete = null;
        }
        if (this.selected == null && !this.plans.isEmpty()) {
            this.selected = this.plans.getFirst();
        }

        int center = this.width / 2;
        int y = 48;
        for (RoutePlan plan : this.plans) {
            if (y + 20 > this.height - 64) {
                break;
            }
            String label = (this.selected != null && this.selected.displayName().equals(plan.displayName()) ? "▶ " : "")
                    + plan.displayName() + "  " + plan.departure + " → "
                    + (plan.navaids == null ? 0 : plan.navaids.size()) + " → " + plan.arrival;
            this.addRenderableWidget(Button.builder(Component.literal(label), button -> {
                this.selected = plan;
                this.pendingDelete = null;
                this.rebuildWidgets();
            }).bounds(center - 170, y, 340, 20).build());
            y += 24;
        }

        if (!this.plans.isEmpty()) {
            y += 8;
        }

        int buttonY = this.height - 30;
        Button load = Button.builder(Component.literal("载入选中"), button -> {
            if (this.selected != null && PlanManager.loadNamed(this.selected.displayName()) && this.minecraft != null) {
                ScreenSwitch.show(this.minecraft, this.parent);
            }
        }).bounds(center - 160, buttonY, 100, 20).build();
        load.active = this.selected != null;
        this.addRenderableWidget(load);

        boolean confirming = this.pendingDelete != null && this.selected != null
                && this.pendingDelete.displayName().equals(this.selected.displayName());
        Button delete = Button.builder(Component.literal(confirming ? "确认删除" : "删除选中"), button -> {
            if (this.selected == null) {
                return;
            }
            if (this.pendingDelete != null && this.pendingDelete.displayName().equals(this.selected.displayName())) {
                PlanManager.deleteNamed(this.selected.displayName());
                this.selected = null;
                this.pendingDelete = null;
                this.plans = PlanManager.savedPlans();
                this.rebuildWidgets();
            } else {
                this.pendingDelete = this.selected;
                this.rebuildWidgets();
            }
        }).bounds(center - 50, buttonY, 100, 20).build();
        delete.active = this.selected != null;
        this.addRenderableWidget(delete);

        this.addRenderableWidget(Button.builder(Component.literal("返回"), button -> this.onClose())
                .bounds(center + 60, buttonY, 100, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xCC000000);
        graphics.centeredText(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
        if (this.plans.isEmpty()) {
            graphics.centeredText(this.font, Component.literal("还没有保存过飞行计划"),
                    this.width / 2, 64, 0xFF9AA8B4);
        }
        if (this.pendingDelete != null && this.selected != null
                && this.pendingDelete.displayName().equals(this.selected.displayName())) {
            graphics.centeredText(this.font, Component.literal("再次点击「确认删除」删除选中航线"),
                    this.width / 2, this.height - 48, 0xFFFF7070);
        } else if (this.selected != null) {
            graphics.centeredText(this.font, Component.literal("已选择：" + this.selected.displayName()),
                    this.width / 2, this.height - 48, 0xFF9AA8B4);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenSwitch.show(this.minecraft, this.parent);
        }
    }
}
