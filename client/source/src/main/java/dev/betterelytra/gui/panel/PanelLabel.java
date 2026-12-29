package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.OreWidget;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;

/** Non-interactive text label drawn with the panel's own palette. */
public final class PanelLabel extends OreWidget {
    private final IText text;
    private final int color;
    private final Rect2f scratch = new Rect2f();

    public PanelLabel(ComponentContext context, int x, int y, int width, int height, IText text, int color) {
        super(context);
        this.text = text;
        this.color = color;
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        ctx.pushClip(bounds());
        try {
            PanelDraw.textIn(ctx, context.textMeasurer(), text, bounds().x(), bounds().y(),
                    bounds().height(), color);
        } finally {
            ctx.popClip();
        }
    }
}
