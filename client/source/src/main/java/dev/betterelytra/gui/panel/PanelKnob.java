package dev.betterelytra.gui.panel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;

/**
 * A rotary knob: click and drag vertically to change the value.
 */
public class PanelKnob extends AbstractWidget {
    private final DoubleSupplier getter;
    private final DoubleConsumer setter;
    private final double min;
    private final double max;
    private final DoubleFunction<String> format;

    private boolean dragging;
    private double lastY;
    private static PanelKnob activeDrag;

    public static PanelKnob activeDrag() {
        return activeDrag;
    }

    public PanelKnob(int x, int y, int width, int height, Component label,
                     double min, double max, DoubleSupplier getter, DoubleConsumer setter) {
        this(x, y, width, height, label, min, max, getter, setter, value -> String.format("%.2f", value));
    }

    public PanelKnob(int x, int y, int width, int height, Component label,
                     double min, double max, DoubleSupplier getter, DoubleConsumer setter,
                     DoubleFunction<String> format) {
        super(x, y, width, height, label);
        this.min = min;
        this.max = max;
        this.getter = getter;
        this.setter = setter;
        this.format = format;
    }

    private double normalized() {
        double value = this.getter.getAsDouble();
        return this.max == this.min ? 0.0 : (value - this.min) / (this.max - this.min);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        if (hovered || this.dragging) {
            graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), 0x14FFFFFF);
        }

        PanelStyle.textCentered(graphics, minecraft.font, this.getMessage(),
                this.getX() + this.getWidth() / 2, this.getY() + 2, PanelStyle.TEXT);

        int centerX = this.getX() + this.getWidth() / 2;
        boolean large = this.getHeight() >= 42;
        int radius = Math.max(5, Math.min(this.getWidth() / 2 - 3, large ? 10 : 7));
        int centerY = this.getY() + (large ? 20 : 18);
        boolean highlighted = hovered || this.dragging;

        for (int dy = -radius - 1; dy < radius + 1; dy++) {
            int half = (int) Math.sqrt((radius + 1) * (radius + 1) - dy * dy);
            graphics.fill(centerX - half, centerY + dy, centerX + half, centerY + dy + 1,
                    highlighted ? PanelStyle.ACCENT : 0xFF121619);
        }
        for (int dy = -radius; dy < radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            graphics.fill(centerX - half, centerY + dy, centerX + half, centerY + dy + 1, 0xFF3A424A);
        }
        for (int dy = -radius; dy < 0; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            graphics.fill(centerX - half, centerY + dy, centerX + half, centerY + dy + 1, 0xFF4A545E);
        }
        graphics.fill(centerX - 2, centerY - 2, centerX + 2, centerY + 2, 0xFF1B2025);

        double t = Math.max(0.0, Math.min(1.0, this.normalized()));
        double angle = Math.toRadians(-225.0 + 270.0 * t);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (int i = 3; i <= Math.max(4, radius - 2); i++) {
            int px = centerX + (int) Math.round(cos * i);
            int py = centerY + (int) Math.round(sin * i);
            graphics.fill(px - 1, py - 1, px + 2, py + 2, 0xFFE8EEF3);
        }

        String text = this.format.apply(this.getter.getAsDouble());
        PanelStyle.textCentered(graphics, minecraft.font, text, centerX, this.getY() + this.getHeight() - 9, PanelStyle.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.active || !this.visible || event.button() != 0 || !this.isMouseOver(event.x(), event.y())) {
            return false;
        }
        this.dragging = true;
        this.lastY = event.y();
        activeDrag = this;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!this.dragging) {
            return false;
        }
        this.dragTo(event.y());
        return true;
    }

    public void dragTo(double mouseY) {
        double delta = this.lastY - mouseY;
        this.lastY = mouseY;
        double step = (this.max - this.min) / 100.0;
        double next = Math.max(this.min, Math.min(this.max, this.getter.getAsDouble() + delta * step));
        this.setter.accept(next);
    }

    public void stopDrag() {
        this.dragging = false;
        if (activeDrag == this) {
            activeDrag = null;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.stopDrag();
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
