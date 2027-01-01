package dev.betterelytra.gui;

import dev.betterelytra.flightplan.ApproachNavaids;
import dev.betterelytra.flightplan.FlightPlanAdapter;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.flightplan.RunwaySelection;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import dev.betterelytra.flightplan.IlsProfile;
import dev.betterelytra.map.TerrainTileStore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Schematic (grid) flight-plan map. Deliberately does not depend on Xaero or
 * chunk rendering: airports and navaids are chart points, valid at any distance.
 */
public final class FlightPlanMapScreen extends Screen {
    private static final int TOP = 28;
    private static final int BOTTOM = 104;
    private static final int HIT_RADIUS = 12;

    private final Screen parent;
    private NavData data;
    private RoutePlan draft;
    private EditBox nameField;

    private double centerX;
    private double centerZ;
    private double scale = 0.2;
    private boolean dragging;
    private boolean dragged;
    private int dragStartX;
    private int dragStartY;
    private double dragCenterX;
    private double dragCenterZ;
    private String status = "";
    /** Last waypoint appended automatically for the arrival's near runway end, if any. */
    private String autoApproachNavaid;

    public FlightPlanMapScreen(Screen parent) {
        super(Component.literal("创建飞行计划"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.data = NavDataStore.data();
        TerrainTileStore.reload();
        RoutePlan current = PlanManager.current();
        this.draft = current == null ? RoutePlan.empty() : current.copy();
        this.fitToData();

        int center = this.width / 2;
        this.nameField = new EditBox(this.font, center - 110, this.height - 96, 220, 16, Component.empty());
        this.nameField.setMaxLength(48);
        this.nameField.setBordered(false);
        this.nameField.setTextColor(0xFFE8EEF3);
        this.nameField.setHint(Component.literal("计划名，例如 虹桥-浦东"));
        this.nameField.setValue(this.draft.name == null ? "" : this.draft.name);
        this.addRenderableWidget(this.nameField);

        this.addRenderableWidget(Button.builder(Component.literal("选择落地端"), button -> this.cycleLandingEnd())
                .bounds(center + 130, this.height - 96, 96, 20).build());

        int y = this.height - 32;
        this.addRenderableWidget(Button.builder(Component.literal("撤销"), button -> this.undo())
                .bounds(center - 190, y, 64, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("清空"), button -> this.clearSelection())
                .bounds(center - 122, y, 64, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("创建计划"), button -> this.confirm())
                .bounds(center - 54, y, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("高度剖面"), button -> {
            if (this.minecraft != null) {
                ScreenSwitch.show(this.minecraft, new FlightPlanProfileScreen(this, this.draft));
            }
        }).bounds(center + 46, y, 76, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("取消"), button -> this.onClose())
                .bounds(center + 128, y, 64, 20).build());
    }

    private void fitToData() {
        List<int[]> points = new ArrayList<>();
        for (NavData.Airport airport : this.data.airports) {
            points.add(new int[]{airport.x, airport.z});
            for (RunwaySelection.Candidate candidate : RunwaySelection.candidates(airport)) {
                int thresholdX = candidate.thresholdX(airport);
                int thresholdZ = candidate.thresholdZ(airport);
                points.add(new int[]{thresholdX, thresholdZ});
                points.add(IlsProfile.outerPoint(thresholdX, thresholdZ, candidate.heading()));
            }
        }
        for (NavData.Navaid navaid : this.data.navaids) {
            points.add(new int[]{navaid.x, navaid.z});
        }
        if (points.isEmpty()) {
            this.centerX = 0;
            this.centerZ = 0;
            this.scale = 0.2;
            return;
        }
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int[] point : points) {
            minX = Math.min(minX, point[0]);
            maxX = Math.max(maxX, point[0]);
            minZ = Math.min(minZ, point[1]);
            maxZ = Math.max(maxZ, point[1]);
        }
        double rangeX = Math.max(512, maxX - minX);
        double rangeZ = Math.max(512, maxZ - minZ);
        this.centerX = (minX + maxX) / 2.0;
        this.centerZ = (minZ + maxZ) / 2.0;
        double usableHeight = Math.max(64, (this.height - BOTTOM - TOP) - 24);
        this.scale = Mth.clamp(Math.min((this.width - 80) / rangeX, usableHeight / rangeZ), 0.02, 2.0);
    }

    private double mapCenterY() {
        return (TOP + this.height - BOTTOM) / 2.0;
    }

    private double screenX(double worldX) {
        return this.width / 2.0 + (worldX - this.centerX) * this.scale;
    }

    private double screenY(double worldZ) {
        return this.mapCenterY() + (worldZ - this.centerZ) * this.scale;
    }

    private double worldX(double screenX) {
        return this.centerX + (screenX - this.width / 2.0) / this.scale;
    }

    private double worldZ(double screenY) {
        return this.centerZ + (screenY - this.mapCenterY()) / this.scale;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF0B0F14);
        graphics.fill(0, 0, this.width, TOP, 0xFF11161C);
        graphics.text(this.font, "创建飞行计划", 10, 8, 0xFFF0F4F8, true);
        String dataText = "数据：" + switch (NavDataStore.source()) {
            case SERVER -> "服务端";
            case LOCAL -> "本地配置";
            default -> "无数据";
        } + (TerrainTileStore.hasTiles() ? " · 地形已加载" : "");
        graphics.text(this.font, dataText,
                this.width - 10 - this.font.width(dataText), 8, 0xFF9AA8B4, true);

        graphics.enableScissor(0, TOP, this.width, this.height - BOTTOM);
        this.drawTerrain(graphics);
        this.drawGrid(graphics);
        this.drawRoute(graphics);
        this.drawMarkers(graphics, mouseX, mouseY);
        graphics.disableScissor();

        if (this.data.airports.isEmpty() && this.data.navaids.isEmpty()) {
            graphics.centeredText(this.font, Component.literal("没有机场/导航点数据"),
                    this.width / 2, this.height / 2 - 18, 0xFFFFB347);
            graphics.centeredText(this.font, Component.literal("把 navdata.json 放到 config/elytra_flight_simulator/"),
                    this.width / 2, this.height / 2 + 2, 0xFF9AA8B4);
        }

        graphics.fill(this.width / 2 - 114, this.height - 100,
                this.width / 2 + 114, this.height - 76, 0xFF1A2028);
        graphics.fill(this.width / 2 - 114, this.height - 100,
                this.width / 2 + 114, this.height - 99, 0xFF3A444E);
        graphics.fill(this.width / 2 - 114, this.height - 77,
                this.width / 2 + 114, this.height - 76, 0xFF3A444E);
        graphics.text(this.font, "计划名", this.width / 2 - 180, this.height - 92, 0xFF9AA8B4, true);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        String hint = this.status.isBlank() ? this.defaultHint() : this.status;
        graphics.text(this.font, hint, 10, TOP + 20, 0xFFE8EEF3, true);
        if (this.draft.departure == null) {
            graphics.text(this.font, "第 1 步：点击起飞机场", 10, TOP + 6, 0xFFFFD27F, true);
        } else if (this.draft.arrival == null) {
            graphics.text(this.font, "第 2 步：可选导航点，点击落地机场", 10, TOP + 6, 0xFFFFD27F, true);
        }
    }

