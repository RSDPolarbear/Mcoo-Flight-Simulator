package dev.betterelytra.gui;

import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only vertical profile of the planned route: horizontal distance versus
 * absolute altitude. Terrain is intentionally not drawn here; it will come from
 * the offline terrain tiles in a later step.
 */
public final class FlightPlanProfileScreen extends Screen {
    private static final int TOP = 58;
    private static final int BOTTOM = 76;
    private static final int LEFT = 62;
    private static final int RIGHT = 28;

    private final Screen parent;
    private final RoutePlan plan;
    private final NavData data;

    private final List<ProfilePoint> points = new ArrayList<>();
    private double totalDistance;
    private double minAltitude;
    private double maxAltitude;

    public FlightPlanProfileScreen(Screen parent, RoutePlan plan) {
        super(Component.literal("航线高度剖面"));
        this.parent = parent;
        this.plan = plan == null ? RoutePlan.empty() : plan.copy();
        this.data = NavDataStore.data();
    }

    @Override
    protected void init() {
        this.buildProfile();
        int center = this.width / 2;
        this.addRenderableWidget(Button.builder(Component.literal("返回航图"), button -> this.onClose())
                .bounds(center - 50, this.height - 30, 100, 20).build());
    }

    private void buildProfile() {
        this.points.clear();
        this.totalDistance = 0.0;
        this.minAltitude = Double.MAX_VALUE;
        this.maxAltitude = -Double.MAX_VALUE;
        if (this.plan == null || this.plan.departure == null || this.plan.arrival == null) {
            return;
        }
        NavData.Airport departure = this.data.airport(this.plan.departure);
        NavData.Airport arrival = this.data.airport(this.plan.arrival);
        if (departure == null || arrival == null) {
            return;
        }

        List<RawPoint> raw = new ArrayList<>();
        raw.add(new RawPoint(departure.x, departure.z, departure.elevation,
                "起飞 " + departure.displayName(), true));
        if (this.plan.navaids != null) {
            for (String id : this.plan.navaids) {
                NavData.Navaid navaid = this.data.navaid(id);
                if (navaid != null) {
                    raw.add(new RawPoint(navaid.x, navaid.z, navaid.altitude,
                            navaid.displayName(), false));
                }
            }
        }
        raw.add(new RawPoint(arrival.x, arrival.z, arrival.elevation,
                "落地 " + arrival.displayName(), true));

        double distance = 0.0;
        RawPoint previous = null;
        for (RawPoint rawPoint : raw) {
            if (previous != null) {
                distance += Math.hypot(rawPoint.x - previous.x, rawPoint.z - previous.z);
            }
            this.points.add(new ProfilePoint(distance, rawPoint.altitude, rawPoint.label, rawPoint.airport));
            this.minAltitude = Math.min(this.minAltitude, rawPoint.altitude);
            this.maxAltitude = Math.max(this.maxAltitude, rawPoint.altitude);
            previous = rawPoint;
        }
        this.totalDistance = distance;

        if (this.points.isEmpty()) {
            this.minAltitude = 0;
            this.maxAltitude = 100;
        } else {
            double margin = Math.max(20.0, (this.maxAltitude - this.minAltitude) * 0.18);
            this.minAltitude = Math.floor((this.minAltitude - margin) / 20.0) * 20.0;
            this.maxAltitude = Math.ceil((this.maxAltitude + margin) / 20.0) * 20.0;
            if (this.maxAltitude - this.minAltitude < 80.0) {
                this.maxAltitude = this.minAltitude + 80.0;
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF0B0F14);
        graphics.fill(0, 0, this.width, TOP, 0xFF11161C);
        graphics.fill(0, TOP, this.width, TOP + 1, 0xFF2A333C);

        graphics.text(this.font, "航线高度剖面", 14, 10, 0xFFF0F4F8, true);
        if (this.plan != null) {
            String subtitle = this.plan.displayName() + "  ·  " + Math.round(this.totalDistance) + " 格";
            graphics.text(this.font, subtitle, 14, 26, 0xFF8FA3B3, true);
        }
        graphics.text(this.font, "横轴：航路距离　纵轴：计划高度 Y", this.width - 14 - this.font.width("横轴：航路距离　纵轴：计划高度 Y"),
                10, 0xFF6F8494, true);

        int chartLeft = LEFT;
        int chartRight = this.width - RIGHT;
        int chartTop = TOP + 24;
        int chartBottom = this.height - BOTTOM;
        if (chartRight <= chartLeft || chartBottom <= chartTop) {
            return;
        }

        this.drawGrid(graphics, chartLeft, chartTop, chartRight, chartBottom);
        if (this.points.isEmpty()) {
            graphics.centeredText(this.font, Component.literal("计划未完成，无法生成高度剖面"),
                    this.width / 2, this.height / 2 - 10, 0xFFFFB347);
            graphics.centeredText(this.font, Component.literal("返回航图，选择起飞机场、落地机场并载入计划"),
                    this.width / 2, this.height / 2 + 8, 0xFF8FA3B3);
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
            return;
        }

        this.drawAreaAndLine(graphics, chartLeft, chartTop, chartRight, chartBottom);
        this.drawPoints(graphics, chartLeft, chartTop, chartRight, chartBottom);
        this.drawAxisLabels(graphics, chartLeft, chartTop, chartRight, chartBottom);

        graphics.text(this.font, "当前只显示计划高度；真实地形/等高线需要从世界存档生成。",
                14, this.height - 54, 0xFF6F8494, true);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawGrid(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        graphics.fill(left, top, right, bottom, 0xFF0F151B);
        graphics.fill(left, bottom, right, bottom + 1, 0xFF3A4650);
        graphics.fill(left, top, left + 1, bottom, 0xFF3A4650);

        for (int i = 0; i <= 4; i++) {
            int y = top + (bottom - top) * i / 4;
            graphics.fill(left, y, right, y + 1, i == 4 ? 0xFF33404A : 0xFF222C34);
            int altitude = (int) Math.round(this.maxAltitude - (this.maxAltitude - this.minAltitude) * i / 4.0);
            String label = altitude + " Y";
            graphics.text(this.font, label, left - this.font.width(label) - 7, y - 4, 0xFF8FA3B3, true);
        }
        for (int i = 0; i <= 4; i++) {
            int x = left + (right - left) * i / 4;
            graphics.fill(x, top, x + 1, bottom, i == 0 ? 0xFF33404A : 0xFF222C34);
            String label = Math.round(this.totalDistance * i / 4.0) + " 格";
            int labelWidth = this.font.width(label);
            int labelX = Mth.clamp(x - labelWidth / 2, left, right - labelWidth);
            graphics.text(this.font, label, labelX, bottom + 6, 0xFF8FA3B3, true);
        }
    }

    private void drawAreaAndLine(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        int previousX = -1;
        int previousY = -1;
        for (int x = left; x <= right; x++) {
            double distance = this.totalDistance <= 0.0 ? 0.0 : (x - left) * this.totalDistance / (right - left);
            double altitude = this.altitudeAt(distance);
            int y = this.altitudeY(altitude, top, bottom);
            graphics.fill(x, y, x + 1, bottom, 0x332E6F95);
            if (previousX >= 0) {
                this.line(graphics, previousX, previousY, x, y, 0xFFFFB74D);
            }
            previousX = x;
            previousY = y;
        }
    }

    private void drawPoints(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        for (int i = 0; i < this.points.size(); i++) {
            ProfilePoint point = this.points.get(i);
            int x = this.distanceX(point.distance, left, right);
            int y = this.altitudeY(point.altitude, top, bottom);
            int color = point.airport ? 0xFF6BE07A : 0xFFEAF2F8;
            graphics.fill(x - 3, y - 3, x + 4, y + 4, 0xFF0B0F14);
            graphics.fill(x - 2, y - 2, x + 3, y + 3, color);

            if (this.points.size() <= 10) {
                String label = point.label;
                int width = this.font.width(label);
                int labelX = Mth.clamp(x - width / 2, left, right - width);
                int labelY = y - 17;
                if (labelY < top + 3) {
                    labelY = y + 8;
                }
                graphics.fill(labelX - 3, labelY - 2, labelX + width + 3, labelY + 10, 0xB30B0F14);
                graphics.text(this.font, label, labelX, labelY, point.airport ? 0xFF9BE7A5 : 0xFFEAF2F8, true);
            }
        }
    }

    private void drawAxisLabels(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        graphics.text(this.font, "高度", 10, top - 16, 0xFF8FA3B3, true);
        graphics.text(this.font, "距离", right - 26, bottom + 22, 0xFF8FA3B3, true);
    }

    private double altitudeAt(double distance) {
        if (this.points.isEmpty()) {
            return this.minAltitude;
        }
        ProfilePoint previous = this.points.getFirst();
        for (int i = 1; i < this.points.size(); i++) {
            ProfilePoint next = this.points.get(i);
            if (distance <= next.distance) {
                double span = next.distance - previous.distance;
                if (span <= 0.0) {
                    return next.altitude;
                }
                double t = Mth.clamp((distance - previous.distance) / span, 0.0, 1.0);
                return previous.altitude + (next.altitude - previous.altitude) * t;
            }
            previous = next;
        }
        return this.points.getLast().altitude;
    }

    private int distanceX(double distance, int left, int right) {
        if (this.totalDistance <= 0.0) {
            return left;
        }
        return left + (int) Math.round(distance / this.totalDistance * (right - left));
    }

    private int altitudeY(double altitude, int top, int bottom) {
        double range = Math.max(1.0, this.maxAltitude - this.minAltitude);
        return top + (int) Math.round((this.maxAltitude - altitude) / range * (bottom - top));
    }

    private void line(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        int x = x0;
        int y = y0;
        while (true) {
            graphics.fill(x, y, x + 1, y + 1, color);
            if (x == x1 && y == y1) {
                return;
            }
            int e2 = err * 2;
            if (e2 >= dy) {
                err += dy;
                x += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y += sy;
            }
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenSwitch.show(this.minecraft, this.parent);
        }
    }

    private record RawPoint(int x, int z, int altitude, String label, boolean airport) {
    }

    private record ProfilePoint(double distance, int altitude, String label, boolean airport) {
    }
}
