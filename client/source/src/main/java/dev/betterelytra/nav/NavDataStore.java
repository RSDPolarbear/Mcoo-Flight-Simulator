package dev.betterelytra.nav;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Holds the active airport/navaid database. Priority:
 * server payload (multiplayer companion mod) > local config JSON > bundled empty file.
 */
public final class NavDataStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path LOCAL_PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("elytra_flight_simulator/navdata.json");

    private static NavData current = NavData.empty();
    private static Source source = Source.EMPTY;
    private static boolean initialized;

    private NavDataStore() {
    }

    public enum Source {
        EMPTY,
        LOCAL,
        SERVER
    }

    public static void initClient() {
        if (initialized) {
            return;
        }
        initialized = true;
        PayloadTypeRegistry.clientboundPlay().register(NavDataPayload.TYPE, NavDataPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(NavDataPayload.TYPE, (payload, context) ->
                context.client().execute(() -> acceptServer(payload.json())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> loadLocal());
        loadLocal();
    }

    public static NavData data() {
        return current;
    }

    public static Source source() {
        return source;
    }

    public static Path localPath() {
        return LOCAL_PATH;
    }

    public static void reloadLocal() {
        loadLocal();
    }

    private static void loadLocal() {
        NavData loaded = null;
        if (Files.exists(LOCAL_PATH)) {
            try {
                loaded = GSON.fromJson(Files.readString(LOCAL_PATH, StandardCharsets.UTF_8), NavData.class);
            } catch (Exception exception) {
                BetterElytraFlight.LOGGER.warn("Could not read navdata {}", LOCAL_PATH, exception);
            }
        }
        if (loaded == null) {
            try (InputStream stream = NavDataStore.class.getResourceAsStream(
                    "/assets/elytra_flight_simulator/navdata.json")) {
                if (stream != null) {
                    loaded = GSON.fromJson(new String(stream.readAllBytes(), StandardCharsets.UTF_8), NavData.class);
                }
            } catch (Exception exception) {
                BetterElytraFlight.LOGGER.warn("Could not read bundled navdata", exception);
            }
        }
        if (loaded == null) {
            loaded = NavData.empty();
        }
        current = NavDataNormaliser.normalise(loaded);
        source = current.airports.isEmpty() && current.navaids.isEmpty() ? Source.EMPTY : Source.LOCAL;
        BetterElytraFlight.LOGGER.info("Navdata local={} path={} airports={} navaids={}",
                source, LOCAL_PATH, current.airports.size(), current.navaids.size());
    }

    private static void acceptServer(String json) {
        try {
            NavData loaded = GSON.fromJson(json, NavData.class);
            current = NavDataNormaliser.normalise(loaded);
            source = Source.SERVER;
            BetterElytraFlight.LOGGER.info("Received server navdata: {} airports, {} navaids",
                    current.airports.size(), current.navaids.size());
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not parse server navdata", exception);
        }
    }
}
