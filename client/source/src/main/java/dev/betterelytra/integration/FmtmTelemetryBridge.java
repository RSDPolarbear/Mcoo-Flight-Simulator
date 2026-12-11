package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import dev.flymetothemcoo.api.FlyMeApi;
import dev.flymetothemcoo.api.VehicleAttitude;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.resources.Identifier;
import ru.octol1ttle.flightassistant.FAMcooMode;
import ru.octol1ttle.flightassistant.FAMcooVehicleState;
import ru.octol1ttle.flightassistant.FAMcooVehicleTelemetry;

import java.util.Optional;

/**
 * Soft integration with Fly Me to the Mcoo (FMTM): feeds its public telemetry into the flattened
 * FlightAssistant HUD so full-data mode shows the aircraft attitude, speed, altitude and heading.
 *
 * <p>Only the public {@code dev.flymetothemcoo.api} surface is used; the mod itself is never
 * embedded, reflected into or required. Everything lives behind an "is the API class present"
 * check because FMTM builds released before {@code 26.33.63} do not ship {@link FlyMeApi} at all
 * and must simply keep the basic HUD.</p>
 */
public final class FmtmTelemetryBridge {
    private static final String MOD_ID = "flymetothemcoo";
    private static final String API_CLASS = "dev.flymetothemcoo.api.FlyMeApi";
    private static final String HUD_ELEMENT_NAMESPACE = MOD_ID;
    private static final String HUD_ELEMENT_PATH = "vehicle_hud";
    /** Dev-only: synthesise vehicle status until FMTM ships the public status API. */
    private static final String DEBUG_STATUS_PROPERTY = "betterelytra.debugFmtmStatus";

    private static boolean ready;
    private static boolean warned;

    private FmtmTelemetryBridge() {
    }

    /** True when FMTM is installed and exposes the public telemetry API this build targets. */
    public static boolean isAvailable() {
        return ready;
    }

    public static void init() {
        if (ready) {
            return;
        }
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
            BetterElytraFlight.LOGGER.info("Fly Me to the Mcoo not installed; the HUD stays in basic data mode");
            return;
        }
        if (!apiPresent()) {
            BetterElytraFlight.LOGGER.warn(
                    "Fly Me to the Mcoo {} has no public telemetry API (needs >= 26.33.63+26.2); the HUD stays in basic data mode",
                    installedVersion());
            return;
        }
        try {
            FAMcooMode.setTelemetry(new Provider());
            ready = true;
            armVehicleHudTakeover();
            BetterElytraFlight.LOGGER.info(
                    "Fly Me to the Mcoo {} telemetry bridge ready (public API {})",
                    installedVersion(), FlyMeApi.apiVersion());
        } catch (Throwable throwable) {
            warnOnce("Could not register the Fly Me to the Mcoo telemetry bridge", throwable);
        }
    }

    /**
     * Wraps FMTM's own corner HUD so it is skipped while our full-data HUD has taken over.
     * Uses only Fabric's public HUD registry (the element id is the only FMTM-specific string).
     * Registered from {@code CLIENT_STARTED} because FMTM adds its element after our initializer.
     */
    private static void armVehicleHudTakeover() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            try {
                Identifier id = Identifier.fromNamespaceAndPath(HUD_ELEMENT_NAMESPACE, HUD_ELEMENT_PATH);
                HudElementRegistry.replaceElement(id, original -> (extractor, deltaTracker) -> {
                    if (FAMcooMode.hidesNativeVehicleHud()) {
                        return;
                    }
                    original.extractRenderState(extractor, deltaTracker);
                });
                BetterElytraFlight.LOGGER.info(
                        "FMTM vehicle HUD takeover armed (hidden while the full-data HUD is active)");
            } catch (Throwable throwable) {
                warnOnce("Could not arm the Fly Me to the Mcoo vehicle HUD takeover", throwable);
            }
        });
    }

    private static boolean apiPresent() {
        try {
            Class.forName(API_CLASS, false, FmtmTelemetryBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String installedVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(ModContainer::getMetadata)
                .map(metadata -> metadata.getVersion().getFriendlyString())
                .orElse("?");
    }

    private static void warnOnce(String message, Throwable throwable) {
        if (warned) {
            return;
        }
        warned = true;
        BetterElytraFlight.LOGGER.warn(message, throwable);
    }

    /**
     * Pulls one telemetry snapshot per call. Fully isolated: any failure simply reports "no vehicle"
     * so the HUD falls back to the player-derived basic mode on the next frame.
     */
    private static final class Provider implements FAMcooVehicleTelemetry {
        private boolean active;

        @Override
        public boolean sample(FAMcooVehicleState state) {
            try {
                Optional<VehicleAttitude> snapshot = FlyMeApi.currentVehicleAttitude();
                if (snapshot.isEmpty()) {
                    setActive(false);
                    return false;
                }
                VehicleAttitude vehicle = snapshot.get();
                if (!vehicle.localPlayerPiloting()) {
                    setActive(false);
                    return false;
                }
                state.x = vehicle.x();
                state.y = vehicle.y();
                state.z = vehicle.z();
                state.velocityX = vehicle.velocityX();
                state.velocityY = vehicle.velocityY();
                state.velocityZ = vehicle.velocityZ();
                // FMTM reports pitch positive nose-down; FlightAssistant expects positive nose-up.
                state.pitch = -vehicle.pitch();
                state.yaw = vehicle.yaw();
                state.roll = vehicle.roll();
                state.definitionId = vehicle.definitionId();
                state.flightProfile = vehicle.flightProfile();
                applyStatus(state);
                setActive(true);
                return true;
            } catch (Throwable throwable) {
                setActive(false);
                warnOnce("Fly Me to the Mcoo telemetry query failed; falling back to the basic HUD", throwable);
                return false;
            }
        }

        /**
         * Vehicle status (throttle / fuel / health) is not part of API 1.0 yet. A dev-only flag
         * synthesises it so the HUD takeover (hidden platform HUD + replaced readings) can be
         * exercised before the upstream API ships; without the flag the readings stay unchanged.
         */
        private void applyStatus(FAMcooVehicleState state) {
            if (Boolean.getBoolean(DEBUG_STATUS_PROPERTY)) {
                state.statusAvailable = true;
                state.throttle = 0.62f;
                state.fuelRatio = 0.75f;
                state.healthRatio = 0.42f;
                state.lowFuelAlert = false;
                state.lowHealthAlert = true;
                return;
            }
            state.statusAvailable = false;
        }

        private void setActive(boolean nowActive) {            if (nowActive == active) {
                return;
            }
            active = nowActive;
            if (nowActive) {
                BetterElytraFlight.LOGGER.info("FMTM telemetry active: full-data HUD (profile={})",
                        FAMcooMode.vehicleState.flightProfile);
            } else {
                BetterElytraFlight.LOGGER.info("FMTM telemetry inactive: basic HUD");
            }
        }
    }
}
