package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.flightplan.IlsController;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.flightplan.RunwaySelection;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.map.TerrainTileStore;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * A small in-game Electronic Flight Bag: plan, airport, checklists and status
 * in a tablet-styled read-only display. The chart and plan editors are still the
 * normal screens, opened from the EFB when needed.
 */
public final class EfbScreen extends Screen {
    private static final String[] TABS = {"总览", "计划", "机场", "检查单", "状态"};
    private static final String[] CHECK_TITLES = {"起飞前", "进近前", "落地后"};
    private static final String[][] CHECK_ITEMS = {
            {"鞘翅 + 烟花", "FA / HUD / 安全", "计算机无故障", "飞行指引 ON",
                    "自动油门 OFF", "自动驾驶 OFF", "盲降 OFF", "计划已载入"},
            {"落地机场正确", "跑道端正确", "距入口 150–600", "横向 ≤120",
                    "航向差 ≤40°", "下滑道窗口内", "捕获 chime", "DH 已确认"},
            {"脱离跑道", "盲降 / AP / AT OFF", "保存或清除计划", "记录跑道端"}
    };

    private final Screen parent;
    private final boolean[][] checked = new boolean[CHECK_TITLES.length][8];
    private int tab;
    private int checkCategory;
    /** Airport-page runway focus: paging only changes the display, never the plan. */
    private String runwayFocusKey;
    private int runwayFocusIndex;
    private int[] runwayPrevButton;
    private int[] runwayNextButton;

    public EfbScreen(Screen parent) {
        this(parent, 0);
    }

