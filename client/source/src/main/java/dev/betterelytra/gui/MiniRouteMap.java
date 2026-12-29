package dev.betterelytra.gui;

import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.gui.panel.PanelStyle;
import dev.betterelytra.nav.NavData;
import net.minecraft.util.Mth;

/**
 * Miniature schematic route map embedded in the hardcore panel's FLIGHT PLAN card.
 *
 * <p>The projection is the same schematic (X/Z grid) idea as {@link FlightPlanMapScreen}, but the
 * viewport is a small square instead of the whole screen. It is panned by dragging and never
 * zoomed: the panel wheel keeps scrolling the panel. Everything is drawn in panel design
 * coordinates and clipped to the map rectangle by the drawing helpers, so the panel's own
 * scissor band stays the only clip region.</p>
 */
final class MiniRouteMap {
    /** Rendering bridge so the map can be painted by HiOre or any other host. */
    interface Painter {
        void fill(int x1, int y1, int x2, int y2, int argb);

        int textWidth(String text);

        void text(String text, int x, int y, int argb);

        void centeredText(String text, int centerX, int y, int argb);

        void centeredTextIn(String text, int centerX, int top, int height, int argb);
    }

    /** Largest square that fits the MID_HEIGHT card with a small bottom margin. */
    static final int MAX_SIZE = 110;

    private static final int PADDING = 7;
    private static final double MIN_SCALE = 0.02;
    private static final double MAX_SCALE = 2.0;
    /** Keeps a single point / very short route from zooming to a meaningless close-up. */
    private static final double MIN_RANGE = 256.0;
    private static final double GRID_MIN_PIXELS = 20.0;
    private static final int MAX_MARKERS = 300;
    private static final NavData EMPTY = NavData.empty();

    private static final int BACKGROUND = 0xFF0A0E12;
    private static final int GRID = 0x1FFFFFFF;
    private static final int GRID_AXIS = 0x5540C0FF;
    private static final int ROUTE = PanelStyle.ACCENT;
    private static final int AIRPORT = 0xFF58E08A;
    private static final int NAVAID = 0xFF40D0FF;
    private static final int SHIP = 0xFFFFFFFF;
    private static final int HINT = 0xFF8899A6;
    private static final int HINT_BACKDROP = 0x99070A0D;

    private int x;
    private int y;
    private int size = MAX_SIZE;
    private double centerX;
    private double centerZ;
    private double scale = 0.2;

    private boolean dragging;
    private double dragX;
    private double dragZ;

    private RoutePlan lastPlan;
    private NavData lastData;
    private int lastAirports = -1;
    private int lastNavaids = -1;
    private boolean lastPilot;

    void setBounds(int x, int y, int size) {
        this.x = x;
        this.y = y;
        this.size = Math.max(24, size);
    }

    int x() {
        return this.x;
    }

    int y() {
        return this.y;
    }

    int size() {
        return this.size;
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX < this.x + this.size
                && mouseY >= this.y && mouseY < this.y + this.size;
    }

    boolean isDragging() {
        return this.dragging;
    }

    void beginDrag(double mouseX, double mouseY) {
        this.dragging = true;
        this.dragX = mouseX;
        this.dragZ = mouseY;
    }

    /** Pans the map so the world follows the mouse: dragging right moves the view west. */
    void dragTo(double mouseX, double mouseY) {
        if (!this.dragging || this.scale <= 0.0) {
            return;
        }
        this.centerX = Mth.clamp(this.centerX - (mouseX - this.dragX) / this.scale, -3.0e7, 3.0e7);
        this.centerZ = Mth.clamp(this.centerZ - (mouseY - this.dragZ) / this.scale, -3.0e7, 3.0e7);
        this.dragX = mouseX;
        this.dragZ = mouseY;
    }

    void endDrag() {
        this.dragging = false;
    }

    /** Forces the next {@link #ensureFit} call to recompute the view (for example after clearing a plan). */
    void invalidate() {
        this.lastPlan = null;
        this.lastData = null;
        this.lastAirports = -1;
        this.lastNavaids = -1;
        this.lastPilot = false;
    }