    private String defaultHint() {
        return this.draft.isComplete() ? "航线已完成，点击「创建计划」" : "滚轮缩放 · 空白处拖动平移";
    }

    private void drawTerrain(GuiGraphicsExtractor graphics) {
        for (TerrainTileStore.Tile tile : TerrainTileStore.tiles()) {
            int x0 = (int) Math.floor(this.screenX(tile.minX));
            int x1 = (int) Math.ceil(this.screenX(tile.maxX));
            int y0 = (int) Math.floor(this.screenY(tile.minZ));
            int y1 = (int) Math.ceil(this.screenY(tile.maxZ));
            if (x1 < 0 || x0 > this.width || y1 < TOP || y0 > this.height - BOTTOM) {
                continue;
            }
            var texture = TerrainTileStore.texture(tile);
            if (texture == null) {
                continue;
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x0, y0, 0.0f, 0.0f,
                    Math.max(1, x1 - x0), Math.max(1, y1 - y0),
                    tile.width, tile.height, tile.width, tile.height, 0xFFFFFFFF);
        }
    }

    private void drawGrid(GuiGraphicsExtractor graphics) {        double step = 10;
        while (step * this.scale < 42) {
            step *= 10;
        }
        double left = this.worldX(0);
        double right = this.worldX(this.width);
        double top = this.worldZ(TOP);
        double bottom = this.worldZ(this.height - BOTTOM);

        long firstX = (long) Math.floor(left / step) * (long) step;
        for (long x = firstX; x <= right; x += (long) step) {
            int sx = (int) Math.round(this.screenX(x));
            boolean axis = x == 0;
            graphics.fill(sx, TOP, sx + 1, this.height - BOTTOM, axis ? 0x6640C0FF : 0x1FFFFFFF);
            if (axis || step * this.scale > 80) {
                this.mapLabel(graphics, Long.toString(x), sx + 3, this.height - BOTTOM - 14,
                        axis ? 0xFF40C0FF : 0xFF708090);
            }
        }
        long firstZ = (long) Math.floor(top / step) * (long) step;
        for (long z = firstZ; z <= bottom; z += (long) step) {
            int sy = (int) Math.round(this.screenY(z));
            boolean axis = z == 0;
            graphics.fill(0, sy, this.width, sy + 1, axis ? 0x6640C0FF : 0x1FFFFFFF);
            if ((axis || step * this.scale > 80)
                    && sy >= TOP + 32 && sy <= this.height - BOTTOM - 12) {
                this.mapLabel(graphics, Long.toString(z), 4, sy + 2,
                        axis ? 0xFF40C0FF : 0xFF708090);
            }
        }
    }

