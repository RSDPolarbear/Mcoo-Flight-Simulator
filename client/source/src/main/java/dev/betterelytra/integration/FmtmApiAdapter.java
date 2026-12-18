package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import dev.flymetothemcoo.api.FlightSimContext;
import dev.flymetothemcoo.api.FlightSimControlProvider;
import dev.flymetothemcoo.api.FlyMeApi;
import dev.flymetothemcoo.api.ProviderMetadata;
import dev.flymetothemcoo.api.VehicleAttitude;
import dev.flymetothemcoo.api.VehicleFlightParams;
import dev.flymetothemcoo.api.VehicleInputSink;
import dev.flymetothemcoo.api.VehicleStatus;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import ru.octol1ttle.flightassistant.FAMcooControl;
import ru.octol1ttle.flightassistant.FAMcooMode;
import ru.octol1ttle.flightassistant.FAMcooVehicleState;
import ru.octol1ttle.flightassistant.FAMcooVehicleTelemetry;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Isolates every Fly Me to the Mcoo API reference. This class is loaded reflectively by
 * {@link FmtmTelemetryBridge} only after the FMTM mod and its API class have been found, so the
 * add-on still loads and runs its basic HUD when FMTM is absent.
 */
public final class FmtmApiAdapter {
    private static final String MOD_ID = "flymetothemcoo";
    private static final String MOD_ID_SELF = "elytra_flight_simulator";

    /**
     * Flight profiles that count as aircraft. Values come from the vehicle pack's
     * {@code flight_profile} field, normalised by the platform (see its definition loader):
     * aircraft default to {@code AIRPLANE}, ground vehicles to {@code GROUND_BASIC}.
     */
    private static final Set<String> AIRCRAFT_PROFILES = Set.of(
            "AIRPLANE", "ROTORCRAFT", "AIRSHIP", "QUADCOPTER", "HELICOPTER", "SPACESHIP");

    private static StatusAdapter statusAdapter;
    private static boolean panelHidden;
    private static boolean warned;
    private static String rejectedProfile = "";

    private FmtmApiAdapter() {
    }

    /** @return true when the API 1.2 bridge is ready. */
    public static boolean init() {
        String apiVersion = FlyMeApi.apiVersion();
        statusAdapter = new StatusAdapter();
        FAMcooMode.setTelemetry(new Provider());
        registerControlProvider();
        registerPanelControl();
        BetterElytraFlight.LOGGER.info(
                "Fly Me to the Mcoo {} telemetry bridge ready (public API {}; status=true, panel=true, control=true)",
                installedVersion(MOD_ID), apiVersion);
        return true;
    }

    private static void registerControlProvider() {
        try {
            ProviderMetadata metadata = ProviderMetadata.of(
                    MOD_ID_SELF, "Mcoo Flight Simulator", installedVersion(MOD_ID_SELF));
            boolean registered = FlyMeApi.registerFlightSimProvider(new ControlProvider(), metadata);
            BetterElytraFlight.LOGGER.info(
                    "FMTM control provider {} (ordinary; enabled by default, returns false without a controlling autopilot)",
                    registered ? "registered" : "already registered");
        } catch (Throwable throwable) {
            warnOnce("Could not register the Fly Me to the Mcoo control provider", throwable);
        }
    }

