package dev.betterelytra.gui.panel;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.OreInteractive;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.ControlState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Airbus-style latching pushbutton rendered through HiOre's widget tree (keeps the original
 * panel look while gaining the shared scaling, input, focus and animation pipeline).
 */
public final class PanelSwitch extends OreInteractive {
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;
    private final IText label;
    private final float labelScale;
    private final Rect2f scratch = new Rect2f();

    public PanelSwitch(ComponentContext context, int x, int y, int width, int height, IText label,
                       BooleanSupplier getter, Consumer<Boolean> setter) {
        this(context, x, y, width, height, label, getter, setter, 1f);
    }

    public PanelSwitch(ComponentContext context, int x, int y, int width, int height, IText label,
                       BooleanSupplier getter, Consumer<Boolean> setter, float labelScale) {
        super(context);
        this.getter = getter;
        this.setter = setter;
        this.label = label;
        this.labelScale = labelScale;
        style().position(LayoutStyle.Position.ABSOLUTE).left(x).top(y).width(width).height(height);
    }

    private float width() {
        return bounds().width();
    }

    @Override
    protected void activate() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(PanelSounds.SWITCH, 0.7f));
        setter.accept(!getter.getAsBoolean());
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        super.renderBackground(ctx);
        boolean hovered = state() == ControlState.HOVER || state() == ControlState.PRESSED;
        boolean on = getter.getAsBoolean();
        int x = (int) bounds().x();
        int y = (int) bounds().y();
        int right = (int) bounds().right();
        int bottom = (int) bounds().bottom();
        int height = (int) bounds().height();

        // Recessed metal bezel.
        PanelDraw.rect(ctx, scratch, x, y, right, bottom, 0xFF07090B);
        PanelDraw.rect(ctx, scratch, x + 1, y + 1, right - 1, bottom - 1, 0xFF15191D);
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
        PanelDraw.rect(ctx, scratch, faceLeft, faceTop, faceRight, faceBottom, faceColor);
        if (hovered) {
            PanelDraw.rect(ctx, scratch, faceLeft, faceTop, faceRight, faceTop + 1, 0x66FFFFFF);
            PanelDraw.rect(ctx, scratch, faceLeft, faceBottom - 1, faceRight, faceBottom, 0x55000000);
        }

        // Pressed-in bevel when latched; raised bevel when off.
        int topEdge = on ? 0xFF090B0D : 0xFF4A5259;
        int bottomEdge = on ? 0xFF5A6268 : 0xFF090B0D;
        PanelDraw.rect(ctx, scratch, faceLeft, faceTop, faceRight, faceTop + 1, topEdge);
        PanelDraw.rect(ctx, scratch, faceLeft, faceBottom - 1, faceRight, faceBottom, bottomEdge);
        PanelDraw.rect(ctx, scratch, faceLeft, faceTop, faceLeft + 1, faceBottom, topEdge);
        PanelDraw.rect(ctx, scratch, faceRight - 1, faceTop, faceRight, faceBottom, 0xFF11161A);

        // Integral light bar above the legend.
        int barLeft = faceLeft + 4;
        int barRight = faceRight - 4;
        int barTop = faceTop + 3;
        int barHeight = height >= 30 ? 3 : 2;
        if (barRight > barLeft) {
            PanelDraw.rect(ctx, scratch, barLeft, barTop, barRight, barTop + barHeight,
                    on ? 0xFFFFB74D : 0xFF20262B);
            if (on) {
                PanelDraw.rect(ctx, scratch, barLeft + 1, barTop, barRight - 1, barTop + 1, 0xFFFFE0A3);
                PanelDraw.rect(ctx, scratch, barLeft, barTop, barRight, barTop + barHeight, 0x33FFB74D);
            }
        }

        int textColor = on ? 0xFFFFF1D6 : 0xFFAEB8C0;
        ctx.pushClip(bounds());
        try {
            PanelDraw.textCenteredIn(ctx, context.textMeasurer(), label, x + width() * 0.5f,
                    y, height, textColor, labelScale);
        } finally {
            ctx.popClip();
        }
    }
}