    /**
     * Fits the view to the current plan, then to all navdata, then to the pilot. The fit is only
     * recomputed when the inputs change, so panning survives panel re-layouts (scroll rebuilds).
     */
    void ensureFit(RoutePlan plan, NavData data, boolean pilot, double pilotX, double pilotZ) {
        NavData safe = data == null ? EMPTY : data;
        if (this.lastPlan == plan && this.lastData == safe
                && this.lastAirports == safe.airports.size()
                && this.lastNavaids == safe.navaids.size()
                && this.lastPilot == pilot) {
            return;
        }
        this.lastPlan = plan;
        this.lastData = safe;
        this.lastAirports = safe.airports.size();
        this.lastNavaids = safe.navaids.size();
        this.lastPilot = pilot;
        this.fit(plan, safe, pilot, pilotX, pilotZ);
    }

    private void fit(RoutePlan plan, NavData data, boolean pilot, double pilotX, double pilotZ) {
        double minX = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        boolean hasPoint = false;

        if (plan != null && plan.isComplete()) {
            NavData.Airport departure = data.airport(plan.departure);
            if (departure != null) {
                minX = Math.min(minX, departure.x);
                maxX = Math.max(maxX, departure.x);
                minZ = Math.min(minZ, departure.z);
                maxZ = Math.max(maxZ, departure.z);
                hasPoint = true;
            }
            if (plan.navaids != null) {
                for (String id : plan.navaids) {
                    NavData.Navaid navaid = data.navaid(id);
                    if (navaid == null) {
                        continue;
                    }
                    minX = Math.min(minX, navaid.x);
                    maxX = Math.max(maxX, navaid.x);
                    minZ = Math.min(minZ, navaid.z);
                    maxZ = Math.max(maxZ, navaid.z);
                    hasPoint = true;
                }
            }
            NavData.Airport arrival = data.airport(plan.arrival);
            if (arrival != null) {
                minX = Math.min(minX, arrival.x);
                maxX = Math.max(maxX, arrival.x);
                minZ = Math.min(minZ, arrival.z);
                maxZ = Math.max(maxZ, arrival.z);
                hasPoint = true;
            }
        }
        if (!hasPoint) {
            for (NavData.Airport airport : data.airports) {
                if (airport == null) {
                    continue;
                }
                minX = Math.min(minX, airport.x);
                maxX = Math.max(maxX, airport.x);
                minZ = Math.min(minZ, airport.z);
                maxZ = Math.max(maxZ, airport.z);
                hasPoint = true;
            }
            for (NavData.Navaid navaid : data.navaids) {
                if (navaid == null) {
                    continue;
                }
                minX = Math.min(minX, navaid.x);
                maxX = Math.max(maxX, navaid.x);
                minZ = Math.min(minZ, navaid.z);
                maxZ = Math.max(maxZ, navaid.z);
                hasPoint = true;
            }
        }
        if (!hasPoint && pilot && Double.isFinite(pilotX) && Double.isFinite(pilotZ)) {
            minX = pilotX;
            maxX = pilotX;
            minZ = pilotZ;
            maxZ = pilotZ;
            hasPoint = true;
        }
        if (!hasPoint) {
            // No data at all: park the view at the origin. The renderer shows a placeholder and
            // never projects anything, so this cannot leak NaN into the drawing code.
            this.centerX = 0.0;
            this.centerZ = 0.0;
            this.scale = 0.2;
            return;
        }
        double rangeX = Math.max(MIN_RANGE, maxX - minX);
        double rangeZ = Math.max(MIN_RANGE, maxZ - minZ);
        double usable = Math.max(8.0, this.size - PADDING * 2.0);
        this.scale = Mth.clamp(Math.min(usable / rangeX, usable / rangeZ), MIN_SCALE, MAX_SCALE);
        this.centerX = (minX + maxX) / 2.0;
        this.centerZ = (minZ + maxZ) / 2.0;
    }

    double screenX(double worldX) {
        return this.x + this.size / 2.0 + (worldX - this.centerX) * this.scale;
    }

    double screenY(double worldZ) {
        return this.y + this.size / 2.0 + (worldZ - this.centerZ) * this.scale;
    }

    double worldX(double screenX) {
        return this.centerX + (screenX - (this.x + this.size / 2.0)) / this.scale;
    }

    double worldZ(double screenY) {
        return this.centerZ + (screenY - (this.y + this.size / 2.0)) / this.scale;
    }

    double centerX() {
        return this.centerX;
    }

    double centerZ() {
        return this.centerZ;
    }

    double scale() {
        return this.scale;
    }

    /** Grid interval in blocks: smallest 1/2/5 decade that keeps cells at least 20 px wide. */
    static double gridStep(double scale) {
        double decade = 10.0;
        while (true) {
            double one = decade;
            double two = decade * 2.0;
            double five = decade * 5.0;
            if (one * scale >= GRID_MIN_PIXELS) {
                return one;
            }
            if (two * scale >= GRID_MIN_PIXELS) {
                return two;
            }
            if (five * scale >= GRID_MIN_PIXELS) {
                return five;
            }
            decade *= 10.0;
        }
    }

