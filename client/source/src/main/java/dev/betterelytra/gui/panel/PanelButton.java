package dev.betterelytra.gui.panel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * A metal push-button on the panel (used for actions such as opening FlightAssistant's own screens).
 */
public class PanelButton extends AbstractWidget {
    private final Runnable onClick;

    public PanelButton(int x, int y, int width, int height, Component label, Runnable onClick) {
        super(x, y, width, height, label);
        this.onClick = onClick;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(),
                hovered ? PanelStyle.PLATE_HOVER : PanelStyle.PLATE_DARK);
        graphics.fill(this.getX(), this.getY(), this.getRight(), this.getY() + 1,
                hovered ? PanelStyle.ACCENT : PanelStyle.EDGE_LIGHT);
        graphics.fill(this.getX(), this.getY(), this.getX() + 1, this.getBottom(), PanelStyle.EDGE_LIGHT);
        graphics.fill(this.getX(), this.getBottom() - 1, this.getRight(), this.getBottom(), PanelStyle.EDGE_DARK);
        graphics.fill(this.getRight() - 1, this.getY(), this.getRight(), this.getBottom(), PanelStyle.EDGE_DARK);

        PanelStyle.textCentered(graphics, minecraft.font, this.getMessage(),
                this.getX() + this.getWidth() / 2, this.getY() + (this.getHeight() - 8) / 2,
                hovered ? PanelStyle.ACCENT : PanelStyle.TEXT);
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