    public EfbScreen(Screen parent, int tab) {
        super(Component.literal("EFB 电子飞行包"));
        this.parent = parent;
        this.tab = Mth.clamp(tab, 0, TABS.length - 1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int panelWidth() {
        return Math.min(860, Math.max(220, this.width - 8));
    }

    private int panelHeight() {
        return Math.min(560, Math.max(170, this.height - 8));
    }

    private boolean compact() {
        return this.width < 640 || this.height < 380;
    }

    private int topBarHeight() {
        return this.compact() ? 28 : 32;
    }

    private int panelX() {
        return (this.width - this.panelWidth()) / 2;
    }

    private int panelY() {
        return (this.height - this.panelHeight()) / 2;
    }

    private int screenX() {
        return this.panelX() + 12;
    }

    private int screenY() {
        return this.panelY() + 12;
    }

    private int screenW() {
        return this.panelWidth() - 24;
    }

    private int screenH() {
        return this.panelHeight() - 24;
    }

    private int sidebarW() {
        return this.compact() ? 86 : 118;
    }

    private int contentX() {
        return this.screenX() + this.sidebarW() + (this.compact() ? 8 : 14);
    }

    private int contentY() {
        return this.screenY() + this.topBarHeight() + (this.compact() ? 8 : 18);
    }

    private int contentW() {
        return this.screenW() - this.sidebarW() - (this.compact() ? 12 : 24);
    }

    private int contentBottom() {
        return this.screenY() + this.screenH() - (this.compact() ? 28 : 42);
    }

    private int tabY(int index) {
        return this.screenY() + this.topBarHeight() + (this.compact() ? 8 : 20)
                + index * (this.compact() ? 24 : 34);
    }

    private int tabHeight() {
        return this.compact() ? 21 : 28;
    }

    private int closeX() {
        return this.screenX() + this.screenW() - 26;
    }

    private int closeY() {
        return this.screenY() + 8;
    }

    private int actionX() {
        return this.contentX();
    }

    private int actionY() {
        return this.contentBottom() - (this.compact() ? 18 : 22);
    }

    private int actionW() {
        return this.compact() ? 76 : 96;
    }

    private int actionH() {
        return this.compact() ? 17 : 20;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int px = this.panelX();
        int py = this.panelY();
        int pw = this.panelWidth();
        int ph = this.panelHeight();
        int sx = this.screenX();
        int sy = this.screenY();
        int sw = this.screenW();
        int sh = this.screenH();

        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        graphics.fill(px, py, px + pw, py + ph, 0xFF05090C);
        graphics.fill(px + 2, py + 2, px + pw - 2, py + ph - 2, 0xFF27323A);
        graphics.fill(px + 5, py + 5, px + pw - 5, py + ph - 5, 0xFF10171D);
        graphics.fill(sx, sy, sx + sw, sy + sh, 0xFF0A1218);

        // Top status bar.
        graphics.fill(sx, sy, sx + sw, sy + this.topBarHeight(), 0xFF10202A);
        graphics.fill(sx, sy + this.topBarHeight(), sx + sw, sy + this.topBarHeight() + 1, 0xFF2A3A45);
        String title = this.compact() ? "EFB · FLIGHT BAG" : "EFB  ·  ELECTRONIC FLIGHT BAG";
        graphics.text(this.font, title, sx + 12, sy + 8, 0xFFFFD27F, true);
        if (!this.compact()) {
            graphics.text(this.font, "Mcoo 飞行模拟", sx + 12, sy + 19, 0xFF8FA3B3, true);
        }
        graphics.text(this.font, "LIVE", sx + sw - 70, sy + 9, 0xFF6BE07A, true);
        graphics.text(this.font, "×", this.closeX(), this.closeY(), 0xFFB8C8D4, true);

        // Sidebar.
        int footerH = this.compact() ? 24 : 28;
        graphics.fill(sx, sy + this.topBarHeight(), sx + this.sidebarW(),
                sy + sh - footerH, 0xFF0D1820);
        graphics.fill(sx + this.sidebarW() - 1, sy + this.topBarHeight(),
                sx + this.sidebarW(), sy + sh - footerH, 0xFF24343F);
        for (int i = 0; i < TABS.length; i++) {
            int y = this.tabY(i);
            boolean active = i == this.tab;
            boolean hovered = mouseX >= sx + 7 && mouseX <= sx + this.sidebarW() - 7
                    && mouseY >= y && mouseY <= y + this.tabHeight();
            if (active || hovered) {
                graphics.fill(sx + 7, y, sx + this.sidebarW() - 7, y + this.tabHeight(),
                        active ? 0xFF213849 : 0xFF172830);
            }
            if (active) {
                graphics.fill(sx + 7, y, sx + 9, y + this.tabHeight(), 0xFFFFB74D);
            }
            graphics.text(this.font, TABS[i], sx + 18, y + (this.compact() ? 6 : 9),
                    active ? 0xFFFFD27F : hovered ? 0xFFE4EEF4 : 0xFF8FA3B3, true);
        }

        if (!this.compact()) {
            graphics.text(this.font, "PFD / ND", sx + 15, sy + sh - 45, 0xFF52697A, true);
            graphics.text(this.font, "v0.1", sx + 15, sy + sh - 33, 0xFF52697A, true);
        }
        graphics.fill(sx, sy + sh - footerH, sx + sw, sy + sh, 0xFF10202A);
        graphics.fill(sx, sy + sh - footerH, sx + sw, sy + sh - footerH + 1, 0xFF2A3A45);
        String footer = this.compact() ? "READ ONLY · 当前计划" : "READ ONLY  ·  数据来自当前计划与导航数据";
        graphics.text(this.font, footer, sx + 12, sy + sh - (this.compact() ? 17 : 20),
                0xFF6F8494, true);

        this.drawContent(graphics, mouseX, mouseY);
    }

    private void drawContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.contentX();
        int y = this.contentY();
        int w = this.contentW();
        int bottom = this.contentBottom();
        switch (this.tab) {
            case 0 -> this.drawOverview(graphics, x, y, w, bottom);
            case 1 -> this.drawPlan(graphics, x, y, w, bottom);
            case 2 -> this.drawAirport(graphics, x, y, w, bottom);
            case 3 -> this.drawChecklists(graphics, x, y, w, bottom);
            default -> this.drawStatus(graphics, x, y, w, bottom);
        }
    }

    private void drawOverview(GuiGraphicsExtractor graphics, int x, int y, int w, int bottom) {
        String planName = "未载入计划";
        String route = "在「计划」页打开航图创建";
        String total = "—";
        RoutePlan plan = PlanManager.current();
        if (plan != null && plan.isComplete()) {
            planName = plan.displayName();
            route = plan.departure + "  →  " + plan.arrival;
            List<RoutePoint> points = this.routePoints(plan);
            total = Math.round(this.totalDistance(points)) + " 格";
        }

        if (this.compact()) {
            this.card(graphics, x, y, w, 58, "FLIGHT");
            this.text(graphics, planName, x + 8, y + 20, 0xFFEAF2F8, w - 16);
            this.text(graphics, route + "  ·  " + total, x + 8, y + 36, 0xFF9FB4C2, w - 16);
            int qy = y + 66;
            this.text(graphics, "FA " + this.faLabel() + "   HUD " + this.hudLabel()
                    + "   ILS " + (IlsController.isEnabled() ? "ON" : "OFF"),
                    x, qy, 0xFFD8E4EC, w);
            this.text(graphics, "地形 " + (TerrainTileStore.hasTiles() ? "已加载" : "未加载")
                            + "   " + this.aircraftCompactLine(),
                    x, qy + 16, 0xFF9FB4C2, w);
            return;
        }

        this.card(graphics, x, y, w / 2 - 5, 92, "FLIGHT");
        this.text(graphics, planName, x + 10, y + 25, 0xFFEAF2F8, w / 2 - 25);
        this.text(graphics, route, x + 10, y + 43, 0xFF9FB4C2, w / 2 - 25);
        this.text(graphics, "总航程  " + total, x + 10, y + 63, 0xFFFFD27F, w / 2 - 25);

        int rx = x + w / 2 + 5;
        this.card(graphics, rx, y, w / 2 - 5, 92, "AIRCRAFT");
        var player = this.minecraft == null ? null : this.minecraft.player;
        if (player == null) {
            this.text(graphics, "未进入世界", rx + 10, y + 27, 0xFF8FA3B3, w / 2 - 25);
        } else {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            String elytra = chest.has(DataComponents.GLIDER)
                    ? "鞘翅 " + (chest.getMaxDamage() > 0
                    ? (chest.getMaxDamage() - chest.getDamageValue()) * 100 / chest.getMaxDamage() + "%"
                    : "已装备")
                    : "未装备鞘翅";
            this.text(graphics, elytra, rx + 10, y + 25, 0xFF9BE7A5, w / 2 - 25);
            this.text(graphics, "烟花  " + this.countFireworks(player) + "  ·  ALT " + player.getBlockY(),
                    rx + 10, y + 44, 0xFFEAF2F8, w / 2 - 25);
            double speed = Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z) * 20.0;
            this.text(graphics, "速度  " + Math.round(speed * 3.6) + " km/h", rx + 10, y + 63,
                    0xFF9FB4C2, w / 2 - 25);
        }

        int row = y + 108;
        this.card(graphics, x, row, w, bottom - row - 4, "QUICK STATUS");
        row += 24;
        this.statusLine(graphics, x + 10, row, "FA", this.faLabel());
        this.statusLine(graphics, x + 10, row + 20, "HUD", this.hudLabel());
        this.statusLine(graphics, x + w / 2, row, "盲降", IlsController.isEnabled() ? "已接通" : "未接通");
        this.statusLine(graphics, x + w / 2, row + 20, "地形", TerrainTileStore.hasTiles() ? "已加载" : "未加载");
        this.text(graphics, "提示：HUD 和 EFB 是两套界面；EFB 负责查、算、计划。",
                x + 10, bottom - 20, 0xFF6F8494, w - 20);
    }