    private void drawRoute(GuiGraphicsExtractor graphics) {
        List<double[]> points = new ArrayList<>();
        NavData.Airport departure = this.data.airport(this.draft.departure);
        if (departure != null) {
            points.add(new double[]{departure.x, departure.z});
        }
        for (String navaidId : this.draft.navaids) {
            NavData.Navaid navaid = this.data.navaid(navaidId);
            if (navaid != null) {
                points.add(new double[]{navaid.x, navaid.z});
            }
        }
        NavData.Airport arrival = this.data.airport(this.draft.arrival);
        if (arrival != null) {
            points.add(new double[]{arrival.x, arrival.z});
        }
        for (int i = 0; i + 1 < points.size(); i++) {
            this.line(graphics,
                    (int) Math.round(this.screenX(points.get(i)[0])),
                    (int) Math.round(this.screenY(points.get(i)[1])),
                    (int) Math.round(this.screenX(points.get(i + 1)[0])),
                    (int) Math.round(this.screenY(points.get(i + 1)[1])),
                    0xFFFFB347);
        }
    }

    private void drawMarkers(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.drawApproachReferences(graphics);
        for (NavData.Navaid navaid : this.data.navaids) {
            int x = (int) Math.round(this.screenX(navaid.x));
            int y = (int) Math.round(this.screenY(navaid.z));
            if (x < -30 || x > this.width + 30 || y < TOP - 30 || y > this.height - BOTTOM + 30) {
                continue;
            }
            boolean selected = this.draft.navaids.contains(navaid.id);
            boolean hovered = Math.abs(mouseX - x) <= HIT_RADIUS && Math.abs(mouseY - y) <= HIT_RADIUS;
            int color = hovered ? 0xFFFFFFFF : selected ? 0xFFFFB347 : 0xFF40D0FF;
            graphics.fill(x, y - 5, x + 1, y + 1, color);
            graphics.fill(x - 5, y - 5, x + 1, y + 1, color);
            graphics.fill(x - 5, y + 1, x + 6, y + 2, color);
            this.mapLabel(graphics, navaid.displayName(), x + 8, y - 4, color);
        }
        for (NavData.Airport airport : this.data.airports) {
            int x = (int) Math.round(this.screenX(airport.x));
            int y = (int) Math.round(this.screenY(airport.z));
            if (x < -30 || x > this.width + 30 || y < TOP - 30 || y > this.height - BOTTOM + 30) {
                continue;
            }
            boolean selected = airport.id.equals(this.draft.departure) || airport.id.equals(this.draft.arrival);
            boolean hovered = Math.abs(mouseX - x) <= HIT_RADIUS && Math.abs(mouseY - y) <= HIT_RADIUS;
            int color = hovered ? 0xFFFFFFFF : selected ? 0xFFFFB347 : 0xFF58E08A;
            graphics.fill(x - 5, y - 5, x + 6, y + 6, color);
            this.mapLabel(graphics, airport.displayName(), x + 8, y - 4, color);
        }
    }

