package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.OreWidget;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;

/**
 * Non-interactive background plate for the hardcore panel; keeps the original metal-card look
 * (bevel, header strip, screws, faint scan lines) while living inside the HiOre scene tree.
 */
public final class PanelCard extends OreWidget {
    private final IText title;
    private final Rect2f scratch = new Rect2f();

    public PanelCard(ComponentContext context, int x, int y, int width, int height, IText title) {
        super(context);
        this.title = title;
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        int x = (int) bounds().x();
        int y = (int) bounds().y();
        int right = (int) bounds().right();
        int bottom = (int) bounds().bottom();

        PanelDraw.rect(ctx, scratch, x, y, right, bottom, PanelStyle.PLATE);
        PanelDraw.rect(ctx, scratch, x, y, right, y + 1, PanelStyle.EDGE_LIGHT);
        PanelDraw.rect(ctx, scratch, x, bottom - 1, right, bottom, PanelStyle.EDGE_DARK);
        PanelDraw.rect(ctx, scratch, x, y, x + 1, bottom, PanelStyle.EDGE_LIGHT);
        PanelDraw.rect(ctx, scratch, right - 1, y, right, bottom, PanelStyle.EDGE_DARK);

        PanelDraw.rect(ctx, scratch, x + 1, y + 1, right - 1, y + 11, PanelStyle.PLATE_DARK);
        PanelDraw.rect(ctx, scratch, x + 1, y + 11, right - 1, y + 12, PanelStyle.EDGE_DARK);
        for (int lineY = y + 14; lineY < bottom - 2; lineY += 4) {
            PanelDraw.rect(ctx, scratch, x + 2, lineY, right - 2, lineY + 1, 0x06FFFFFF);
        }
        screw(ctx, x + 2, y + 2);
        screw(ctx, right - 5, y + 2);
        screw(ctx, x + 2, bottom - 5);
        screw(ctx, right - 5, bottom - 5);
        PanelDraw.textIn(ctx, context.textMeasurer(), title, x + 7, y + 1, 10,
                PanelStyle.TEXT_TITLE);
    }

    private void screw(IRenderContext ctx, int x, int y) {
        PanelDraw.rect(ctx, scratch, x, y, x + 3, y + 3, 0xFF0B0D0F);
        PanelDraw.rect(ctx, scratch, x + 1, y + 1, x + 3, y + 2, 0xFF4A5259);
    }
}
