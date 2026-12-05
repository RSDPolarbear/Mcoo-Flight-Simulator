package dev.betterelytra;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared constants for Elytra Flight Simulator.
 */
public final class BetterElytraFlight {
    public static final String MOD_ID = "elytra_flight_simulator";
    public static final String MOD_NAME = "Mcoo Flight Simulator";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private BetterElytraFlight() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