    /** Compact block-span label such as {@code 1700格}; rounded so it stays readable at 110 px. */
    static String rangeLabel(double scale, int size) {
        double blocks = size / scale;
        long rounded;
        if (blocks >= 1000.0) {
            rounded = Math.round(blocks / 100.0) * 100L;
        } else if (blocks >= 100.0) {
            rounded = Math.round(blocks / 10.0) * 10L;
        } else {
            rounded = Math.max(1L, Math.round(blocks));
        }
        return rounded + "格";
    }

    void render(Painter painter, RoutePlan plan, NavData data,
                boolean pilot, double pilotX, double pilotZ, int heading) {
        NavData safe = data == null ? EMPTY : data;
        this.ensureFit(plan, safe, pilot, pilotX, pilotZ);

        int right = this.x + this.size;
        int bottom = this.y + this.size;
        painter.fill(this.x, this.y, right, bottom, BACKGROUND);
        this.drawGrid(painter);
        this.drawRoute(painter, plan, safe);
        this.drawMarkers(painter, plan, safe);
        this.drawPilot(painter, pilot, pilotX, pilotZ, heading);

        boolean empty = safe.airports.isEmpty() && safe.navaids.isEmpty() && !this.planResolvable(plan, safe);
        if (empty) {
            painter.centeredTextIn("无航图数据", this.x + this.size / 2,
                    this.y, this.size, PanelStyle.TEXT_DIM);
        } else if (this.scale > 0.0) {
            String hint = rangeLabel(this.scale, this.size);
            int hintX = right - painter.textWidth(hint) - 3;
            int hintY = bottom - 10;
            painter.fill(hintX - 2, hintY - 1, right - 1, hintY + 9, HINT_BACKDROP);
            painter.text(hint, hintX, hintY, HINT);
        }

        // Border last so markers or the grid never paint over it.
        painter.fill(this.x, this.y, right, this.y + 1, PanelStyle.EDGE_LIGHT);
        painter.fill(this.x, this.y, this.x + 1, bottom, PanelStyle.EDGE_LIGHT);
        painter.fill(this.x, bottom - 1, right, bottom, PanelStyle.EDGE_DARK);
        painter.fill(right - 1, this.y, right, bottom, PanelStyle.EDGE_DARK);
    }