    private String aircraftCompactLine() {
        var player = this.minecraft == null ? null : this.minecraft.player;
        if (player == null) {
            return "未进入世界";
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.has(DataComponents.GLIDER)) {
            return "未装备鞘翅";
        }
        int durability = chest.getMaxDamage() > 0
                ? (chest.getMaxDamage() - chest.getDamageValue()) * 100 / chest.getMaxDamage() : 100;
        return "鞘翅 " + durability + "%  烟花 " + this.countFireworks(player);
    }

    private void drawPlan(GuiGraphicsExtractor graphics, int x, int y, int w, int bottom) {
        RoutePlan plan = PlanManager.current();
        if (plan == null || !plan.isComplete()) {
            this.text(graphics, "当前没有完整计划。", x, y + 8, 0xFFFFD27F, w);
            this.text(graphics, "点击「打开航图」创建：起飞机场 → 导航点 → 落地机场。",
                    x, y + 28, 0xFF9FB4C2, w);
            this.action(graphics, "打开航图");
            return;
        }

        List<RoutePoint> points = this.routePoints(plan);
        this.text(graphics, plan.displayName() + "  ·  " + Math.round(this.totalDistance(points)) + " 格",
                x, y, 0xFFEAF2F8, w);
        int step = this.compact() ? 14 : 17;
        int rowY = y + (this.compact() ? 18 : 22);
        this.text(graphics, "航点", x, rowY, 0xFF6F8494, w);
        this.text(graphics, "高度", x + w - 148, rowY, 0xFF6F8494, w);
        this.text(graphics, "距离", x + w - 76, rowY, 0xFF6F8494, w);
        rowY += step;
        graphics.fill(x, rowY - 4, x + w, rowY - 3, 0xFF24343F);
        double cumulative = 0.0;
        for (int i = 0; i < points.size(); i++) {
            if (rowY + 12 > bottom - (this.compact() ? 20 : 28)) {
                this.text(graphics, "...", x + 4, rowY, 0xFF6F8494, w);
                break;
            }
            RoutePoint point = points.get(i);
            if (i > 0) {
                RoutePoint previous = points.get(i - 1);
                cumulative += Math.hypot(point.x - previous.x, point.z - previous.z);
            }
            int color = point.airport ? 0xFF9BE7A5 : 0xFFEAF2F8;
            this.text(graphics, (point.airport ? "◆ " : "• ") + point.name, x, rowY, color, w - 160);
            this.text(graphics, point.altitude + " Y", x + w - 148, rowY, 0xFF9FB4C2, 70);
            this.text(graphics, Math.round(cumulative) + " 格", x + w - 76, rowY, 0xFF9FB4C2, 70);
            rowY += step;
        }
        this.action(graphics, "打开航图");
    }