    private static void registerPanelControl() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> updatePanelVisibility());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> releasePanel());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> releasePanel());
    }

    private static void updatePanelVisibility() {
        if (statusAdapter == null) {
            return;
        }
        boolean hide = Minecraft.getInstance().level != null && FAMcooMode.hidesNativeVehicleHud();        if (hide == panelHidden) {
            return;
        }
        try {
            statusAdapter.setPanelVisible(!hide);
            panelHidden = hide;
        } catch (Throwable throwable) {
            warnOnce("Could not toggle the Fly Me to the Mcoo HUD panel", throwable);
        }
    }

    private static void releasePanel() {
        if (statusAdapter == null || !panelHidden) {
            panelHidden = false;
            return;
        }
        try {
            statusAdapter.setPanelVisible(true);
        } catch (Throwable throwable) {
            warnOnce("Could not release the Fly Me to the Mcoo HUD panel", throwable);
        }
        panelHidden = false;
    }

    private static String installedVersion(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(ModContainer::getMetadata)
                .map(metadata -> metadata.getVersion().getFriendlyString())
                .orElse("?");
    }

    /**
     * @return true when the platform flight profile describes an aircraft. Ground profiles
     *         (currently {@code GROUND_BASIC}, possibly other {@code GROUND_*} names later), empty
     *         values and anything unknown are treated as "not an aircraft".
     */
    private static boolean isAircraftProfile(String flightProfile) {
        if (flightProfile == null) {
            return false;
        }
        return AIRCRAFT_PROFILES.contains(flightProfile.trim().toUpperCase(Locale.ROOT));
    }

    /** Logs a rejected profile once per distinct value, so a ground vehicle cannot flood the log. */
    private static void noteRejectedProfile(String flightProfile) {
        String profile = flightProfile == null ? "" : flightProfile.trim();
        if (profile.equals(rejectedProfile)) {
            return;
        }
        rejectedProfile = profile;
        BetterElytraFlight.LOGGER.info(
                "FMTM vehicle profile '{}' is not an aircraft; the HUD stays in basic mode",
                profile.isEmpty() ? "<none>" : profile);
    }

    private static void warnOnce(String message, Throwable throwable) {
        if (warned) {
            return;
        }
        warned = true;
        BetterElytraFlight.LOGGER.warn(message, throwable);
    }

    private static final class ControlProvider implements FlightSimControlProvider {
        private boolean active;

        @Override
        public boolean sample(FlightSimContext context, VehicleInputSink sink) {
            try {
                if (!FAMcooMode.isVehicleMode()) {
                    release();
                    return false;
                }
                FAMcooControl.Output output = FAMcooControl.sample();
                if (output == null) {
                    release();
                    return false;
                }
                sink.set(output.throttle, output.steer, output.pitch, output.brake);
                if (!active) {
                    active = true;
                    BetterElytraFlight.LOGGER.info(
                            "FMTM vehicle control active (autopilot/auto-thrust claim the aircraft)");
                }
                return true;
            } catch (Throwable throwable) {
                release();
                warnOnce("Fly Me to the Mcoo control sample failed; returning native input", throwable);
                return false;
            }
        }

        private void release() {
            if (active) {
                active = false;
                BetterElytraFlight.LOGGER.info("FMTM vehicle control released; native input restored");
            }
        }
    }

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
                // Only aircraft get the full-data HUD / vehicle automation. Ground vehicles are
                // proxied by the same platform and can publish an attitude too, so the platform's
                // flight profile is the discriminator: plain onGround, the proxy entity type or
                // model would tie us to implementation details that change between releases.
                // Unknown or empty profiles are rejected on purpose (better to miss an aircraft
                // than to fly a go-kart).
                String flightProfile = vehicle.flightProfile();
                if (!isAircraftProfile(flightProfile)) {
                    noteRejectedProfile(flightProfile);
                    setActive(false);
                    return false;
                }
                state.instanceId = vehicle.instanceId();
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
                state.onGround = vehicle.onGround();
                state.definitionId = vehicle.definitionId();
                state.flightProfile = vehicle.flightProfile();
                state.agl = Double.NaN;
                clearLimits(state);

                Optional<VehicleFlightParams> params = FlyMeApi.currentVehicleFlightParams();
                if (params.isPresent()) {
                    VehicleFlightParams flightParams = params.get();
                    state.agl = flightParams.agl();
                    if (statusAdapter != null) {
                        statusAdapter.applyLimits(state, flightParams);
                    }
                }
                if (statusAdapter != null) {
                    statusAdapter.applyStatus(state);
                } else {
                    state.statusAvailable = false;
                    state.engineTarget = Float.NaN;
                    state.enginePower = Float.NaN;
                    state.powered = false;
                    state.powerAvailable = false;
                    state.autodrive = false;
                }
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

        private void clearLimits(FAMcooVehicleState state) {
            state.stallSpeed = Float.NaN;
            state.maxSpeed = Float.NaN;
            state.maxAltitude = Double.NaN;
            state.maxPitch = Float.NaN;
            state.maxRoll = Float.NaN;
            state.collisionSafeSpeed = Float.NaN;
            state.groundTaxiSpeed = Float.NaN;
            state.engineSpeed = Float.NaN;
        }
    }

    private static final class StatusAdapter {
        void applyLimits(FAMcooVehicleState state, VehicleFlightParams params) {
            state.stallSpeed = params.stallSpeed();
            state.maxSpeed = params.maxSpeed();
            state.maxAltitude = params.maxAltitude();
            state.maxPitch = params.maxPitch();
            state.maxRoll = params.maxRoll();
            state.collisionSafeSpeed = params.collisionSafeSpeed();
            state.groundTaxiSpeed = params.groundTaxiSpeed();
            state.engineSpeed = params.engineSpeed();
        }

        void applyStatus(FAMcooVehicleState state) {
            Optional<VehicleStatus> snapshot = FlyMeApi.currentVehicleStatus();
            if (snapshot.isEmpty()) {
                state.statusAvailable = false;
                state.engineTarget = Float.NaN;
                state.enginePower = Float.NaN;
                state.powered = false;
                state.powerAvailable = false;
                state.autodrive = false;
                return;
            }
            VehicleStatus status = snapshot.get();
            state.statusAvailable = true;
            state.throttle = status.throttle();
            state.engineTarget = status.engineTarget();
            state.enginePower = status.enginePower();
            state.fuelRatio = status.fuelRatio();
            state.healthRatio = status.healthRatio();
            state.lowFuelAlert = status.lowFuelAlert();
            state.lowHealthAlert = status.lowHealthAlert();
            state.powered = status.powered();
            state.powerAvailable = status.powerAvailable();
            state.afterburner = status.afterburner();
            state.gearDeployed = status.gearDeployed();
            state.lightsOn = status.lightsOn();
            state.autodrive = status.autodrive();
        }

        void setPanelVisible(boolean visible) {
            FlyMeApi.setVehicleHudPanelVisible(visible);
        }
    }
}
