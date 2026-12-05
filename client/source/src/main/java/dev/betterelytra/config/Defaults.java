package dev.betterelytra.config;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Seeds our own config (and FlightAssistant / Do a Barrel Roll configs) on a fresh install.
 * Existing files are never overwritten, so a player who already customised something keeps it.
 */
public final class Defaults {
    private static final Logger LOGGER = LoggerFactory.getLogger("BetterElytraFlight");

    private Defaults() {
    }

    public static void seed() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        Path target = configDir.resolve("elytra_flight_simulator.json");
        Path legacy = configDir.resolve("better_elytra_flight.json");
        if (!Files.exists(target) && Files.exists(legacy)) {
            try {
                Files.copy(legacy, target, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Migrated legacy config {} to {}", legacy, target);
            } catch (IOException exception) {
                LOGGER.warn("Could not migrate legacy config {}", legacy, exception);
            }
        }
        copyIfMissing("/defaults/elytra_flight_simulator.json", target);
        copyIfMissing("/defaults/flightassistant/global.json5", configDir.resolve("flightassistant/global.json5"));
        copyIfMissing("/defaults/flightassistant/displays.json5", configDir.resolve("flightassistant/displays.json5"));
        copyIfMissing("/defaults/flightassistant/safety.json5", configDir.resolve("flightassistant/safety.json5"));
        copyIfMissing("/defaults/do_a_barrel_roll-client.json", configDir.resolve("do_a_barrel_roll-client.json"));
        copyIfMissing("/assets/elytra_flight_simulator/navdata.json", configDir.resolve("elytra_flight_simulator/navdata.json"));
    }

    private static void copyIfMissing(String resource, Path target) {
        if (Files.exists(target)) {
            return;
        }
        try (InputStream stream = Defaults.class.getResourceAsStream(resource)) {
            if (stream == null) {
                LOGGER.warn("Missing bundled default {}", resource);
                return;
            }
            Files.createDirectories(target.getParent());
            Files.copy(stream, target, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.info("Seeded default config {}", target);
        } catch (IOException exception) {
            LOGGER.warn("Could not seed default config {}", target, exception);
        }
    }
}