    private void drawApproachReferences(GuiGraphicsExtractor graphics) {
        ApproachNavaids.Match planned = this.currentArrivalMatch();
        boolean hasArrival = this.draft.arrival != null;
        for (NavData.Airport airport : this.data.airports) {
            boolean plannedArrival = airport.id.equals(this.draft.arrival);
            boolean labelOuter = plannedArrival || !hasArrival;
            for (NavData.Runway runway : airport.runways) {
                if (runway == null) {
                    continue;
                }
                this.drawRunwayLine(graphics, runway, planned, plannedArrival);
                List<NavData.End> ends = new ArrayList<>();
                if (runway.ends != null) {
                    for (NavData.End end : runway.ends) {
                        if (end != null) {
                            ends.add(end);
                        }
                    }
                }
                if (ends.isEmpty()) {
                    this.drawReferencePair(graphics, airport, runway, null, planned, plannedArrival,
                            labelOuter, !hasArrival);
                } else {
                    for (NavData.End end : ends) {
                        this.drawReferencePair(graphics, airport, runway, end, planned, plannedArrival,
                                labelOuter, false);
                    }
                }
            }
        }
    }

    private void drawRunwayLine(GuiGraphicsExtractor graphics, NavData.Runway runway,
                                ApproachNavaids.Match planned, boolean plannedArrival) {
        List<NavData.End> ends = new ArrayList<>();
        if (runway.ends != null) {
            for (NavData.End end : runway.ends) {
                if (end != null) {
                    ends.add(end);
                }
            }
        }
        if (ends.size() < 2) {
            return;
        }
        boolean selectedRunway = plannedArrival && planned.hasRunway() && planned.runway() == runway;
        int color = selectedRunway ? 0xFF7FE0C0 : plannedArrival ? 0xCC5C8A86 : 0xAA394B56;
        this.line(graphics,
                (int) Math.round(this.screenX(ends.get(0).x)),
                (int) Math.round(this.screenY(ends.get(0).z)),
                (int) Math.round(this.screenX(ends.get(1).x)),
                (int) Math.round(this.screenY(ends.get(1).z)),
                color);
    }

