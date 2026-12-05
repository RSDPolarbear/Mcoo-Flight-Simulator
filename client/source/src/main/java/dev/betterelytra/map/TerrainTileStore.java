package dev.betterelytra.map;

import com.mojang.blaze3d.platform.NativeImage;
import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional terrain tiles. Server-synced tiles in terrain/server take priority;
 * offline tiles generated from a world save live in terrain/.
 */
public final class TerrainTileStore {
    private static final Path LOCAL_DIRECTORY = FabricLoader.getInstance().getConfigDir()
            .resolve("elytra_flight_simulator/terrain");
    private static final Path SERVER_DIRECTORY = LOCAL_DIRECTORY.resolve("server");
    private static final Map<String, Identifier> TEXTURES = new HashMap<>();
    private static List<Tile> tiles = List.of();
    private static Path activeIndex;
    private static Path activeDirectory;
    private static long lastIndexModified = Long.MIN_VALUE;

    private TerrainTileStore() {
    }

    public static Path serverDirectory() {
        return SERVER_DIRECTORY;
    }

    public static void reload() {
        Path serverIndex = SERVER_DIRECTORY.resolve("index.json");
        Path localIndex = LOCAL_DIRECTORY.resolve("index.json");

        Path chosenIndex = null;
        Path chosenDirectory = null;
        Index parsed = null;
        if (Files.isRegularFile(serverIndex)) {
            parsed = readIndex(serverIndex);
            if (parsed != null && parsed.tiles != null && !parsed.tiles.isEmpty()) {
                chosenIndex = serverIndex;
                chosenDirectory = SERVER_DIRECTORY;
            }
        }
        if (chosenIndex == null && Files.isRegularFile(localIndex)) {
            parsed = readIndex(localIndex);
            if (parsed != null) {
                chosenIndex = localIndex;
                chosenDirectory = LOCAL_DIRECTORY;
            }
        }
        if (chosenIndex == null || parsed == null) {
            tiles = List.of();
            activeIndex = null;
            activeDirectory = null;
            lastIndexModified = Long.MIN_VALUE;
            return;
        }
        try {
            long modified = Files.getLastModifiedTime(chosenIndex).toMillis();
            if (chosenIndex.equals(activeIndex) && modified == lastIndexModified) {
                return;
            }
            activeIndex = chosenIndex;
            activeDirectory = chosenDirectory;
            lastIndexModified = modified;
            TEXTURES.clear();
            List<Tile> loaded = new ArrayList<>();
            if (parsed.tiles != null) {
                for (Tile tile : parsed.tiles) {
                    if (tile != null && valid(tile)) {
                        loaded.add(tile);
                    }
                }
            }
            tiles = List.copyOf(loaded);
            BetterElytraFlight.LOGGER.info("Terrain tiles loaded: {} from {}", tiles.size(), chosenDirectory);
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not read terrain index {}", chosenIndex, exception);
            tiles = List.of();
            activeIndex = null;
            activeDirectory = null;
        }
    }

    private static Index readIndex(Path path) {
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            return new com.google.gson.Gson().fromJson(json, Index.class);
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not read terrain index {}", path, exception);
            return null;
        }
    }

    public static List<Tile> tiles() {
        return tiles;
    }

    public static boolean hasTiles() {
        return !tiles.isEmpty();
    }

    public static Identifier texture(Tile tile) {
        if (tile == null || tile.image == null || !valid(tile) || activeDirectory == null) {
            return null;
        }
        Identifier cached = TEXTURES.get(tile.image);
        if (cached != null) {
            return cached;
        }
        Path path = activeDirectory.resolve(tile.image);
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try (InputStream stream = Files.newInputStream(path)) {
            NativeImage image = NativeImage.read(stream);
            String pathName = "terrain/" + sanitize(tile.image) + "_"
                    + Long.toHexString(lastIndexModified) + "_" + Integer.toHexString(path.hashCode());
            Identifier id = BetterElytraFlight.id(pathName);
            DynamicTexture texture = new DynamicTexture(() -> path.toString(), image);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            TEXTURES.put(tile.image, id);
            return id;
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not load terrain tile {}", path, exception);
            return null;
        }
    }

    private static boolean valid(Tile tile) {
        return tile.image != null && !tile.image.isBlank()
                && !tile.image.contains("/") && !tile.image.contains("\\")
                && !".".equals(tile.image) && !"..".equals(tile.image)
                && tile.width > 0 && tile.height > 0
                && tile.maxX > tile.minX && tile.maxZ > tile.minZ;
    }

    private static String sanitize(String name) {
        StringBuilder out = new StringBuilder();
        for (char c : name.toLowerCase().toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.') {
                out.append(c);
            } else {
                out.append('_');
            }
        }
        return out.isEmpty() ? "tile" : out.toString();
    }

    public static final class Index {
        public int format;
        public double pixels_per_block;
        public List<Tile> tiles;
    }

    public static final class Tile {
        public String image;
        public String label;
        public int minX;
        public int minZ;
        public int maxX;
        public int maxZ;
        public int width;
        public int height;
        public int minHeight;
        public int maxHeight;
    }
}
