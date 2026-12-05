package dev.betterelytra;

import dev.betterelytra.config.Defaults;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Seeds bundled default configs before any client initializer (including FlightAssistant's,
 * which loads its YACL configs during client init) runs.
 */
public final class BetterElytraPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        Defaults.seed();
    }
}
