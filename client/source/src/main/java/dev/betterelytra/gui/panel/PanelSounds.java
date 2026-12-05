package dev.betterelytra.gui.panel;

import dev.betterelytra.BetterElytraFlight;
import net.minecraft.sounds.SoundEvent;

/**
 * Sounds used by the hardcore cockpit panel widgets.
 */
public final class PanelSounds {
    public static final SoundEvent SWITCH = SoundEvent.createVariableRangeEvent(
            BetterElytraFlight.id("panel_switch"));

    private PanelSounds() {
    }
}