    private void drawReferencePair(GuiGraphicsExtractor graphics, NavData.Airport airport,
                                   NavData.Runway runway, NavData.End end,
                                   ApproachNavaids.Match planned, boolean plannedArrival,
                                   boolean labelOuter, boolean labelInnerFallback) {
        RunwaySelection.Candidate candidate = new RunwaySelection.Candidate(runway, end);
        int heading = candidate.heading();
        int thresholdX = candidate.thresholdX(airport);
        int thresholdZ = candidate.thresholdZ(airport);
        int[] outer = IlsProfile.outerPoint(thresholdX, thresholdZ, heading);
        int[] inner = IlsProfile.innerPoint(thresholdX, thresholdZ, heading);
        boolean selected = end != null && plannedArrival && planned.hasRunway()
                && planned.runway() == runway && planned.end() == end;
        String runwayLabel = RunwaySelection.runwayLabel(airport, runway);
        String endSuffix = end == null ? "" : " " + end.displayName();
        if (plannedArrival) {
            this.line(graphics,
                    (int) Math.round(this.screenX(thresholdX)),
                    (int) Math.round(this.screenY(thresholdZ)),
                    (int) Math.round(this.screenX(outer[0])),
                    (int) Math.round(this.screenY(outer[1])),
                    selected ? 0xAAFFB347 : 0x557FE0C0);
        }
        int color = selected ? 0xFFFFD27F : plannedArrival ? 0xFF7FE0C0 : 0xFF56717C;
        boolean labelInner = labelInnerFallback || (plannedArrival && selected);
        this.drawReferenceMarker(graphics, outer[0], outer[1],
                labelOuter ? runwayLabel + endSuffix + " 外" : null, color);
        this.drawReferenceMarker(graphics, inner[0], inner[1],
                labelInner ? runwayLabel + endSuffix + " 内" : null, color);
    }

    private void drawReferenceMarker(GuiGraphicsExtractor graphics, int worldX, int worldZ, String label,
                                     int color) {
        int x = (int) Math.round(this.screenX(worldX));
        int y = (int) Math.round(this.screenY(worldZ));
        if (x < -30 || x > this.width + 30 || y < TOP - 30 || y > this.height - BOTTOM + 30) {
            return;
        }
        graphics.fill(x - 4, y, x + 5, y + 1, color);
        graphics.fill(x, y - 4, x + 1, y + 5, color);
        if (label != null) {
            this.mapLabel(graphics, label, x + 6, y + 5, color);
        }
    }

    private void mapLabel(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        int labelX = Math.max(4, Math.min(x, this.width - this.font.width(text) - 4));
        int labelY = Math.max(TOP + 2, Math.min(y, this.height - BOTTOM - 12));
        graphics.text(this.font, text, labelX, labelY, color, true);
    }

    private void line(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int error = dx + dy;
        while (true) {
            graphics.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int e2 = 2 * error;
            if (e2 >= dy) {
                error += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                error += dx;
                y0 += sy;
            }
        }
    }

    private boolean selectAt(double mouseX, double mouseY) {
        NavData.Airport bestAirport = null;
        double bestAirportDistance = HIT_RADIUS;
        for (NavData.Airport airport : this.data.airports) {
            double distance = Math.hypot(mouseX - this.screenX(airport.x), mouseY - this.screenY(airport.z));
            if (distance < bestAirportDistance) {
                bestAirportDistance = distance;
                bestAirport = airport;
            }
        }
        NavData.Navaid bestNavaid = null;
        double bestNavaidDistance = HIT_RADIUS;
        for (NavData.Navaid navaid : this.data.navaids) {
            double distance = Math.hypot(mouseX - this.screenX(navaid.x), mouseY - this.screenY(navaid.z));
            if (distance < bestNavaidDistance) {
                bestNavaidDistance = distance;
                bestNavaid = navaid;
            }
        }
        if (bestAirport == null && bestNavaid == null) {
            return false;
        }
        if (bestAirport != null && (this.draft.departure == null || this.draft.arrival == null)) {
            if (this.draft.departure == null) {
                this.draft.departure = bestAirport.id;
                this.status = "起飞机场：" + bestAirport.displayName();
            } else {
                if (bestAirport.id.equals(this.draft.departure)) {
                    this.status = "落地机场不能和起飞机场相同";
                    return true;
                }
                this.selectArrival(bestAirport);
            }
            return true;
        }
        if (bestNavaid != null && this.draft.departure != null && this.draft.arrival == null) {
            this.draft.navaids.add(bestNavaid.id);
            this.status = "已添加导航点：" + bestNavaid.displayName();
            return true;
        }
        return false;
    }

