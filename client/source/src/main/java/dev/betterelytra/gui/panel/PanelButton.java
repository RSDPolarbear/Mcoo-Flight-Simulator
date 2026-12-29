package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.OreInteractive;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ControlState;
import net.minecraft.client.Minecraft;

/**
 * A metal push-button on the panel (used for actions and the red SIMPLE switch back).
 */
public final class PanelButton extends OreInteractive {
    private final IText label;
    private final Runnable onClick;
    private final boolean danger;
    private final Rect2f scratch = new Rect2f();

    public PanelButton(ComponentContext context, int x, int y, int width, int height, IText label,
                       Runnable onClick) {
        this(context, x, y, width, height, label, onClick, false);
    }

    public PanelButton(ComponentContext context, int x, int y, int width, int height, IText label,
                       Runnable onClick, boolean danger) {
        super(context);
        this.label = label;
        this.onClick = onClick;
        this.danger = danger;
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    @Override
    protected void activate() {
        Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(PanelSounds.SWITCH, 0.7f));
        onClick.run();
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        boolean hovered = state() == ControlState.HOVER || state() == ControlState.PRESSED;
        int x = (int) bounds().x();
        int y = (int) bounds().y();
        int right = (int) bounds().right();
        int bottom = (int) bounds().bottom();
        if (danger) {
            PanelDraw.rect(ctx, scratch, x, y, right, bottom, hovered ? 0xFFD84343 : 0xFFB3261E);
            PanelDraw.rect(ctx, scratch, x, y, right, y + 1, 0xFFE57373);
            PanelDraw.rect(ctx, scratch, x, y, x + 1, bottom, 0xFFE57373);
            PanelDraw.rect(ctx, scratch, x, bottom - 1, right, bottom, 0xFF6B1510);
            PanelDraw.rect(ctx, scratch, right - 1, y, right, bottom, 0xFF6B1510);
            PanelDraw.textCentered(ctx, context.textMeasurer(), label, x + bounds().width() * 0.5f,
                    y + (bounds().height() - 12) / 2, 0xFFFFFFFF);
            return;
        }
        PanelDraw.rect(ctx, scratch, x, y, right, bottom, hovered ? PanelStyle.PLATE_HOVER : PanelStyle.PLATE_DARK);
        PanelDraw.rect(ctx, scratch, x, y, right, y + 1, hovered ? PanelStyle.ACCENT : PanelStyle.EDGE_LIGHT);
        PanelDraw.rect(ctx, scratch, x, y, x + 1, bottom, PanelStyle.EDGE_LIGHT);
        PanelDraw.rect(ctx, scratch, x, bottom - 1, right, bottom, PanelStyle.EDGE_DARK);
        PanelDraw.rect(ctx, scratch, right - 1, y, right, bottom, PanelStyle.EDGE_DARK);
        PanelDraw.textCentered(ctx, context.textMeasurer(), label, x + bounds().width() * 0.5f,
                y + (bounds().height() - 12) / 2, hovered ? PanelStyle.ACCENT : PanelStyle.TEXT);
    }
}
