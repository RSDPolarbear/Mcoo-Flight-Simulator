package dev.betterelytra.map;

import com.google.gson.Gson;
import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.map.network.TerrainIndexPayload;
import dev.betterelytra.map.network.TerrainTilePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Receives the optional terrain package from the server companion.
 * Files are cached under config/elytra_flight_simulator/terrain/server and
 * removed on disconnect so a local/offline chart is not contaminated.
 */
public final class TerrainSyncClient {
    private static final int MAX_TILE_BYTES = 8 * 1024 * 1024;
    private static final Path DIRECTORY = TerrainTileStore.serverDirectory();
    private static final Path INDEX = DIRECTORY.resolve("index.json");

    private static final Map<String, byte[]> BUFFERS = new HashMap<>();
    private static final Map<String, Integer> RECEIVED = new HashMap<>();
    private static final Set<String> ALLOWED = new HashSet<>();
    private static boolean initialized;

    private TerrainSyncClient() {
    }

    public static void initClient() {
        if (initialized) {
            return;
        }
        initialized = true;
        PayloadTypeRegistry.clientboundPlay().register(TerrainIndexPayload.TYPE, TerrainIndexPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TerrainTilePayload.TYPE, TerrainTilePayload.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(TerrainIndexPayload.TYPE, (payload, context) ->
                context.client().execute(() -> acceptIndex(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(TerrainTilePayload.TYPE, (payload, context) ->
                context.client().execute(() -> acceptChunk(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearServerCache());
    }

    private static void acceptIndex(String json) {
        try {
            TerrainTileStore.Index index = new Gson().fromJson(json, TerrainTileStore.Index.class);
            if (index == null || index.tiles == null || index.tiles.isEmpty()) {
                return;
            }
            Set<String> allowed = new HashSet<>();
            for (TerrainTileStore.Tile tile : index.tiles) {
                if (tile != null && validName(tile.image)) {
                    allowed.add(tile.image);
                }
            }
            if (allowed.isEmpty()) {
                return;
            }
            Files.createDirectories(DIRECTORY);
            deleteContents();
            Files.writeString(INDEX, json, StandardCharsets.UTF_8);
            ALLOWED.clear();
            ALLOWED.addAll(allowed);
            BUFFERS.clear();
            RECEIVED.clear();
            TerrainTileStore.reload();
            BetterElytraFlight.LOGGER.info("Receiving terrain package: {} tiles", allowed.size());
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not accept terrain index", exception);
        }
    }

    private static void acceptChunk(TerrainTilePayload payload) {
        String image = payload.image();
        if (payload.data() == null || !ALLOWED.contains(image) || payload.total() <= 0 || payload.total() > MAX_TILE_BYTES
                || payload.offset() < 0 || payload.offset() + payload.data().length > payload.total()) {
            return;
        }
        try {
            byte[] buffer = BUFFERS.get(image);
            if (buffer == null || buffer.length != payload.total()) {
                buffer = new byte[payload.total()];
                BUFFERS.put(image, buffer);
                RECEIVED.put(image, 0);
            }
            System.arraycopy(payload.data(), 0, buffer, payload.offset(), payload.data().length);
            int received = RECEIVED.merge(image, payload.data().length, Integer::sum);
            if (received < payload.total()) {
                return;
            }
            Path target = DIRECTORY.resolve(image);
            Files.write(target, buffer);
            BUFFERS.remove(image);
            RECEIVED.remove(image);
            BetterElytraFlight.LOGGER.info("Terrain tile received: {}", image);
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not save terrain tile {}", image, exception);
        }
    }

    private static boolean validName(String name) {
        if (name == null || name.isBlank() || name.contains("/") || name.contains("\\")
                || ".".equals(name) || "..".equals(name)) {
            return false;
        }
        for (char c : name.toCharArray()) {
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.')) {
                return false;
            }
        }
        return true;
    }

    private static void clearServerCache() {
        BUFFERS.clear();
        RECEIVED.clear();
        ALLOWED.clear();
        if (!Files.isDirectory(DIRECTORY)) {
            return;
        }
        try {
            deleteContents();
            TerrainTileStore.reload();
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not clear server terrain cache", exception);
        }
    }

    private static void deleteContents() throws java.io.IOException {
        try (Stream<Path> paths = Files.walk(DIRECTORY)) {
            paths.sorted(java.util.Comparator.reverseOrder())
                    .filter(path -> !path.equals(DIRECTORY))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (java.io.IOException ignored) {
                            // Best-effort cache cleanup.
                        }
                    });
        }
    }
}