    /**
     * Records the arrival airport and, when the route-selected runway end has a bound navaid,
     * appends that navaid as the last plan waypoint automatically. The end is chosen from the
     * route: the last waypoint the pilot selected before the airport (or the departure airport
     * when the plan has no waypoints). Every runway of the airport is searched. The explicit
     * landing-end fields stay empty until the pilot cycles them with the button; airports without
     * runway ends or without a usable binding keep the old manual selection flow.
     */
    private void selectArrival(NavData.Airport airport) {
        this.removeAutoApproachNavaid();
        this.draft.arrival = airport.id;
        this.draft.clearLandingEnd();
        NavData.Navaid lastWaypoint = this.lastWaypoint();
        NavData.Airport departure = this.data.airport(this.draft.departure);
        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                airport, this.data, lastWaypoint, departure);
        this.applyLandingEnd(airport, match, "落地机场：" + airport.displayName(), false);
    }

    private NavData.Navaid lastWaypoint() {
        if (this.draft.navaids == null || this.draft.navaids.isEmpty()) {
            return null;
        }
        return this.data.navaid(this.draft.navaids.get(this.draft.navaids.size() - 1));
    }

    private ApproachNavaids.Match currentArrivalMatch() {
        NavData.Airport arrival = this.data.airport(this.draft.arrival);
        if (arrival == null) {
            return new ApproachNavaids.Match(null, null, null);
        }
        NavData.Airport departure = this.data.airport(this.draft.departure);
        return ApproachNavaids.resolveForChart(arrival, this.data,
                this.draft.arrivalRunwayId, this.draft.arrivalEndId,
                this.lastWaypoint(), departure);
    }

    /** Appends the bound approach navaid (once) and updates the status line for the chosen end. */
    private void applyLandingEnd(NavData.Airport airport, ApproachNavaids.Match match,
                                 String prefix, boolean explicit) {
        if (!match.hasEnd()) {
            this.status = prefix + "（无跑道端数据，可继续手动选最后航点）";
            return;
        }
        String endText = RunwaySelection.endLabel(airport, match.runway(), match.end());
        if (!match.hasNavaid()) {
            this.status = prefix + "（" + endText + " 未绑定有效进近点，可继续手动选最后航点）";
            return;
        }
        NavData.Navaid navaid = match.navaid();
        if (this.draft.navaids.contains(navaid.id)) {
            this.status = prefix + "（" + endText + "，进近点 " + navaid.displayName() + " 已在计划中）";
            return;
        }
        this.draft.navaids.add(navaid.id);
        this.autoApproachNavaid = navaid.id;
        this.status = prefix + "（" + endText + "，已自动加入"
                + (explicit ? "进近点 " : "近端进近点 ") + navaid.displayName() + "）";
    }

    /** Cycles the arrival airport's landing runway end and saves the explicit choice in the draft. */
    private void cycleLandingEnd() {
        NavData.Airport airport = this.data.airport(this.draft.arrival);
        if (airport == null) {
            this.status = "先选择落地机场，再选择落地端";
            return;
        }
        List<RunwaySelection.Candidate> ends = RunwaySelection.endCandidates(airport);
        if (ends.isEmpty()) {
            this.status = "落地机场 " + airport.displayName() + " 没有跑道端数据";
            return;
        }
        RunwaySelection.Candidate current = RunwaySelection.explicit(
                airport, this.draft.arrivalRunwayId, this.draft.arrivalEndId);
        if (current == null) {
            current = this.autoCandidate(airport);
        }
        int index = -1;
        if (current != null) {
            for (int i = 0; i < ends.size(); i++) {
                if (ends.get(i).equals(current)) {
                    index = i;
                    break;
                }
            }
        }
        RunwaySelection.Candidate next = ends.get((index + 1) % ends.size());
        this.removeAutoApproachNavaid();
        this.draft.arrivalRunwayId = next.runway().id;
        this.draft.arrivalEndId = next.end().id;
        ApproachNavaids.Match match = ApproachNavaids.resolveSelected(
                airport, this.data, this.draft.arrivalRunwayId, this.draft.arrivalEndId);
        this.applyLandingEnd(airport, match, "已选择落地端", true);
    }

    private RunwaySelection.Candidate autoCandidate(NavData.Airport airport) {
        NavData.Airport departure = this.data.airport(this.draft.departure);
        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                airport, this.data, this.lastWaypoint(), departure);
        return match.hasEnd() ? new RunwaySelection.Candidate(match.runway(), match.end()) : null;
    }

    /** Removes the automatically appended waypoint, but only while it is still the last one. */
    private void removeAutoApproachNavaid() {
        if (this.autoApproachNavaid == null) {
            return;
        }
        int last = this.draft.navaids.size() - 1;
        if (last >= 0 && this.autoApproachNavaid.equals(this.draft.navaids.get(last))) {
            this.draft.navaids.remove(last);
        }
        this.autoApproachNavaid = null;
    }

    private void undo() {
        if (this.draft.arrival != null) {
            this.draft.arrival = null;
            this.draft.clearLandingEnd();
            this.removeAutoApproachNavaid();
        } else if (!this.draft.navaids.isEmpty()) {
            this.draft.navaids.remove(this.draft.navaids.size() - 1);
        } else {
            this.draft.departure = null;
        }
        this.status = "已撤销上一步";
    }

    private void clearSelection() {
        this.draft = RoutePlan.empty();
        this.autoApproachNavaid = null;
        this.status = "已清空选择";
    }

    private void confirm() {
        if (!this.draft.isComplete()) {
            this.status = "需要：起飞机场 → 落地机场（导航点可选）";
            return;
        }
        NavData.Airport arrival = this.data.airport(this.draft.arrival);
        if (arrival != null && this.draft.hasLandingEnd()
                && RunwaySelection.explicit(arrival, this.draft.arrivalRunwayId, this.draft.arrivalEndId) == null) {
            this.draft.clearLandingEnd();
        }
        if (!this.draft.referencesValidData(this.data)) {
            this.status = "有导航点已不在当前数据中，请重新选择";
            return;
        }
        String name = this.nameField.getValue() == null ? "" : this.nameField.getValue().trim();
        if (name.isEmpty()) {
            name = this.draft.departure + "-" + this.draft.arrival;
        }
        this.draft.name = name;
        PlanManager.setCurrent(this.draft);
        FlightPlanAdapter.activate(this.draft);
        if (this.minecraft != null) {
            ScreenSwitch.show(this.minecraft, this.parent);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && !this.overWidget(event.x(), event.y())
                && event.y() >= TOP && event.y() <= this.height - BOTTOM) {
            if (this.selectAt(event.x(), event.y())) {
                this.dragging = false;
                return true;
            }
            this.dragging = true;
            this.dragged = false;
            this.dragStartX = (int) event.x();
            this.dragStartY = (int) event.y();
            this.dragCenterX = this.centerX;
            this.dragCenterZ = this.centerZ;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean overWidget(double mouseX, double mouseY) {
        for (var child : this.children()) {
            if (child.isMouseOver(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging) {
            if (Math.abs(event.x() - this.dragStartX) > 2 || Math.abs(event.y() - this.dragStartY) > 2) {
                this.dragged = true;
            }
            this.centerX = this.dragCenterX - (event.x() - this.dragStartX) / this.scale;
            this.centerZ = this.dragCenterZ - (event.y() - this.dragStartY) / this.scale;
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragging) {
            this.dragging = false;
            if (!this.dragged && event.button() == 0
                    && event.y() >= TOP && event.y() <= this.height - BOTTOM) {
                this.selectAt(event.x(), event.y());
            }
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY < TOP || mouseY > this.height - BOTTOM) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        double worldX = this.worldX(mouseX);
        double worldZ = this.worldZ(mouseY);
        double factor = scrollY > 0 ? 1.2 : 1.0 / 1.2;
        this.scale = Mth.clamp(this.scale * factor, 0.01, 8.0);
        this.centerX = worldX - (mouseX - this.width / 2.0) / this.scale;
        this.centerZ = worldZ - (mouseY - this.mapCenterY()) / this.scale;
        return true;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenSwitch.show(this.minecraft, this.parent);
        }
    }
}