    private boolean planResolvable(RoutePlan plan, NavData data) {
        if (plan == null || !plan.isComplete()) {
            return false;
        }
        if (data.airport(plan.departure) != null || data.airport(plan.arrival) != null) {
            return true;
        }
        if (plan.navaids != null) {
            for (String id : plan.navaids) {
                if (data.navaid(id) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    private void drawGrid(Painter painter) {
        if (this.scale <= 0.0) {
            return;
        }
        int right = this.x + this.size;
        int bottom = this.y + this.size;
        double step = gridStep(this.scale);
        double left = this.worldX(this.x);
        double rightWorld = this.worldX(right);
        double top = this.worldZ(this.y);
        double bottomWorld = this.worldZ(bottom);

        long firstX = (long) Math.floor(left / step) * (long) step;
        for (long worldX = firstX; worldX <= rightWorld; worldX += (long) step) {
            int sx = (int) Math.round(this.screenX(worldX));
            if (sx <= this.x || sx >= right - 1) {
                continue;
            }
            painter.fill(sx, this.y + 1, sx + 1, bottom - 1, worldX == 0 ? GRID_AXIS : GRID);
        }
        long firstZ = (long) Math.floor(top / step) * (long) step;
        for (long worldZ = firstZ; worldZ <= bottomWorld; worldZ += (long) step) {
            int sy = (int) Math.round(this.screenY(worldZ));
            if (sy <= this.y || sy >= bottom - 1) {
                continue;
            }
            painter.fill(this.x + 1, sy, right - 1, sy + 1, worldZ == 0 ? GRID_AXIS : GRID);
        }
    }

    private void drawRoute(Painter painter, RoutePlan plan, NavData data) {
        if (plan == null || !plan.isComplete()) {
            return;
        }
        NavData.Airport departure = data.airport(plan.departure);
        int previousX = departure == null ? Integer.MIN_VALUE : (int) Math.round(this.screenX(departure.x));
        int previousY = departure == null ? Integer.MIN_VALUE : (int) Math.round(this.screenY(departure.z));
        if (plan.navaids != null) {
            for (String id : plan.navaids) {
                NavData.Navaid navaid = data.navaid(id);
                if (navaid == null) {
                    continue;
                }
                int currentX = (int) Math.round(this.screenX(navaid.x));
                int currentY = (int) Math.round(this.screenY(navaid.z));
                if (previousX != Integer.MIN_VALUE) {
                    this.line(painter, previousX, previousY, currentX, currentY, ROUTE);
                }
                previousX = currentX;
                previousY = currentY;
            }
        }
        NavData.Airport arrival = data.airport(plan.arrival);
        if (arrival != null) {
            int currentX = (int) Math.round(this.screenX(arrival.x));
            int currentY = (int) Math.round(this.screenY(arrival.z));
            if (previousX != Integer.MIN_VALUE) {
                this.line(painter, previousX, previousY, currentX, currentY, ROUTE);
            }
        }
    }

    private void drawMarkers(Painter painter, RoutePlan plan, NavData data) {
        int drawn = 0;
        for (NavData.Airport airport : data.airports) {
            if (airport == null) {
                continue;
            }
            int sx = (int) Math.round(this.screenX(airport.x));
            int sy = (int) Math.round(this.screenY(airport.z));
            if (!this.inside(sx, sy, 3)) {
                continue;
            }
            boolean onRoute = plan != null
                    && (airport.id != null && (airport.id.equals(plan.departure) || airport.id.equals(plan.arrival)));
            int color = onRoute ? ROUTE : AIRPORT;
            int half = onRoute ? 2 : 1;
            painter.fill(sx - half, sy - half, sx + half + 1, sy + half + 1, color);
            if (++drawn >= MAX_MARKERS) {
                return;
            }
        }
        for (NavData.Navaid navaid : data.navaids) {
            if (navaid == null) {
                continue;
            }
            int sx = (int) Math.round(this.screenX(navaid.x));
            int sy = (int) Math.round(this.screenY(navaid.z));
            if (!this.inside(sx, sy, 3)) {
                continue;
            }
            painter.fill(sx - 1, sy - 1, sx + 2, sy + 2, NAVAID);
            if (++drawn >= MAX_MARKERS) {
                return;
            }
        }
    }

    private void drawPilot(Painter painter, boolean pilot, double pilotX, double pilotZ, int heading) {
        if (!pilot || !Double.isFinite(pilotX) || !Double.isFinite(pilotZ)) {
            return;
        }
        double sx = this.screenX(pilotX);
        double sy = this.screenY(pilotZ);
        if (!this.inside(sx, sy, 6)) {
            return;
        }
        double radians = Math.toRadians(heading);
        double forwardX = Math.sin(radians);
        double forwardZ = -Math.cos(radians);
        double rightX = Math.cos(radians);
        double rightZ = Math.sin(radians);
        int tipX = (int) Math.round(sx + forwardX * 5.0);
        int tipY = (int) Math.round(sy + forwardZ * 5.0);
        int leftX = (int) Math.round(sx - forwardX * 3.0 + rightX * 3.0);
        int leftY = (int) Math.round(sy - forwardZ * 3.0 + rightZ * 3.0);
        int rightCornerX = (int) Math.round(sx - forwardX * 3.0 - rightX * 3.0);
        int rightCornerY = (int) Math.round(sy - forwardZ * 3.0 - rightZ * 3.0);
        this.line(painter, tipX, tipY, leftX, leftY, SHIP);
        this.line(painter, tipX, tipY, rightCornerX, rightCornerY, SHIP);
        this.line(painter, leftX, leftY, rightCornerX, rightCornerY, SHIP);
    }

    private boolean inside(double screenX, double screenY, int margin) {
        int right = this.x + this.size;
        int bottom = this.y + this.size;
        return screenX >= this.x + margin && screenX < right - margin
                && screenY >= this.y + margin && screenY < bottom - margin;
    }

    /** Bresenham line that silently skips pixels outside the map interior. */
    private void line(Painter painter, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int error = dx + dy;
        int right = this.x + this.size;
        int bottom = this.y + this.size;
        int guard = 0;
        while (true) {
            if (x0 > this.x && x0 < right - 1 && y0 > this.y && y0 < bottom - 1) {
                painter.fill(x0, y0, x0 + 1, y0 + 1, color);
            }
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
            if (++guard > 4096) {
                break;
            }
        }
    }
}