    private void drawAirport(GuiGraphicsExtractor graphics, int x, int y, int w, int bottom) {
        this.runwayPrevButton = null;
        this.runwayNextButton = null;
        RoutePlan plan = PlanManager.current();
        NavData.Airport airport = plan == null ? null : NavDataStore.data().airport(plan.arrival);
        if (airport == null) {
            this.text(graphics, "当前计划没有可用的落地机场。", x, y + 8, 0xFFFFD27F, w);
            this.text(graphics, "请先在航图中选择落地机场并载入计划。", x, y + 28, 0xFF9FB4C2, w);
            this.action(graphics, "打开航图");
            return;
        }
        List<NavData.Runway> runways = this.airportRunways(airport);
        if (runways.isEmpty()) {
            this.text(graphics, "没有跑道数据；盲降将使用最后航段航向。", x, y + 68, 0xFF9FB4C2, w);
            this.text(graphics, "决断高度默认 10 格；下滑道固定 3°。", x, y + 86, 0xFF9FB4C2, w);
            this.action(graphics, "打开航图");
            return;
        }

        RunwaySelection.Candidate planned = this.plannedLandingEnd(airport, plan);
        boolean explicit = RunwaySelection.explicit(
                airport, plan.arrivalRunwayId, plan.arrivalEndId) != null;
        String key = this.runwayFocusKey(airport, plan);
        if (!key.equals(this.runwayFocusKey)) {
            this.runwayFocusKey = key;
            this.runwayFocusIndex = planned == null
                    ? 0 : Math.max(0, RunwaySelection.runwayIndex(airport, planned.runway()));
        }
        if (this.runwayFocusIndex < 0 || this.runwayFocusIndex >= runways.size()) {
            this.runwayFocusIndex = 0;
        }
        NavData.Runway focused = runways.get(this.runwayFocusIndex);
        String mode = explicit ? "显式" : "自动";
        String plannedLabel = planned == null ? "未指定"
                : planned.end() != null ? planned.end().displayName() + "（" + mode + "）"
                : RunwaySelection.endLabel(airport, planned.runway(), null);

        if (this.compact()) {
            this.drawCompactAirport(graphics, x, y, w, airport, runways, focused, planned, plannedLabel);
            this.action(graphics, "打开航图");
            return;
        }

        this.text(graphics, "落地机场", x, y, 0xFFFFD27F, w);
        this.text(graphics, airport.displayName(), x, y + 20, 0xFFEAF2F8, w);
        this.text(graphics, "ID " + airport.id + "   X " + airport.x + "   Z " + airport.z
                        + "   Y " + airport.elevation,
                x, y + 39, 0xFF9FB4C2, w);

        int row = y + 64;
        int cardHeight = 136;
        this.card(graphics, x, row, w, cardHeight, "RUNWAY / ILS");
        this.drawRunwayPager(graphics, x, row + 8, w, runways.size(), this.runwayFocusIndex);
        int lineY = row + 27;
        this.text(graphics, "跑道 " + (this.runwayFocusIndex + 1) + "/" + runways.size() + "  "
                        + RunwaySelection.runwayLabel(airport, focused) + "  ·  计划落地端 " + plannedLabel,
                x + 10, lineY, 0xFFEAF2F8, w - 20);
        this.text(graphics, "全部跑道：" + this.runwaySummary(airport, runways),
                x + 10, lineY + 18, 0xFF9FB4C2, w - 20);
        int endY = lineY + 38;
        List<NavData.End> ends = this.runwayEnds(focused);
        if (ends.isEmpty()) {
            this.text(graphics, "旧单端数据：进近航向 " + Math.floorMod(focused.heading, 360) + "°",
                    x + 10, endY, 0xFFD8E4EC, w - 20);
            endY += 18;
        } else {
            for (int i = 0; i < ends.size() && i < 2; i++) {
                NavData.End end = ends.get(i);
                boolean selected = planned != null && planned.runway() == focused
                        && planned.end() == end;
                String heading = end.heading == null ? "自动" : end.heading + "°";
                String binding = end.approachNavaid == null || end.approachNavaid.isBlank()
                        ? "未绑定" : "→" + end.approachNavaid;
                String line = (selected ? "★ " : "  ") + end.displayName()
                        + "  X" + end.x + " Z" + end.z + " Y" + end.elevation
                        + "  进近 " + heading + "  " + binding;
                this.text(graphics, line, x + 10, endY + i * 18,
                        selected ? 0xFFFFD27F : 0xFFD8E4EC, w - 20);
            }
            endY += Math.min(2, ends.size()) * 18;
        }
        String glide = Math.abs(focused.glideslope - 3.0f) > 0.01f
                ? "下滑道 3°（固定；记录值 " + focused.glideslope + "° 不生效）"
                : "下滑道 3°（固定）";
        this.text(graphics, "DH " + focused.decisionHeight + " 格  ·  " + glide
                        + "  ·  外 400 / 内 100",
                x + 10, endY + 4, 0xFFFFD27F, w - 20);

        int footer = row + cardHeight + 8;
        this.drawAirportApproachCard(graphics, x, footer, w, bottom);
        this.action(graphics, "打开航图");
    }

