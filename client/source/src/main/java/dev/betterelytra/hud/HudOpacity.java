package dev.betterelytra.hud;

/**
 * Small scope flag used while FlightAssistant renders its HUD. The FA HUD colors
 * are normally fully opaque; while this flag is active the HUD mixer reduces their
 * alpha without affecting FA's configuration screens or alerts rendered elsewhere.
 */
public final class HudOpacity {
    /** 0x80 = 50% opacity. */
    private static final int HUD_ALPHA = 0x80;
    private static boolean active;

    private HudOpacity() {
    }

    public static void begin() {
        active = true;
    }

    public static void end() {
        active = false;
    }

    public static int apply(int color) {
        if (!active) {
            return color;
        }
        return (color & 0x00FFFFFF) | (HUD_ALPHA << 24);
    }
}
