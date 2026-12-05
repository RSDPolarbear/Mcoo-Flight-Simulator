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
import java.util.HashSet;
import java.util.Set;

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
        current = normalise(loaded);
        source = current.airports.isEmpty() && current.navaids.isEmpty() ? Source.EMPTY : Source.LOCAL;
        BetterElytraFlight.LOGGER.info("Navdata local={} path={} airports={} navaids={}",
                source, LOCAL_PATH, current.airports.size(), current.navaids.size());
    }

    private static void acceptServer(String json) {
        try {
            NavData loaded = GSON.fromJson(json, NavData.class);
            current = normalise(loaded);
            source = Source.SERVER;
            BetterElytraFlight.LOGGER.info("Received server navdata: {} airports, {} navaids",
                    current.airports.size(), current.navaids.size());
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not parse server navdata", exception);
        }
    }

    private static NavData normalise(NavData raw) {
        NavData data = NavData.empty();
        if (raw == null) {
            return data;
        }
        Set<String> airportIds = new HashSet<>();
        if (raw.airports != null) {
            for (NavData.Airport airport : raw.airports) {
                if (airport == null || airport.id == null || airport.id.isBlank()) {
                    continue;
                }
                airport.id = airport.id.trim();
                if (!airportIds.add(airport.id)) {
                    BetterElytraFlight.LOGGER.warn("Duplicate airport id '{}' ignored", airport.id);
                    continue;
                }
                airport.x = clampCoord(airport.x);
                airport.z = clampCoord(airport.z);
                airport.elevation = clamp(airport.elevation, -1024, 8192);
                airport.takeoffThrust = clamp01(airport.takeoffThrust, 1.0f);
                airport.landingThrust = clamp01(airport.landingThrust, 0.0f);
                if (airport.runway != null) {
                    airport.runway.glideslope = Math.max(1.0f, Math.min(6.0f, airport.runway.glideslope));
                    airport.runway.decisionHeight = clamp(airport.runway.decisionHeight, 0, 500);
                    if (airport.runway.ends != null && !airport.runway.ends.isEmpty()) {
                        for (NavData.End end : airport.runway.ends) {
                            if (end == null) {
                                continue;
                            }
                            end.x = clampCoord(end.x);
                            end.z = clampCoord(end.z);
                            end.elevation = clamp(end.elevation, -1024, 8192);
                        }
                        for (int i = 0; i < airport.runway.ends.size(); i++) {
                            NavData.End end = airport.runway.ends.get(i);
                            if (end == null) {
                                continue;
                            }
                            if (end.heading != null) {
                                end.heading = snapCardinal(end.heading);
                            } else if (airport.runway.ends.size() > 1) {
                                NavData.End other = airport.runway.ends.get((i + 1) % airport.runway.ends.size());
                                if (other != null && (other.x != end.x || other.z != end.z)) {
                                    int rawHeading = (int) Math.round(Math.toDegrees(Math.atan2(
                                            other.x - end.x, -(other.z - end.z))));
                                    end.heading = snapCardinal(rawHeading);
                                } else {
                                    end.heading = snapCardinal(airport.runway.heading);
                                }
                            } else {
                                end.heading = snapCardinal(airport.runway.heading);
                            }
                        }
                    } else {
                        airport.runway.heading = snapCardinal(airport.runway.heading);
                    }
                }
                data.airports.add(airport);
            }
        }
        Set<String> navaidIds = new HashSet<>();
        if (raw.navaids != null) {
            for (NavData.Navaid navaid : raw.navaids) {
                if (navaid == null || navaid.id == null || navaid.id.isBlank()) {
                    continue;
                }
                navaid.id = navaid.id.trim();
                if (!navaidIds.add(navaid.id)) {
                    BetterElytraFlight.LOGGER.warn("Duplicate navaid id '{}' ignored", navaid.id);
                    continue;
                }
                navaid.x = clampCoord(navaid.x);
                navaid.z = clampCoord(navaid.z);
                navaid.altitude = clamp(navaid.altitude, -1024, 8192);
                navaid.speed = clamp(navaid.speed, 0, 100);
                data.navaids.add(navaid);
            }
        }
        return data;
    }

    private static int clampCoord(int value) {
        return clamp(value, -30_000_000, 30_000_000);
    }

    private static int snapCardinal(int heading) {
        return Math.floorMod(Math.round(heading / 90.0f) * 90, 360);
    }

    private static float clamp01(float value, float fallback) {
        if (value < 0.0f || value > 1.0f) {
            return fallback;
        }
        return value;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