    private void drawCompactAirport(GuiGraphicsExtractor graphics, int x, int y, int w,
                                    NavData.Airport airport, List<NavData.Runway> runways,
                                    NavData.Runway focused, RunwaySelection.Candidate planned,
                                    String plannedLabel) {
        this.text(graphics, "落地机场", x, y, 0xFFFFD27F, w);
        this.text(graphics, airport.displayName(), x, y + 15, 0xFFEAF2F8, w);
        this.text(graphics, "ID " + airport.id + "  X " + airport.x + "  Z " + airport.z
                + "  Y " + airport.elevation, x, y + 30, 0xFF9FB4C2, w);
        this.text(graphics, "跑道 " + (this.runwayFocusIndex + 1) + "/" + runways.size() + "  "
                        + RunwaySelection.runwayLabel(airport, focused) + " · 端 " + plannedLabel,
                x, y + 44, 0xFFEAF2F8, w - 84);
        this.drawRunwayPager(graphics, x, y + 44, w, runways.size(), this.runwayFocusIndex);
        int endY = y + 58;
        List<NavData.End> ends = this.runwayEnds(focused);
        if (ends.isEmpty()) {
            this.text(graphics, "旧单端：" + Math.floorMod(focused.heading, 360) + "°",
                    x, endY, 0xFFD8E4EC, w);
            endY += 14;
        } else {
            for (int i = 0; i < ends.size() && i < 2; i++) {
                NavData.End end = ends.get(i);
                boolean selected = planned != null && planned.runway() == focused
                        && planned.end() == end;
                String heading = end.heading == null ? "自动" : end.heading + "°";
                String line = (selected ? "★ " : "  ") + end.displayName()
                        + "  X" + end.x + " Z" + end.z + " 进近 " + heading;
                this.text(graphics, line, x, endY + i * 14,
                        selected ? 0xFFFFD27F : 0xFFD8E4EC, w);
            }
            endY += Math.min(2, ends.size()) * 14;
        }
        this.text(graphics, "全部跑道：" + this.runwaySummary(airport, runways),
                x, endY + 2, 0xFF9FB4C2, w);
        endY += 16;
        String glide = Math.abs(focused.glideslope - 3.0f) > 0.01f
                ? "下滑道 3°（固定；记录 " + focused.glideslope + "° 不生效）"
                : "下滑道 3°（固定）";
        this.text(graphics, "DH " + focused.decisionHeight + " · " + glide + " · 外400/内100",
                x, endY, 0xFFFFD27F, w);
        this.text(graphics, "捕获 150–600 · 横向 ≤120 · 航向差 ≤40°",
                x, endY + 15, 0xFF9FB4C2, w);
    }

    private void drawAirportApproachCard(GuiGraphicsExtractor graphics, int x, int footer, int w,
                                         int bottom) {
        this.card(graphics, x, footer, w, Math.min(94, bottom - footer - 26), "APPROACH");
        int fy = footer + 26;
        this.text(graphics, "捕获范围 150–600 格  ·  横向 ≤120  ·  航向差 ≤40°",
                x + 10, fy, 0xFF9FB4C2, w - 20);
        this.text(graphics, "下滑道 3°（固定）  ·  外指点 400  ·  内指点 100  ·  到 DH 人工拉平",
                x + 10, fy + 20, 0xFF9FB4C2, w - 20);
    }

    private void drawRunwayPager(GuiGraphicsExtractor graphics, int x, int y, int width,
                                 int count, int focus) {
        if (count <= 1) {
            return;
        }
        int prevX = x + width - 76;
        int nextX = x + width - 16;
        graphics.text(this.font, "<", prevX, y, 0xFFFFD27F, true);
        graphics.text(this.font, (focus + 1) + "/" + count, prevX + 14, y, 0xFF9FB4C2, true);
        graphics.text(this.font, ">", nextX, y, 0xFFFFD27F, true);
        this.runwayPrevButton = new int[]{prevX - 4, y - 3, prevX + 12, y + 15};
        this.runwayNextButton = new int[]{nextX - 4, y - 3, nextX + 14, y + 15};
    }

    private boolean handleRunwayPagerClick(int mouseX, int mouseY) {
        if (this.runwayPrevButton == null && this.runwayNextButton == null) {
            return false;
        }
        RoutePlan plan = PlanManager.current();
        NavData.Airport airport = plan == null ? null : NavDataStore.data().airport(plan.arrival);
        List<NavData.Runway> runways = this.airportRunways(airport);
        if (runways.size() <= 1) {
            return false;
        }
        if (this.inside(this.runwayPrevButton, mouseX, mouseY)) {
            this.runwayFocusIndex = Math.floorMod(this.runwayFocusIndex - 1, runways.size());
            return true;
        }
        if (this.inside(this.runwayNextButton, mouseX, mouseY)) {
            this.runwayFocusIndex = Math.floorMod(this.runwayFocusIndex + 1, runways.size());
            return true;
        }
        return false;
    }

