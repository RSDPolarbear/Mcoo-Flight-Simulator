package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreWidget;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;

import java.util.function.Supplier;

/** Transient toast / key-capture hint drawn above the panel without taking pointer hits. */
public final class PanelOverlay extends OreWidget {
    private final Supplier<String> message;
    private final Supplier<String> hint;
    private final Rect2f scratch = new Rect2f();

    public PanelOverlay(ComponentContext context, int width, int height, Supplier<String> message,
                        Supplier<String> hint) {
        super(context);
        this.message = message;
        this.hint = hint;
        style().position(LayoutStyle.Position.ABSOLUTE).left(0).top(0).width(width).height(height);
    }

    @Override
    public OreWidget hitTest(float x, float y) {
        return null;
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        String text = this.message.get();
        if (text != null && !text.isEmpty()) {
            int width = (int) bounds().width();
            int textWidth = PanelDraw.textWidth(context.textMeasurer(), new LiteralText(text),
                    dev.hiore.theme.TypeRole.BODY, 0f) + 16;
            int x = width / 2 - textWidth / 2;
            int y = (int) bounds().height() - 18;
            PanelDraw.rect(ctx, scratch, x, y - 2, x + textWidth, y + 12, 0xDD11161C);
            PanelDraw.textCenteredIn(ctx, context.textMeasurer(), new LiteralText(text),
                    width * 0.5f, y - 2, 14, PanelStyle.ACCENT);
        }
        String hintText = this.hint.get();
        if (hintText != null && !hintText.isEmpty()) {
            int width = (int) bounds().width();
            PanelDraw.textCenteredIn(ctx, context.textMeasurer(), new LiteralText(hintText),
                    width * 0.5f, (int) bounds().height() - 18, 14, PanelStyle.ACCENT);
        }
    }
}
