package dev.betterelytra.gui;

import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.gui.panel.PanelDraw;
import dev.betterelytra.integration.PilotView;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreInteractive;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.ITextMeasurer;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.TypeRole;

/**
 * HiOre widget wrapper for the hardcore panel's mini route map. The map's geometric and drawing
 * code stays in {@link MiniRouteMap}; this class supplies a HiOre painter and drag input.
 */
final class PanelRouteMap extends OreInteractive {
    private final MiniRouteMap map = new MiniRouteMap();
    private final HiOrePainter painter = new HiOrePainter();

    PanelRouteMap(ComponentContext context, int x, int y, int size) {
        super(context);
        this.map.setBounds(x, y, size);
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(size).height(size);
    }

    @Override
    public boolean pointerDown(float x, float y) {
        if (!contains(x, y)) {
            return false;
        }
        this.map.beginDrag(x, y);
        return true;
    }

    @Override
    public boolean pointerMove(float x, float y) {
        if (!this.map.isDragging()) {
            return false;
        }
        this.map.dragTo(x, y);
        return true;
    }

    @Override
    public boolean pointerUp(float x, float y) {
        this.map.endDrag();
        return true;
    }

    void invalidate() {
        this.map.invalidate();
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        // MiniRouteMap paints itself in absolute design coordinates. Its constructor bounds are
        // content-local, so re-sync them to the laid-out widget every frame; this includes the
        // scroll pane's top offset and keeps the map glued to its card while scrolling.
        this.map.setBounds(Math.round(bounds().x()), Math.round(bounds().y()),
                Math.round(bounds().width()));
        RoutePlan plan = PlanManager.current();
        NavData data = NavDataStore.data();
        boolean pilot = PilotView.available();
        this.painter.bind(ctx);
        this.map.render(this.painter, plan, data, pilot,
                pilot ? PilotView.x() : 0.0,
                pilot ? PilotView.z() : 0.0,
                pilot ? PilotView.heading() : 0);
    }

    private final class HiOrePainter implements MiniRouteMap.Painter {
        private IRenderContext ctx;
        private final Rect2f scratch = new Rect2f();

        void bind(IRenderContext ctx) {
            this.ctx = ctx;
        }

        @Override
        public void fill(int x1, int y1, int x2, int y2, int argb) {
            PanelDraw.rect(this.ctx, this.scratch, x1, y1, x2, y2, argb);
        }

        @Override
        public int textWidth(String text) {
            return context.textMeasurer().measure(new LiteralText(text), TypeRole.BODY, 0f).width();
        }

        @Override
        public void text(String text, int x, int y, int argb) {
            PanelDraw.text(this.ctx, new LiteralText(text), x, y, argb);
        }

        @Override
        public void centeredText(String text, int centerX, int y, int argb) {
            ITextMeasurer measurer = context.textMeasurer();
            PanelDraw.textCentered(this.ctx, measurer, new LiteralText(text), centerX, y, argb);
        }

        @Override
        public void centeredTextIn(String text, int centerX, int top, int height, int argb) {
            PanelDraw.textCenteredIn(this.ctx, context.textMeasurer(), new LiteralText(text),
                    centerX, top, height, argb);
        }
    }
}