    private boolean inside(int[] rect, int mouseX, int mouseY) {
        return rect != null && mouseX >= rect[0] && mouseX <= rect[2]
                && mouseY >= rect[1] && mouseY <= rect[3];
    }

    private RunwaySelection.Candidate plannedLandingEnd(NavData.Airport airport, RoutePlan plan) {
        if (airport == null || plan == null) {
            return null;
        }
        RunwaySelection.Candidate explicit = RunwaySelection.explicit(
                airport, plan.arrivalRunwayId, plan.arrivalEndId);
        if (explicit != null) {
            return explicit;
        }
        NavData.Navaid lastWaypoint = null;
        if (plan.navaids != null && !plan.navaids.isEmpty()) {
            lastWaypoint = NavDataStore.data().navaid(plan.navaids.get(plan.navaids.size() - 1));
        }
        NavData.Airport departure = plan.departure == null
                ? null : NavDataStore.data().airport(plan.departure);
        return RunwaySelection.fromRoute(airport, lastWaypoint, departure);
    }

    private String runwayFocusKey(NavData.Airport airport, RoutePlan plan) {
        String navaids = plan == null || plan.navaids == null ? "" : String.join(",", plan.navaids);
        return airport.id + "|" + (plan == null ? "" : plan.createdAt) + "|"
                + (plan == null ? "" : plan.departure) + "|"
                + (plan == null ? "" : plan.arrival) + "|"
                + (plan == null || plan.arrivalRunwayId == null ? "" : plan.arrivalRunwayId) + "|"
                + (plan == null || plan.arrivalEndId == null ? "" : plan.arrivalEndId) + "|" + navaids;
    }

    private List<NavData.Runway> airportRunways(NavData.Airport airport) {
        List<NavData.Runway> result = new ArrayList<>();
        if (airport != null && airport.runways != null) {
            for (NavData.Runway runway : airport.runways) {
                if (runway != null) {
                    result.add(runway);
                }
            }
        }
        return result;
    }

    private List<NavData.End> runwayEnds(NavData.Runway runway) {
        List<NavData.End> result = new ArrayList<>();
        if (runway != null && runway.ends != null) {
            for (NavData.End end : runway.ends) {
                if (end != null) {
                    result.add(end);
                }
            }
        }
        return result;
    }

    private String runwaySummary(NavData.Airport airport, List<NavData.Runway> runways) {
        StringBuilder builder = new StringBuilder();
        for (NavData.Runway runway : runways) {
            if (builder.length() > 0) {
                builder.append(" / ");
            }
            builder.append(RunwaySelection.runwayLabel(airport, runway));
        }
        return builder.toString();
    }

    private void drawChecklists(GuiGraphicsExtractor graphics, int x, int y, int w, int bottom) {
        if (this.compact()) {
            int buttonW = (w - 8) / 3;
            for (int i = 0; i < CHECK_TITLES.length; i++) {
                int bx = x + i * (buttonW + 4);
                boolean active = i == this.checkCategory;
                graphics.fill(bx, y, bx + buttonW, y + 18,
                        active ? 0xFF213849 : 0xFF101B23);
                if (active) {
                    graphics.fill(bx, y, bx + buttonW, y + 1, 0xFFFFB74D);
                }
                this.text(graphics, CHECK_TITLES[i], bx + 7, y + 5,
                        active ? 0xFFFFD27F : 0xFF8FA3B3, buttonW - 12);
            }
            int cardY = y + 24;
            this.card(graphics, x, cardY, w, bottom - cardY - 4, CHECK_TITLES[this.checkCategory]);
            int row = cardY + 20;
            int step = this.compactCheckStep();
            for (int i = 0; i < CHECK_ITEMS[this.checkCategory].length; i++) {
                this.checkRow(graphics, x, row, w, this.checkCategory, i);
                row += step;
            }
            return;
        }

        int columnW = (w - 16) / 3;
        int step = 22;
        int top = 26;
        for (int column = 0; column < CHECK_TITLES.length; column++) {
            int cx = x + column * (columnW + 8);
            this.card(graphics, cx, y, columnW, bottom - y - 4, CHECK_TITLES[column]);
            int row = y + top;
            for (int i = 0; i < CHECK_ITEMS[column].length; i++) {
                int boxX = cx + 10;
                int boxY = row + 2;
                boolean on = this.checked[column][i];
                graphics.fill(boxX, boxY, boxX + 8, boxY + 8, on ? 0xFF6BE07A : 0xFF3A4A55);
                graphics.fill(boxX + 1, boxY + 1, boxX + 8, boxY + 8, 0xFF0A1218);
                if (on) {
                    graphics.fill(boxX + 2, boxY + 4, boxX + 5, boxY + 6, 0xFF6BE07A);
                    graphics.fill(boxX + 4, boxY + 2, boxX + 7, boxY + 5, 0xFF6BE07A);
                }
                this.text(graphics, CHECK_ITEMS[column][i], cx + 23, row, 0xFFD8E4EC, columnW - 30);
                row += step;
                if (row > bottom - 24) {
                    break;
                }
            }
        }
    }

