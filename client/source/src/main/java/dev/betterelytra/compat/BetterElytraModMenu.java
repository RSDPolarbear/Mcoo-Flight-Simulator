package dev.betterelytra.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.gui.BetterElytraScreen;
import dev.betterelytra.gui.HardcorePanelScreen;

/**
 * ModMenu entry point. ModMenu itself is optional; the screen is also reachable through
 * the "open settings" keybind.
 */
public final class BetterElytraModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> BetterElytraFlightClient.config() != null
                && "hardcore".equals(BetterElytraFlightClient.config().uiMode)
                ? new HardcorePanelScreen(parent)
                : new BetterElytraScreen(parent);
    }
}
