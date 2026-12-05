package dev.betterelytra.gui.panel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Airbus-style latching pushbutton: the label is printed on the button face and an
 * integral amber light bar shows the latched state. Press once = on/lit, press again
 * = off/dark.
 */
public class PanelSwitch extends AbstractWidget {
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;

    public PanelSwitch(int x, int y, int width, int height, Component label, BooleanSupplier getter, Consumer<Boolean> setter) {
        super(x, y, width, height, label);
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        boolean on = this.getter.getAsBoolean();
        int x = this.getX();
        int y = this.getY();
        int right = this.getRight();
        int bottom = this.getBottom();
        int height = this.getHeight();

        // Recessed metal bezel.
        graphics.fill(x, y, right, bottom, 0xFF07090B);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF15191D);
        int faceLeft = x + 2;
        int faceTop = y + 2;
        int faceRight = right - 2;
        int faceBottom = bottom - 2;

        int faceColor;
        if (on) {
            faceColor = hovered ? 0xFF6C5428 : 0xFF5A4522;
        } else {
            faceColor = hovered ? 0xFF323A41 : 0xFF262C31;
        }
        graphics.fill(faceLeft, faceTop, faceRight, faceBottom, faceColor);
        if (hovered) {
            graphics.fill(faceLeft, faceTop, faceRight, faceTop + 1, 0x66FFFFFF);
            graphics.fill(faceLeft, faceBottom - 1, faceRight, faceBottom, 0x55000000);
        }

        // Pressed-in bevel when latched; raised bevel when off.
        int topEdge = on ? 0xFF090B0D : 0xFF4A5259;
        int bottomEdge = on ? 0xFF5A6268 : 0xFF090B0D;
        graphics.fill(faceLeft, faceTop, faceRight, faceTop + 1, topEdge);
        graphics.fill(faceLeft, faceBottom - 1, faceRight, faceBottom, bottomEdge);
        graphics.fill(faceLeft, faceTop, faceLeft + 1, faceBottom, topEdge);
        graphics.fill(faceRight - 1, faceTop, faceRight, faceBottom, 0xFF11161A);

        // Integral light bar above the legend.
        int barLeft = faceLeft + 4;
        int barRight = faceRight - 4;
        int barTop = faceTop + 3;
        int barHeight = height >= 30 ? 3 : 2;
        if (barRight > barLeft) {
            graphics.fill(barLeft, barTop, barRight, barTop + barHeight, on ? 0xFFFFB74D : 0xFF20262B);
            if (on) {
                graphics.fill(barLeft + 1, barTop, barRight - 1, barTop + 1, 0xFFFFE0A3);
                graphics.fill(barLeft, barTop, barRight, barTop + barHeight, 0x33FFB74D);
            }
        }

        var font = Minecraft.getInstance().font;
        String text = font.plainSubstrByWidth(this.getMessage().getString(), Math.max(8, this.getWidth() - 10));
        int textY = y + (height - 8) / 2 + (height >= 30 ? 2 : 1);
        int textColor = on ? 0xFFFFF1D6 : 0xFFAEB8C0;
        PanelStyle.textCentered(graphics, font, text, x + width() / 2, textY, textColor);
    }

    private int width() {
        return this.getWidth();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.active || !this.visible || event.button() != 0 || !this.isMouseOver(event.x(), event.y())) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PanelSounds.SWITCH, 0.7f));
        this.setter.accept(!this.getter.getAsBoolean());
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