    private int compactCheckStep() {
        int cardY = this.contentY() + 24;
        int available = this.contentBottom() - cardY - 4 - 20;
        return Math.max(10, Math.min(13, available / 8));
    }

    private void checkRow(GuiGraphicsExtractor graphics, int x, int row, int width, int category, int index) {        int boxX = x + 10;
        int boxY = row + 2;
        boolean on = this.checked[category][index];
        graphics.fill(boxX, boxY, boxX + 8, boxY + 8, on ? 0xFF6BE07A : 0xFF3A4A55);
        graphics.fill(boxX + 1, boxY + 1, boxX + 8, boxY + 8, 0xFF0A1218);
        if (on) {
            graphics.fill(boxX + 2, boxY + 4, boxX + 5, boxY + 6, 0xFF6BE07A);
            graphics.fill(boxX + 4, boxY + 2, boxX + 7, boxY + 5, 0xFF6BE07A);
        }
        this.text(graphics, CHECK_ITEMS[category][index], x + 24, row, 0xFFD8E4EC, width - 34);
    }

    private void drawStatus(GuiGraphicsExtractor graphics, int x, int y, int w, int bottom) {
        this.text(graphics, "系统状态", x, y, 0xFFFFD27F, w);
        int step = this.compact() ? 16 : 22;
        int row = y + (this.compact() ? 18 : 26);
        this.statusLine(graphics, x, row, "FlightAssistant", this.faLabel());
        this.statusLine(graphics, x, row + step, "HUD", this.hudLabel());
        this.statusLine(graphics, x, row + step * 2, "盲降 ILS", IlsController.isEnabled() ? "已接通" : "未接通");
        this.statusLine(graphics, x, row + step * 3, "导航数据", switch (NavDataStore.source()) {
            case SERVER -> "服务端";
            case LOCAL -> "本地配置";
            default -> "无数据";
        });
        this.statusLine(graphics, x, row + step * 4, "地形瓦片", TerrainTileStore.hasTiles()
                ? TerrainTileStore.tiles().size() + " 张" : "未加载");
        this.statusLine(graphics, x, row + step * 5, "EFB 快捷键", this.efbKeyLabel());
        if (this.minecraft != null && this.minecraft.player != null) {
            var player = this.minecraft.player;
            this.statusLine(graphics, x, row + step * 6, "位置",
                    "X " + player.getBlockX() + "  Y " + player.getBlockY() + "  Z " + player.getBlockZ());
        }
        this.text(graphics, "EFB 不会控制飞机；它只显示计划和状态。",
                x, bottom - 20, 0xFF6F8494, w);
    }

    private void statusLine(GuiGraphicsExtractor graphics, int x, int y, String key, String value) {
        int keyWidth = this.compact() ? 108 : 180;
        int valueX = this.compact() ? 116 : 188;
        this.text(graphics, key, x, y, 0xFF8FA3B3, keyWidth);
        this.text(graphics, value, x + valueX, y, 0xFFEAF2F8,
                Math.max(40, this.contentW() - valueX));
    }

