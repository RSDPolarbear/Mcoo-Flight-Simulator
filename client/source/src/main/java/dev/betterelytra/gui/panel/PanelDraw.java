package dev.betterelytra.gui.panel;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.ITextMeasurer;
import dev.hiore.components.platform.TextMetrics;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.TypeRole;

/**
 * Small HiOre-native drawing helpers for the aircraft-panel style. Coordinates stay in the
 * panel's 640x360 design space; the HiOre host scales the whole scene to the window.
 */
public final class PanelDraw {
    private PanelDraw() {
    }

    public static void fill(IRenderContext ctx, Rect2f scratch, float x, float y, float width, float height,
                            int argb) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        scratch.set(x, y, width, height);
        ctx.submitPixelRect(scratch, argb);
    }

    public static void rect(IRenderContext ctx, Rect2f scratch, float x1, float y1, float x2, float y2,
                            int argb) {
        fill(ctx, scratch, x1, y1, x2 - x1, y2 - y1, argb);
    }

    public static int textWidth(ITextMeasurer measurer, IText text, TypeRole role, float maxWidth) {
        TextMetrics metrics = measurer.measure(text, role, maxWidth);
        return metrics.width();
    }

    public static void text(IRenderContext ctx, IText text, float x, float y, int argb) {
        ctx.submitTextArgb(text, x, y, TypeRole.BODY, argb);
    }

    public static void textCentered(IRenderContext ctx, ITextMeasurer measurer, IText text,
                                    float centerX, float y, int argb) {
        int width = textWidth(measurer, text, TypeRole.BODY, 0f);
        ctx.submitTextArgb(text, centerX - width * 0.5f, y, TypeRole.BODY, argb);
    }
}
