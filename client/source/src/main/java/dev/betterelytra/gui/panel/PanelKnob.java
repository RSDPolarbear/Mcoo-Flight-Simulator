package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.OreInteractive;
import dev.hiore.components.LiteralText;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ControlState;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;

/**
 * A rotary knob: click and drag vertically to change the value. Ported to a HiOre interactive
 * widget so the aircraft-panel look survives while the host handles focus and input capture.
 */
public final class PanelKnob extends OreInteractive {
    private final DoubleSupplier getter;
    private final DoubleConsumer setter;
    private final double min;
    private final double max;
    private final DoubleFunction<String> format;
    private final IText label;
    private final Rect2f scratch = new Rect2f();

    private boolean dragging;
    private double lastY;

    public PanelKnob(ComponentContext context, int x, int y, int width, int height, IText label,
                     double min, double max, DoubleSupplier getter, DoubleConsumer setter,
                     DoubleFunction<String> format) {
        super(context);
        this.getter = getter;
        this.setter = setter;
        this.min = min;
        this.max = max;
        this.format = format;
        this.label = label;
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    private double normalized() {
        double value = getter.getAsDouble();
        return max == min ? 0.0 : (value - min) / (max - min);
    }

    @Override
    public boolean pointerDown(float x, float y) {
        if (!isEnabled() || !contains(x, y)) {
            return false;
        }
        dragging = true;
        lastY = y;
        return true;
    }

    @Override
    public boolean pointerMove(float x, float y) {
        if (!dragging) {
            return false;
        }
        double delta = lastY - y;
        lastY = y;
        double step = (max - min) / 100.0;
        double next = Math.max(min, Math.min(max, getter.getAsDouble() + delta * step));
        setter.accept(next);
        return true;
    }

    @Override
    public boolean pointerUp(float x, float y) {
        if (!dragging) {
            return false;
        }
        dragging = false;
        return true;
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        boolean hovered = state() == ControlState.HOVER || state() == ControlState.PRESSED || dragging;
        int x = (int) bounds().x();
        int y = (int) bounds().y();
        int width = (int) bounds().width();
        int height = (int) bounds().height();

        if (hovered) {
            PanelDraw.rect(ctx, scratch, x, y, x + width, y + height, 0x14FFFFFF);
        }
        PanelDraw.textCenteredIn(ctx, context.textMeasurer(), label, x + width * 0.5f,
                y, 10, PanelStyle.TEXT);

        int centerX = x + width / 2;
        boolean large = height >= 42;
        int radius = Math.max(5, Math.min(width / 2 - 3, large ? 10 : 7));
        int centerY = y + (large ? 20 : 18);

        for (int dy = -radius - 1; dy < radius + 1; dy++) {
            int half = (int) Math.sqrt((radius + 1) * (radius + 1) - dy * dy);
            PanelDraw.rect(ctx, scratch, centerX - half, centerY + dy, centerX + half, centerY + dy + 1,
                    hovered ? PanelStyle.ACCENT : 0xFF121619);
        }
        for (int dy = -radius; dy < radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            PanelDraw.rect(ctx, scratch, centerX - half, centerY + dy, centerX + half, centerY + dy + 1,
                    0xFF3A424A);
        }
        for (int dy = -radius; dy < 0; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            PanelDraw.rect(ctx, scratch, centerX - half, centerY + dy, centerX + half, centerY + dy + 1,
                    0xFF4A545E);
        }
        PanelDraw.rect(ctx, scratch, centerX - 2, centerY - 2, centerX + 2, centerY + 2, 0xFF1B2025);

        double t = Math.max(0.0, Math.min(1.0, normalized()));
        double angle = Math.toRadians(-225.0 + 270.0 * t);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (int i = 3; i <= Math.max(4, radius - 2); i++) {
            int px = centerX + (int) Math.round(cos * i);
            int py = centerY + (int) Math.round(sin * i);
            PanelDraw.rect(ctx, scratch, px - 1, py - 1, px + 2, py + 2, 0xFFE8EEF3);
        }

        String text = format.apply(getter.getAsDouble());
        PanelDraw.textCenteredIn(ctx, context.textMeasurer(), new LiteralText(text), centerX,
                y + height - 12, 12, PanelStyle.TEXT_DIM);
    }
}
