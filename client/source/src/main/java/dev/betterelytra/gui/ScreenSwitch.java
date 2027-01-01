package dev.betterelytra.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Screen switching helper for this mod.
 *
 * <p>{@link Minecraft#setScreenAndShow(Screen)} forces an immediate
 * {@code renderFrame(false)}. In 26.2 that skips world extraction, so screens with a
 * transparent window background expose one black frame behind their UI. Scheduling the switch
 * through {@link net.minecraft.client.gui.Gui#setScreen(Screen)} lets the next normal frame
 * render the world and the screen together.</p>
 */
public final class ScreenSwitch {
    private ScreenSwitch() {
    }

    public static void show(Minecraft minecraft, Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
