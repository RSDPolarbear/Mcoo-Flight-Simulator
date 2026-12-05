package dev.betterelytra.server;

import com.google.gson.Gson;
import dev.betterelytra.server.network.TerrainIndexPayload;
import dev.betterelytra.server.network.TerrainTilePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Optional server-side terrain package sender. The terrain files are produced
 * offline by the terrain generator and placed under
 * config/elytra_flight_simulator/terrain.
 */
public final class TerrainService {
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir()
            .resolve("elytra_flight_simulator/terrain");
    private static final Path INDEX = DIRECTORY.resolve("index.json");
    private static final int CHUNK_BYTES = 24 * 1024;
    private static final long MAX_TILE_BYTES = 8L * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 48L * 1024 * 1024;

    private TerrainService() {
    }

    public static void reload(MinecraftServer server) {
        if (!Files.isRegularFile(INDEX)) {
            ElytraFlightServer.LOGGER.info("No terrain index at {}", INDEX);
            return;
        }
        try {
            Index index = readIndex();
            if (index == null || index.tiles == null || index.tiles.isEmpty()) {
                ElytraFlightServer.LOGGER.warn("Ignoring empty terrain index: {}", INDEX);
                return;
            }
            ElytraFlightServer.LOGGER.info("Terrain package ready: {} tiles at {}", index.tiles.size(), DIRECTORY);
            broadcast(server);
        } catch (Exception exception) {
            ElytraFlightServer.LOGGER.warn("Could not read terrain index {}", INDEX, exception);
        }
    }

    public static void sendTo(ServerPlayer player) {
        if (player == null || !Files.isRegularFile(INDEX)) {
            return;
        }
        try {
            String json = Files.readString(INDEX, StandardCharsets.UTF_8);
            Index index = new Gson().fromJson(json, Index.class);
            if (index == null || index.tiles == null || index.tiles.isEmpty()) {
                return;
            }
            if (!ServerPlayNetworking.canSend(player, TerrainIndexPayload.TYPE)) {
                return;
            }
            ServerPlayNetworking.send(player, new TerrainIndexPayload(json));

            long totalSent = 0;
            int sentTiles = 0;
            for (Entry entry : index.tiles) {
                if (entry == null || !validName(entry.image)) {
                    continue;
                }
                Path file = DIRECTORY.resolve(entry.image);
                if (!Files.isRegularFile(file)) {
                    ElytraFlightServer.LOGGER.warn("Terrain image missing: {}", file);
                    continue;
                }
                long size = Files.size(file);
                if (size <= 0 || size > MAX_TILE_BYTES || totalSent + size > MAX_TOTAL_BYTES) {
                    ElytraFlightServer.LOGGER.warn("Skipping terrain tile {} (size {})", entry.image, size);
                    continue;
                }
                byte[] data = Files.readAllBytes(file);
                for (int offset = 0; offset < data.length; offset += CHUNK_BYTES) {
                    int length = Math.min(CHUNK_BYTES, data.length - offset);
                    byte[] chunk = Arrays.copyOfRange(data, offset, offset + length);
                    ServerPlayNetworking.send(player, new TerrainTilePayload(entry.image, offset, data.length, chunk));
                }
                totalSent += size;
                sentTiles++;
            }
            ElytraFlightServer.LOGGER.info("Sent terrain to {}: {} tiles, {} KiB",
                    player.getGameProfile().name(), sentTiles, totalSent / 1024);
        } catch (Exception exception) {
            ElytraFlightServer.LOGGER.warn("Could not send terrain to {}", player.getGameProfile().name(), exception);
        }
    }

    public static void broadcast(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player);
        }
    }

    private static Index readIndex() throws Exception {
        String json = Files.readString(INDEX, StandardCharsets.UTF_8);
        Index index = new Gson().fromJson(json, Index.class);
        if (index == null || index.tiles == null) {
            return null;
        }
        return index;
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

    public static final class Index {
        public List<Entry> tiles;
    }

    public static final class Entry {
        public String image;
    }
}
