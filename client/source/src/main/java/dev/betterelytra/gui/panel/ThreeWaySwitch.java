package dev.betterelytra.gui.panel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * A three-position panel switch (e.g. thrust: SPEED / PROFILE / FLIGHT PLAN). Click cycles.
 */
public class ThreeWaySwitch extends AbstractWidget {
    private final Component[] options;
    private final IntSupplier getter;
    private final IntConsumer setter;

    public ThreeWaySwitch(int x, int y, int width, int height, Component label,
                          Component[] options, IntSupplier getter, IntConsumer setter) {
        super(x, y, width, height, label);
        this.options = options;
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        if (hovered) {
            graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), 0x14FFFFFF);
        }
        PanelStyle.textCentered(graphics, minecraft.font, this.getMessage(),
                this.getX() + this.getWidth() / 2, this.getY() + 1, PanelStyle.TEXT);

        int left = this.getX() + 3;
        int right = this.getRight() - 3;
        int top = this.getY() + 10;
        int bottom = this.getY() + 21;
        int segment = (right - left) / 3;

        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF1A1E22);
        graphics.fill(left - 1, top - 1, right + 1, top, PanelStyle.EDGE_LIGHT);
        graphics.fill(left - 1, bottom, right + 1, bottom + 1, PanelStyle.EDGE_DARK);
        for (int i = 0; i < 3; i++) {
            int x1 = left + i * segment;
            graphics.fill(x1, top, x1 + segment - 1, bottom, 0xFF0A0C0E);
            graphics.fill(x1 + segment - 1, top, x1 + segment, bottom, 0xFF2A3036);
        }

        int selected = Math.max(0, Math.min(2, this.getter.getAsInt()));
        int center = left + selected * segment + segment / 2;
        graphics.fill(center - 4, top + 1, center + 4, bottom - 1, PanelStyle.ON);
        graphics.fill(center - 4, top + 1, center + 4, top + 2, 0xFFFFE0A3);

        for (int i = 0; i < 3; i++) {
            int labelCenter = left + i * segment + segment / 2;
            int color = i == selected ? PanelStyle.ACCENT : PanelStyle.TEXT_DIM;
            PanelStyle.textCentered(graphics, minecraft.font, this.options[i], labelCenter,
                    bottom + 1, color);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.active || !this.visible || event.button() != 0 || !this.isMouseOver(event.x(), event.y())) {
            return false;
        }
        this.playDownSound(Minecraft.getInstance().getSoundManager());
        this.setter.accept((this.getter.getAsInt() + 1) % 3);
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
