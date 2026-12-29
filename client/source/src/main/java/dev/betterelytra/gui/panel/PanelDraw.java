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

    /**
     * Renderer y (line top) that places the measured ink box at the vertical center of
     * {@code [top, top + height]}. Mirrors HiOre's own textCenterY so the custom aircraft-panel
     * controls line up with the stock HiOre widgets.
     */
    public static float centerY(TextMetrics metrics, float top, float height) {
        int inkHeight = metrics.inkHeight();
        if (inkHeight <= 0) {
            return Math.round(top + (height - metrics.glyphHeight()) * 0.5f);
        }
        float inkTop = top + (height - inkHeight) * 0.5f;
        return Math.round(inkTop) - metrics.inkTop();
    }

    public static float centerY(ITextMeasurer measurer, IText text, float top, float height) {
        return centerY(measurer.measure(text, TypeRole.BODY, 0f), top, height);
    }

    /** Left-aligned text whose measured ink box is vertically centered in the given band. */
    public static void textIn(IRenderContext ctx, ITextMeasurer measurer, IText text, float x,
                              float top, float height, int argb) {
        TextMetrics metrics = measurer.measure(text, TypeRole.BODY, 0f);
        ctx.submitTextArgb(text, x, centerY(metrics, top, height), TypeRole.BODY, argb);
    }

    /** Horizontally centered text whose measured ink box is vertically centered in the band. */
    public static void textCenteredIn(IRenderContext ctx, ITextMeasurer measurer, IText text,
                                      float centerX, float top, float height, int argb) {
        TextMetrics metrics = measurer.measure(text, TypeRole.BODY, 0f);
        ctx.submitTextArgb(text, centerX - metrics.width() * 0.5f,
                centerY(metrics, top, height), TypeRole.BODY, argb);
    }

    /**
     * Same as {@link #textCenteredIn(IRenderContext, ITextMeasurer, IText, float, float, float, int)}
     * but renders the glyphs at {@code scale}. Vanilla Minecraft fonts have one fixed size, so a
     * fractional size has to go through a pose transform; keep it text-only so the button face
     * stays crisp.
     */
    public static void textCenteredIn(IRenderContext ctx, ITextMeasurer measurer, IText text,
                                      float centerX, float top, float height, int argb, float scale) {
        if (scale <= 0f) {
            return;
        }
        if (Math.abs(scale - 1f) < 0.001f) {
            textCenteredIn(ctx, measurer, text, centerX, top, height, argb);
            return;
        }
        TextMetrics metrics = measurer.measure(text, TypeRole.BODY, 0f);
        float scaledInkHeight = metrics.inkHeight() * scale;
        float inkCenter = top + height * 0.5f;
        float lineTop = inkCenter - metrics.inkTop() * scale - scaledInkHeight * 0.5f;
        float left = centerX - metrics.width() * scale * 0.5f;
        ctx.pushTransform(left, lineTop, scale);
        try {
            ctx.submitTextArgb(text, 0f, 0f, TypeRole.BODY, argb);
        } finally {
            ctx.popTransform();
        }
    }
}
