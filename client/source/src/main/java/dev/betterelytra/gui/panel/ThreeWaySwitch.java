package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.LiteralText;
import dev.hiore.components.OreInteractive;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ControlState;
import net.minecraft.client.Minecraft;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * A three-position panel switch (e.g. thrust: SPEED / PROFILE / FLIGHT PLAN). Click cycles.
 */
public final class ThreeWaySwitch extends OreInteractive {
    private final String[] options;
    private final IntSupplier getter;
    private final IntConsumer setter;
    private final IText label;
    private final Rect2f scratch = new Rect2f();

    public ThreeWaySwitch(ComponentContext context, int x, int y, int width, int height, IText label,
                          String[] options, IntSupplier getter, IntConsumer setter) {
        super(context);
        this.options = options;
        this.getter = getter;
        this.setter = setter;
        this.label = label;
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    @Override
    protected void activate() {
        Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(PanelSounds.SWITCH, 0.7f));
        setter.accept((getter.getAsInt() + 1) % 3);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        boolean hovered = state() == ControlState.HOVER || state() == ControlState.PRESSED;
        int x = (int) bounds().x();
        int y = (int) bounds().y();
        int width = (int) bounds().width();
        int right = (int) bounds().right();
        if (hovered) {
            PanelDraw.rect(ctx, scratch, x, y, right, (int) bounds().bottom(), 0x14FFFFFF);
        }
        PanelDraw.textCenteredIn(ctx, context.textMeasurer(), label, x + width * 0.5f,
                y, 10, PanelStyle.TEXT);

        int left = x + 3;
        int segmentRight = right - 3;
        int top = y + 10;
        int bottom = y + 21;
        int segment = (segmentRight - left) / 3;

        PanelDraw.rect(ctx, scratch, left - 1, top - 1, segmentRight + 1, bottom + 1, 0xFF1A1E22);
        PanelDraw.rect(ctx, scratch, left - 1, top - 1, segmentRight + 1, top, PanelStyle.EDGE_LIGHT);
        PanelDraw.rect(ctx, scratch, left - 1, bottom, segmentRight + 1, bottom + 1, PanelStyle.EDGE_DARK);
        for (int i = 0; i < 3; i++) {
            int x1 = left + i * segment;
            PanelDraw.rect(ctx, scratch, x1, top, x1 + segment - 1, bottom, 0xFF0A0C0E);
            PanelDraw.rect(ctx, scratch, x1 + segment - 1, top, x1 + segment, bottom, 0xFF2A3036);
        }

        int selected = Math.max(0, Math.min(2, getter.getAsInt()));
        int center = left + selected * segment + segment / 2;
        PanelDraw.rect(ctx, scratch, center - 4, top + 1, center + 4, bottom - 1, PanelStyle.ON);
        PanelDraw.rect(ctx, scratch, center - 4, top + 1, center + 4, top + 2, 0xFFFFE0A3);

        for (int i = 0; i < 3; i++) {
            int labelCenter = left + i * segment + segment / 2;
            int color = i == selected ? PanelStyle.ACCENT : PanelStyle.TEXT_DIM;
            PanelDraw.textCenteredIn(ctx, context.textMeasurer(), new LiteralText(options[i]),
                    labelCenter, bottom + 1, (int) bounds().bottom() - (bottom + 1), color);
        }
    }
}
