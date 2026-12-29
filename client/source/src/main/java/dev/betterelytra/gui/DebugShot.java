package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/**
 * Hidden test hook: {@code -Dbetterelytra.debugShot=<simple|fa|hardcore>} takes one full-frame
 * screenshot shortly after that debug screen opens. Used by the UI test scripts only.
 */
public final class DebugShot {
    private static int ticks;
    private static boolean taken;

    private DebugShot() {
    }

    public static void maybeTake(String screen) {
        String target = System.getProperty("betterelytra.debugShot");
        if (target == null || !target.equals(screen) || taken) {
            return;
        }
        if (++ticks < 100) {
            return;
        }
        taken = true;
        Minecraft minecraft = Minecraft.getInstance();
        String name = "mcoo-ui-" + screen;
        Screenshot.grab(minecraft.gameDirectory, name, minecraft.gameRenderer.mainRenderTarget(), 1,
                component -> BetterElytraFlight.LOGGER.info("debug screenshot {}: {}", name,
                        component.getString()));
    }
}
