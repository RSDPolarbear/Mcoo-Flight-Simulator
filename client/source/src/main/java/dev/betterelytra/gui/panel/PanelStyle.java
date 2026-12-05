package dev.betterelytra.gui.panel;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Palette and small drawing helpers for the aircraft-panel style UI.
 */
public final class PanelStyle {
    public static final int BG = 0xFF101316;
    public static final int PLATE = 0xFF23282D;
    public static final int PLATE_DARK = 0xFF1A1E22;
    public static final int PLATE_HOVER = 0xFF2C3238;
    public static final int EDGE_LIGHT = 0xFF3B4249;
    public static final int EDGE_DARK = 0xFF07090B;
    public static final int TEXT = 0xFFC9D3DB;
    public static final int TEXT_DIM = 0xFF7C8892;
    public static final int TEXT_TITLE = 0xFFE3E9EE;
    public static final int ACCENT = 0xFFFFB74D;
    public static final int ON = 0xFFFFB74D;
    public static final int OFF = 0xFF4A5259;
    public static final int LED_ON = 0xFF6BE07A;
    public static final int LED_OFF = 0xFF4A2A2A;

    private PanelStyle() {
    }

    public static void plate(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PLATE);
        graphics.fill(x, y, x + width, y + 1, EDGE_LIGHT);
        graphics.fill(x, y + height - 1, x + width, y + height, EDGE_DARK);
        graphics.fill(x, y, x + 1, y + height, EDGE_LIGHT);
        graphics.fill(x + width - 1, y, x + width, y + height, EDGE_DARK);
    }

    public static void screw(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 3, y + 3, 0xFF0B0D0F);
        graphics.fill(x + 1, y + 1, x + 3, y + 2, 0xFF4A5259);
    }

    public static void textCentered(GuiGraphicsExtractor graphics, Font font, Component text, int centerX, int y, int color) {
        graphics.text(font, text, centerX - font.width(text) / 2, y, color, true);
    }

    public static void textCentered(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int y, int color) {
        graphics.text(font, text, centerX - font.width(text) / 2, y, color, true);
    }
}
