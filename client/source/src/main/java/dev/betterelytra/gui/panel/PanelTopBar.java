package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreWidget;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;

/**
 * Static top bar of the hardcore panel. The hamburger and SIMPLE controls are separate interactive
 * HiOre widgets layered above it.
 */
public final class PanelTopBar extends OreWidget {
    private static final LiteralText TITLE = new LiteralText("FLIGHT PANEL");
    private static final LiteralText SUBTITLE = new LiteralText("Mcoo Flight Simulator");
    private final Rect2f scratch = new Rect2f();

    public PanelTopBar(ComponentContext context, int width, int height) {
        super(context);
        style().position(LayoutStyle.Position.ABSOLUTE).left(0).top(0).width(width).height(height);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        int width = (int) bounds().width();
        int height = (int) bounds().height();
        PanelDraw.rect(ctx, scratch, 0, 0, width, height, 0xFF0B0E11);
        PanelDraw.rect(ctx, scratch, 0, height - 1, width, height, PanelStyle.EDGE_LIGHT);
        PanelDraw.textCenteredIn(ctx, context.textMeasurer(), TITLE, width * 0.5f, 1, 11,
                PanelStyle.TEXT_TITLE);
        PanelDraw.textCenteredIn(ctx, context.textMeasurer(), SUBTITLE, width * 0.5f, 13, 11,
                PanelStyle.TEXT_DIM);
    }
}
