package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * Soft-dependency entry point for Fly Me to the Mcoo.
 *
 * <p>This class deliberately contains <strong>no</strong> reference to any
 * {@code dev.flymetothemcoo.api} type. When FMTM (or its API-1.2 jar) is missing the JVM never
 * resolves those classes, so the add-on still loads and renders its basic HUD. The actual bridge
 * lives in {@link FmtmApiAdapter} and is loaded reflectively only after the API has been found.</p>
 */
public final class FmtmTelemetryBridge {
    private static final String MOD_ID = "flymetothemcoo";
    private static final String API_CLASS = "dev.flymetothemcoo.api.FlyMeApi";
    private static final String STATUS_CLASS = "dev.flymetothemcoo.api.VehicleStatus";
    private static final String ADAPTER_CLASS = "dev.betterelytra.integration.FmtmApiAdapter";

    private static boolean ready;
    private static boolean warned;

    private FmtmTelemetryBridge() {
    }

    /** True when FMTM is installed and the API 1.2 bridge is active. */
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
        if (!classPresent(API_CLASS)) {
            BetterElytraFlight.LOGGER.warn(
                    "Fly Me to the Mcoo {} has no public telemetry API (needs >= 26.33.63+26.2); the HUD stays in basic data mode",
                    installedVersion());
            return;
        }
        if (!classPresent(STATUS_CLASS)) {
            BetterElytraFlight.LOGGER.warn(
                    "Fly Me to the Mcoo {} is older than API 1.2 (needs >= 26.37.69+26.2); the HUD stays in basic data mode",
                    installedVersion());
            return;
        }
        try {
            Class<?> adapter = Class.forName(ADAPTER_CLASS, true, FmtmTelemetryBridge.class.getClassLoader());
            Object result = adapter.getMethod("init").invoke(null);
            ready = Boolean.TRUE.equals(result);
        } catch (Throwable throwable) {
            warnOnce("Could not initialise the Fly Me to the Mcoo API bridge", throwable);
        }
    }

    private static boolean classPresent(String className) {
        try {
            Class.forName(className, false, FmtmTelemetryBridge.class.getClassLoader());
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
}
