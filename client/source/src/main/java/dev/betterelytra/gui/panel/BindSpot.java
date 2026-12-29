package dev.betterelytra.gui.panel;

import dev.betterelytra.keybind.KeyCombos;
import dev.hiore.components.ComponentContext;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreInteractive;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ControlState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * A keybinding socket on the panel: click, then press the new key.
 */
public final class BindSpot extends OreInteractive {
    private final KeyMapping mapping;
    private final IText label;
    private final Rect2f scratch = new Rect2f();
    private final Rect2f clipScratch = new Rect2f();
    private boolean listening;
    private String keyDisplay;

    public BindSpot(ComponentContext context, int x, int y, int width, int height, KeyMapping mapping,
                    IText label) {
        super(context);
        this.mapping = mapping;
        this.label = label;
        this.keyDisplay = KeyCombos.display(mapping).getString();
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    @Override
    protected void activate() {
        listening = true;
        keyDisplay = "PRESS";
    }

    public boolean isListening() {
        return listening;
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        if (!listening) {
            return super.keyPressed(key, modifiers);
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            listening = false;
            keyDisplay = KeyCombos.display(mapping).getString();
            return true;
        }
        listening = false;
        KeyCombos.bind(mapping, List.of(key), Minecraft.getInstance());
        keyDisplay = KeyCombos.display(mapping).getString();
        return true;
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        boolean hovered = state() == ControlState.HOVER || state() == ControlState.PRESSED;
        int x = (int) bounds().x();
        int y = (int) bounds().y();
        int right = (int) bounds().right();
        int bottom = (int) bounds().bottom();
        int width = (int) bounds().width();
        PanelDraw.rect(ctx, scratch, x, y, right, bottom,
                hovered ? PanelStyle.PLATE_HOVER : PanelStyle.PLATE_DARK);
        PanelDraw.rect(ctx, scratch, x, y, right, y + 1, PanelStyle.EDGE_LIGHT);
        PanelDraw.rect(ctx, scratch, x, bottom - 1, right, bottom, PanelStyle.EDGE_DARK);

        int keyWidth = PanelDraw.textWidth(context.textMeasurer(), new LiteralText(keyDisplay),
                dev.hiore.theme.TypeRole.BODY, 0f);
        int keyX = right - 4 - keyWidth;
        ctx.pushClip(clipScratch.set(x + 2, y + 1, Math.max(1, keyX - x - 4),
                Math.max(1, (int) bounds().height() - 2)));
        try {
            PanelDraw.textIn(ctx, context.textMeasurer(), label, x + 4, y, bounds().height(),
                    PanelStyle.TEXT);
        } finally {
            ctx.popClip();
        }
        PanelDraw.textIn(ctx, context.textMeasurer(), new LiteralText(keyDisplay), keyX,
                y, bounds().height(),
                listening ? PanelStyle.ACCENT : PanelStyle.TEXT_DIM);
    }
}
