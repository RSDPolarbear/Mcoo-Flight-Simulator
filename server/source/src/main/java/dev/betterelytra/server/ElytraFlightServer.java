package dev.betterelytra.server;

import dev.betterelytra.server.network.NavDataPayload;
import dev.betterelytra.server.network.TerrainIndexPayload;
import dev.betterelytra.server.network.TerrainTilePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ElytraFlightServer implements ModInitializer {
    public static final String MOD_ID = "elytra_flight_simulator_server";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(NavDataPayload.TYPE, NavDataPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TerrainIndexPayload.TYPE, TerrainIndexPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TerrainTilePayload.TYPE, TerrainTilePayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            NavDataService.sendTo(handler.player);
            TerrainService.sendTo(handler.player);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            NavDataService.reload(server);
            TerrainService.reload(server);
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                NavDataService.reload(server);
                TerrainService.reload(server);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> NavDataService.clear());

        LOGGER.info("Elytra Flight Simulator server companion initialized; navdata={}", NavDataService.path());
    }
}
