package dev.betterelytra.gui.panel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;

/**
 * Dark panel-style numeric input field.
 */
public class PanelTextField extends EditBox {
    private final DoubleConsumer onChange;
    private final boolean integerOnly;

    public PanelTextField(int x, int y, int width, int height, double initial, boolean integerOnly,
                          DoubleConsumer onChange) {
        super(Minecraft.getInstance().font, x, y, width, height, Component.empty());
        this.onChange = onChange;
        this.integerOnly = integerOnly;
        this.setBordered(false);
        this.setTextColor(0xFFE8EEF3);
        this.setMaxLength(8);
        this.setValue(this.format(initial));
        this.setResponder(this::onText);
    }

    private String format(double value) {
        if (this.integerOnly) {
            return Integer.toString((int) Math.round(value));
        }
        if (value == Math.rint(value)) {
            return Integer.toString((int) value);
        }
        return String.format("%.1f", value);
    }

    private void onText(String text) {
        if (text == null || text.isEmpty() || "-".equals(text) || ".".equals(text) || "-.".equals(text)) {
            return;
        }
        try {
            double value = Double.parseDouble(text);
            this.onChange.accept(this.integerOnly ? Math.round(value) : value);
        } catch (NumberFormatException ignored) {
            // Keep the previous value while the player is typing.
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        if (handled) {
            this.setCursorPosition(0);
            this.setHighlightPos(this.getValue().length());
        }
        return handled;
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int edge = this.isFocused() ? PanelStyle.ACCENT : PanelStyle.EDGE_DARK;
        graphics.fill(this.getX() - 2, this.getY() - 2, this.getRight() + 2, this.getBottom() + 2, 0xFF07090B);
        graphics.fill(this.getX() - 1, this.getY() - 1, this.getRight() + 1, this.getBottom() + 1, 0xFF1B2025);
        graphics.fill(this.getX() - 1, this.getY() - 1, this.getRight() + 1, this.getY(), edge);
        graphics.fill(this.getX() - 1, this.getBottom(), this.getRight() + 1, this.getBottom() + 1, edge);
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
    }
}
