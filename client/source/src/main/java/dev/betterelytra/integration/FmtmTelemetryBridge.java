package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import dev.flymetothemcoo.api.FlyMeApi;
import dev.flymetothemcoo.api.VehicleAttitude;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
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
            BetterElytraFlight.LOGGER.info(
                    "Fly Me to the Mcoo {} telemetry bridge ready (public API {})",
                    installedVersion(), FlyMeApi.apiVersion());
        } catch (Throwable throwable) {
            warnOnce("Could not register the Fly Me to the Mcoo telemetry bridge", throwable);
        }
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
                setActive(true);
                return true;
            } catch (Throwable throwable) {
                setActive(false);
                warnOnce("Fly Me to the Mcoo telemetry query failed; falling back to the basic HUD", throwable);
                return false;
            }
        }

        private void setActive(boolean nowActive) {
            if (nowActive == active) {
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
