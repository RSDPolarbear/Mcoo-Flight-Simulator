package dev.betterelytra.gui.panel;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import dev.betterelytra.keybind.KeyCombos;

import java.util.function.BooleanSupplier;

/**
 * A keybinding socket on the panel: click, then press the new key.
 */
public class BindSpot extends AbstractWidget {
    private final KeyMapping mapping;
    private final BooleanSupplier listening;
    private final Runnable onClick;

    public BindSpot(int x, int y, int width, int height, KeyMapping mapping, BooleanSupplier listening, Runnable onClick) {
        this(x, y, width, height, mapping, Component.translatable(mapping.getName()), listening, onClick);
    }

    public BindSpot(int x, int y, int width, int height, KeyMapping mapping, Component label,
                    BooleanSupplier listening, Runnable onClick) {
        super(x, y, width, height, label);
        this.mapping = mapping;
        this.listening = listening;
        this.onClick = onClick;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        int background = hovered ? PanelStyle.PLATE_HOVER : PanelStyle.PLATE_DARK;
        graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), background);
        graphics.fill(this.getX(), this.getY(), this.getRight(), this.getY() + 1, PanelStyle.EDGE_LIGHT);
        graphics.fill(this.getX(), this.getBottom() - 1, this.getRight(), this.getBottom(), PanelStyle.EDGE_DARK);

        String label = minecraft.font.plainSubstrByWidth(this.getMessage().getString(), this.getWidth() - 70);
        graphics.text(minecraft.font, label, this.getX() + 4, this.getY() + 4, PanelStyle.TEXT, true);

        Component key = this.listening.getAsBoolean()
                ? Component.literal("PRESS")
                : KeyCombos.display(this.mapping);
        int color = this.listening.getAsBoolean() ? PanelStyle.ACCENT : PanelStyle.TEXT_DIM;
        graphics.text(minecraft.font, key, this.getRight() - 4 - minecraft.font.width(key), this.getY() + 4, color, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.active || !this.visible || event.button() != 0 || !this.isMouseOver(event.x(), event.y())) {
            return false;
        }
        this.playDownSound(Minecraft.getInstance().getSoundManager());
        this.onClick.run();
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
