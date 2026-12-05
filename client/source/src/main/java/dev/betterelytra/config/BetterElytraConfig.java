package dev.betterelytra.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.callout.CalloutHeights;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Simple GSON-backed client config, stored in {@code config/elytra_flight_simulator.json}.
 */
public final class BetterElytraConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(BetterElytraFlight.MOD_ID + ".json");
    private static final Path LEGACY_PATH = FabricLoader.getInstance().getConfigDir().resolve("better_elytra_flight.json");

    /** Master switch for the altitude callouts. */
    public boolean enabled = true;
    /** Callout volume, 0.0 - 1.0. */
    public double volume = 1.0;
    /** Only announce while actually descending. */
    public boolean descendingOnly = true;
    /** No callouts during the first N milliseconds of a glide. */
    public int startupSilenceMs = 3000;
    /** Replace FlightAssistant's stall / pull-up warning sounds with the Airbus samples. */
    public boolean airbusAlertSounds = true;
    /** Do a Barrel Roll's banking (turns caused by roll) is enabled by default. */
    public boolean bankingEnabled = true;
    /** UI style: "simple" (current tabbed screen) or "hardcore" (aircraft switch panel). */
    public String uiMode = "simple";
    /** Per-threshold switches, keyed by the threshold height. */
    public Map<String, Boolean> callouts = defaults();
    /** Multi-key overrides, keyed by KeyMapping name, stored as InputConstants names. */
    public Map<String, List<String>> keyCombos = new HashMap<>();

    private static Map<String, Boolean> defaults() {
        Map<String, Boolean> map = new LinkedHashMap<>();
        for (int threshold : CalloutHeights.VALUES) {
            map.put(Integer.toString(threshold), Boolean.TRUE);
        }
        return map;
    }

    public static BetterElytraConfig load() {
        migrateLegacy();
        BetterElytraConfig config = null;
        if (Files.exists(PATH)) {
            try {
                config = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), BetterElytraConfig.class);
            } catch (IOException | RuntimeException exception) {
                BetterElytraFlight.LOGGER.warn("Could not read {}, using defaults", PATH, exception);
            }
        }
        if (config == null) {
            config = new BetterElytraConfig();
        }
        config.normalise();
        config.save();
        return config;
    }

    private static void migrateLegacy() {
        if (Files.exists(PATH) || !Files.exists(LEGACY_PATH)) {
            return;
        }
        try {
            Files.copy(LEGACY_PATH, PATH);
            BetterElytraFlight.LOGGER.info("Migrated legacy config {} to {}", LEGACY_PATH, PATH);
        } catch (IOException exception) {
            BetterElytraFlight.LOGGER.warn("Could not migrate legacy config {}", LEGACY_PATH, exception);
        }
    }

    private void normalise() {
        this.volume = Mth.clamp(this.volume, 0.0, 1.0);
        this.startupSilenceMs = Mth.clamp(this.startupSilenceMs, 0, 60_000);
        if (!"hardcore".equals(this.uiMode)) {
            this.uiMode = "simple";
        }
        if (this.callouts == null) {
            this.callouts = defaults();
        } else {
            Map<String, Boolean> copy = defaults();
            for (int threshold : CalloutHeights.VALUES) {
                String key = Integer.toString(threshold);
                Boolean value = this.callouts.get(key);
                if (value != null) {
                    copy.put(key, value);
                }
            }
            this.callouts = copy;
        }
        if (this.keyCombos == null) {
            this.keyCombos = new HashMap<>();
        }
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            BetterElytraFlight.LOGGER.warn("Could not save {}", PATH, exception);
        }
    }

    public boolean isCalloutEnabled(int threshold) {
        return Boolean.TRUE.equals(this.callouts.get(Integer.toString(threshold)));
    }

    public void setCalloutEnabled(int threshold, boolean enabled) {
        this.callouts.put(Integer.toString(threshold), enabled);
    }

    public float volumeAsFloat() {
        return (float) Mth.clamp(this.volume, 0.0, 1.0);
    }
}