    private void action(GuiGraphicsExtractor graphics, String label) {
        int x = this.actionX();
        int y = this.actionY();
        int w = this.actionW();
        int h = this.actionH();
        graphics.fill(x, y, x + w, y + h, 0xFF213849);
        graphics.fill(x, y, x + w, y + 1, 0xFFFFB74D);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF0A1218);
        this.text(graphics, label, x + 12, y + 6, 0xFFFFD27F, w - 20);
    }

    private void card(GuiGraphicsExtractor graphics, int x, int y, int w, int h, String title) {
        graphics.fill(x, y, x + w, y + h, 0xFF101B23);
        graphics.fill(x, y, x + w, y + 1, 0xFF2A3A45);
        graphics.fill(x, y, x + 1, y + h, 0xFF22323C);
        this.text(graphics, title, x + 10, y + 8, 0xFFFFD27F, w - 20);
    }

    private void text(GuiGraphicsExtractor graphics, String text, int x, int y, int color, int maxWidth) {
        String fitted = this.font.plainSubstrByWidth(text, Math.max(12, maxWidth));
        graphics.text(this.font, fitted, x, y, color, true);
    }

    private String faLabel() {
        return FlightAssistantBridge.isReady() ? "已就绪" : "未安装";
    }

    private String hudLabel() {
        if (!FlightAssistantBridge.isReady()) {
            return "不可用";
        }
        return FlightAssistantBridge.getGlobalBoolean("hudEnabled") ? "ON" : "OFF";
    }

    private String efbKeyLabel() {
        return BetterElytraFlightClient.efbKey() == null
                ? "未绑定"
                : BetterElytraFlightClient.efbKey().getTranslatedKeyMessage().getString();
    }

    private int countFireworks(net.minecraft.world.entity.player.Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(Items.FIREWORK_ROCKET)) {
                count += stack.getCount();
            }
        }
        if (player.getOffhandItem().is(Items.FIREWORK_ROCKET)) {
            count += player.getOffhandItem().getCount();
        }
        return count;
    }

    private List<RoutePoint> routePoints(RoutePlan plan) {
        NavData data = NavDataStore.data();
        List<RoutePoint> result = new ArrayList<>();
        NavData.Airport departure = data.airport(plan.departure);
        if (departure != null) {
            result.add(new RoutePoint(departure.displayName(), departure.x, departure.z, departure.elevation, true));
        }
        if (plan.navaids != null) {
            for (String id : plan.navaids) {
                NavData.Navaid navaid = data.navaid(id);
                if (navaid != null) {
                    result.add(new RoutePoint(navaid.displayName(), navaid.x, navaid.z, navaid.altitude, false));
                }
            }
        }
        NavData.Airport arrival = data.airport(plan.arrival);
        if (arrival != null) {
            result.add(new RoutePoint(arrival.displayName(), arrival.x, arrival.z, arrival.elevation, true));
        }
        return result;
    }

    private double totalDistance(List<RoutePoint> points) {
        double total = 0.0;
        for (int i = 1; i < points.size(); i++) {
            RoutePoint a = points.get(i - 1);
            RoutePoint b = points.get(i);
            total += Math.hypot(b.x - a.x, b.z - a.z);
        }
        return total;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int mx = (int) event.x();
        int my = (int) event.y();
        if (event.button() == 0) {
            if (mx >= this.closeX() - 3 && mx <= this.closeX() + 10
                    && my >= this.closeY() - 3 && my <= this.closeY() + 12) {
                this.onClose();
                return true;
            }
            int sx = this.screenX();
            for (int i = 0; i < TABS.length; i++) {
                int ty = this.tabY(i);
                if (mx >= sx + 7 && mx <= sx + this.sidebarW() - 7 && my >= ty && my <= ty + 28) {
                    this.tab = i;
                    return true;
                }
            }
            if (this.tab == 2 && this.handleRunwayPagerClick(mx, my)) {
                return true;
            }
            if ((this.tab == 1 || this.tab == 2)
                    && mx >= this.actionX() && mx <= this.actionX() + this.actionW()
                    && my >= this.actionY() && my <= this.actionY() + this.actionH()) {
                if (this.minecraft != null) {
                    ScreenSwitch.show(this.minecraft, new FlightPlanMapScreen(this));
                }
                return true;
            }
            if (this.tab == 3) {
                if (this.compact()) {
                    int buttonW = (this.contentW() - 8) / 3;
                    if (my >= this.contentY() && my <= this.contentY() + 18) {
                        for (int i = 0; i < CHECK_TITLES.length; i++) {
                            int bx = this.contentX() + i * (buttonW + 4);
                            if (mx >= bx && mx <= bx + buttonW) {
                                this.checkCategory = i;
                                return true;
                            }
                        }
                    }
                    int row = this.contentY() + 24 + 20;
                    int step = this.compactCheckStep();
                    for (int i = 0; i < CHECK_ITEMS[this.checkCategory].length; i++) {
                        if (mx >= this.contentX() + 8 && mx <= this.contentX() + 24
                                && my >= row && my <= row + 12) {
                            this.checked[this.checkCategory][i] = !this.checked[this.checkCategory][i];
                            return true;
                        }
                        row += step;
                    }
                } else {
                    int columnW = (this.contentW() - 16) / 3;
                    for (int column = 0; column < CHECK_TITLES.length; column++) {
                        int cx = this.contentX() + column * (columnW + 8);
                        int row = this.contentY() + 26;
                        for (int i = 0; i < CHECK_ITEMS[column].length; i++) {
                            if (mx >= cx + 8 && mx <= cx + 24 && my >= row && my <= row + 12) {
                                this.checked[column][i] = !this.checked[column][i];
                                return true;
                            }
                            row += 22;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (BetterElytraFlightClient.isEfbKey(event.key())) {
            BetterElytraFlightClient.suppressEfbOpen();
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenSwitch.show(this.minecraft, this.parent);
        }
    }

    private record RoutePoint(String name, int x, int z, int altitude, boolean airport) {
    }
}
