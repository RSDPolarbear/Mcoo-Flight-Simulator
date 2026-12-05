package dev.betterelytra.server;

import com.google.gson.Gson;
import dev.betterelytra.server.network.NavData;
import dev.betterelytra.server.network.NavDataPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class NavDataService {
    private static final Gson GSON = new Gson();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("elytra_flight_simulator/navdata.json");

    private static volatile String cachedJson = "";

    private NavDataService() {
    }

    public static Path path() {
        return PATH;
    }

    public static void reload(MinecraftServer server) {
        if (!Files.exists(PATH)) {
            ElytraFlightServer.LOGGER.warn("Navdata file not found: {}", PATH);
            return;
        }
        try {
            String text = Files.readString(PATH, StandardCharsets.UTF_8);
            NavData data = GSON.fromJson(text, NavData.class);
            if (data == null || data.airports == null || data.navaids == null) {
                ElytraFlightServer.LOGGER.warn("Ignoring navdata with missing airports/navaids arrays: {}", PATH);
                return;
            }
            if (!valid(data)) {
                ElytraFlightServer.LOGGER.warn("Ignoring invalid navdata: {}", PATH);
                return;
            }
            cachedJson = text;
            ElytraFlightServer.LOGGER.info("Loaded navdata: {} airports, {} navaids",
                    data.airports.size(), data.navaids.size());
            broadcast(server);
        } catch (Exception exception) {
            ElytraFlightServer.LOGGER.warn("Could not read navdata {}", PATH, exception);
        }
    }

    public static void sendTo(ServerPlayer player) {
        String json = cachedJson;
        if (json.isEmpty()) {
            return;
        }
        if (!ServerPlayNetworking.canSend(player, NavDataPayload.TYPE)) {
            return;
        }
        ServerPlayNetworking.send(player, new NavDataPayload(json));
        ElytraFlightServer.LOGGER.info("Sent navdata to {}", player.getGameProfile().name());
    }

    public static void broadcast(MinecraftServer server) {
        if (server == null || cachedJson.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player);
        }
    }

    public static void clear() {
        cachedJson = "";
    }

    private static boolean valid(NavData data) {
        if (data.airports.size() + data.navaids.size() > 20_000) {
            return false;
        }
        Set<String> airportIds = new HashSet<>();
        for (NavData.Airport airport : data.airports) {
            if (airport == null || airport.id == null || airport.id.isBlank() || !airportIds.add(airport.id)) {
                return false;
            }
        }
        Set<String> navaidIds = new HashSet<>();
        for (NavData.Navaid navaid : data.navaids) {
            if (navaid == null || navaid.id == null || navaid.id.isBlank() || !navaidIds.add(navaid.id)) {
                return false;
            }
        }
        return true;
    }
}
