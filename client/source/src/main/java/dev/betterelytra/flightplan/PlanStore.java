package dev.betterelytra.flightplan;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Client-side storage for the new plans. One "current" plan plus named saved plans.
 */
public final class PlanStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir()
            .resolve("elytra_flight_simulator/plans");
    private static final Path CURRENT = DIR.resolve("current.json");

    private PlanStore() {
    }

    public static Path directory() {
        return DIR;
    }

    public static RoutePlan loadCurrent() {
        return read(CURRENT);
    }

    public static void saveCurrent(RoutePlan plan) {
        write(CURRENT, plan);
    }

    public static void clearCurrent() {
        try {
            Files.deleteIfExists(CURRENT);
        } catch (IOException exception) {
            BetterElytraFlight.LOGGER.warn("Could not delete {}", CURRENT, exception);
        }
    }

    public static List<RoutePlan> list() {
        List<RoutePlan> plans = new ArrayList<>();
        if (!Files.isDirectory(DIR)) {
            return plans;
        }
        try (Stream<Path> stream = Files.list(DIR)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .filter(path -> !path.getFileName().toString().equals("current.json"))
                    .forEach(path -> {
                        RoutePlan plan = read(path);
                        if (plan != null) {
                            plans.add(plan);
                        }
                    });
        } catch (IOException exception) {
            BetterElytraFlight.LOGGER.warn("Could not list plans in {}", DIR, exception);
        }
        plans.sort(Comparator.comparing(RoutePlan::displayName, String.CASE_INSENSITIVE_ORDER));
        return plans;
    }

    public static boolean saveNamed(RoutePlan plan) {
        String name = plan.displayName().trim();
        if (name.isEmpty()) {
            return false;
        }
        String candidate = name;
        int suffix = 2;
        while (true) {
            String safe = candidate.replaceAll("[\\\\/:*?\"<>|]", "_");
            Path target = DIR.resolve(safe + ".json");
            if (!Files.exists(target)) {
                plan.name = candidate;
                return write(target, plan);
            }
            RoutePlan existing = read(target);
            if (existing != null && sameRoute(existing, plan)) {
                plan.name = candidate;
                return write(target, plan);
            }
            candidate = name + " (" + suffix + ")";
            suffix++;
            if (suffix > 999) {
                plan.name = candidate;
                return write(DIR.resolve(candidate.replaceAll("[\\\\/:*?\"<>|]", "_") + ".json"), plan);
            }
        }
    }

    private static boolean sameRoute(RoutePlan left, RoutePlan right) {
        if (!java.util.Objects.equals(left.departure, right.departure)
                || !java.util.Objects.equals(left.arrival, right.arrival)
                || !java.util.Objects.equals(left.arrivalRunwayId, right.arrivalRunwayId)
                || !java.util.Objects.equals(left.arrivalEndId, right.arrivalEndId)) {
            return false;
        }
        List<String> leftNavaids = left.navaids == null ? List.of() : left.navaids;
        List<String> rightNavaids = right.navaids == null ? List.of() : right.navaids;
        return leftNavaids.equals(rightNavaids);
    }

    public static RoutePlan byName(String name) {
        for (RoutePlan plan : list()) {
            if (plan.displayName().equals(name)) {
                return plan;
            }
        }
        return null;
    }

    public static boolean deleteNamed(String name) {
        String safe = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        try {
            return Files.deleteIfExists(DIR.resolve(safe + ".json"));
        } catch (IOException exception) {
            BetterElytraFlight.LOGGER.warn("Could not delete plan {}", name, exception);
            return false;
        }
    }

    private static RoutePlan read(Path path) {
        if (!Files.exists(path)) {
            return null;
        }
        try {
            RoutePlan plan = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), RoutePlan.class);
            if (plan != null && plan.navaids == null) {
                plan.navaids = new ArrayList<>();
            }
            return plan;
        } catch (Exception exception) {
            BetterElytraFlight.LOGGER.warn("Could not read plan {}", path, exception);
            return null;
        }
    }

    private static boolean write(Path path, RoutePlan plan) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(plan), StandardCharsets.UTF_8);
            return true;
        } catch (IOException exception) {
            BetterElytraFlight.LOGGER.warn("Could not write plan {}", path, exception);
            return false;
        }
    }
}
