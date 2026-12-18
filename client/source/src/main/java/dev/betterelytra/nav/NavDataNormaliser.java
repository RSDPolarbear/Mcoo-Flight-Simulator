package dev.betterelytra.nav;

import dev.betterelytra.BetterElytraFlight;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validates and clamps a freshly parsed {@link NavData}. Kept separate from
 * {@link NavDataStore} so the rules can be unit-tested without the Fabric runtime.
 *
 * <p>Runways are stored as a list (0..N), each with arbitrary 0..359 degree headings and stable
 * ids. The legacy single {@code runway} object is migrated into the list and cleared; new files
 * only carry {@code runways}.</p>
 */
public final class NavDataNormaliser {
    private NavDataNormaliser() {
    }

    public static NavData normalise(NavData raw) {
        NavData data = NavData.empty();
        if (raw == null) {
            return data;
        }
        Set<String> airportIds = new HashSet<>();
        if (raw.airports != null) {
            for (NavData.Airport airport : raw.airports) {
                if (airport == null || airport.id == null || airport.id.isBlank()) {
                    continue;
                }
                airport.id = airport.id.trim();
                if (!airportIds.add(airport.id)) {
                    BetterElytraFlight.LOGGER.warn("Duplicate airport id '{}' ignored", airport.id);
                    continue;
                }
                airport.x = clampCoord(airport.x);
                airport.z = clampCoord(airport.z);
                airport.elevation = clamp(airport.elevation, -1024, 8192);
                airport.takeoffThrust = clamp01(airport.takeoffThrust, 1.0f);
                airport.landingThrust = clamp01(airport.landingThrust, 0.0f);
                airport.approachSpeed = clamp(airport.approachSpeed, 0, 100);
                if (airport.approachSpeed <= 0) {
                    airport.approachSpeed = 15;
                }

                List<NavData.Runway> source = new ArrayList<>();
                if (airport.runways != null) {
                    for (NavData.Runway runway : airport.runways) {
                        if (runway != null) {
                            source.add(runway);
                        }
                    }
                }
                if (source.isEmpty() && airport.runway != null) {
                    source.add(airport.runway);
                }
                List<NavData.Runway> runways = new ArrayList<>();
                Set<String> runwayIds = new HashSet<>();
                for (NavData.Runway runway : source) {
                    normaliseRunway(runway, runwayIds, airport.id);
                    runways.add(runway);
                }
                airport.runways = runways;
                // New logic only ever reads the list; do not keep a second, possibly stale copy.
                airport.runway = null;
                data.airports.add(airport);
            }
        }
        Set<String> navaidIds = new HashSet<>();
        if (raw.navaids != null) {
            for (NavData.Navaid navaid : raw.navaids) {
                if (navaid == null || navaid.id == null || navaid.id.isBlank()) {
                    continue;
                }
                navaid.id = navaid.id.trim();
                if (!navaidIds.add(navaid.id)) {
                    BetterElytraFlight.LOGGER.warn("Duplicate navaid id '{}' ignored", navaid.id);
                    continue;
                }
                navaid.x = clampCoord(navaid.x);
                navaid.z = clampCoord(navaid.z);
                navaid.altitude = clamp(navaid.altitude, -1024, 8192);
                data.navaids.add(navaid);
            }
        }
        return data;
    }

    private static void normaliseRunway(NavData.Runway runway, Set<String> usedRunwayIds, String airportId) {
        String rawId = blankToNull(runway.id);
        runway.id = claimId(runway.id, "R", usedRunwayIds);
        if (rawId != null && !rawId.equals(runway.id)) {
            BetterElytraFlight.LOGGER.warn(
                    "Duplicate runway id '{}' in airport '{}' replaced with '{}'", rawId, airportId, runway.id);
        }
        runway.name = blankToNull(runway.name);
        runway.heading = normaliseHeading(runway.heading);
        runway.glideslope = Math.max(1.0f, Math.min(6.0f, runway.glideslope));
        runway.decisionHeight = clamp(runway.decisionHeight, 0, 500);

        List<NavData.End> ends = new ArrayList<>();
        if (runway.ends != null) {
            for (NavData.End end : runway.ends) {
                if (end != null) {
                    ends.add(end);
                }
            }
        }
        Set<String> usedEndIds = new HashSet<>();
        for (int i = 0; i < ends.size(); i++) {
            NavData.End end = ends.get(i);
            String rawEndId = blankToNull(end.id);
            end.id = claimId(end.id, "E", usedEndIds);
            if (rawEndId != null && !rawEndId.equals(end.id)) {
                BetterElytraFlight.LOGGER.warn(
                        "Duplicate runway-end id '{}' on runway '{}' replaced with '{}'",
                        rawEndId, runway.id, end.id);
            }
            end.x = clampCoord(end.x);
            end.z = clampCoord(end.z);
            end.elevation = clamp(end.elevation, -1024, 8192);
            end.approachNavaid = blankToNull(end.approachNavaid);
            if (end.heading != null) {
                end.heading = normaliseHeading(end.heading);
            } else if (ends.size() > 1) {
                NavData.End other = ends.get((i + 1) % ends.size());
                if (other != null && (other.x != end.x || other.z != end.z)) {
                    int derived = (int) Math.round(Math.toDegrees(Math.atan2(
                            other.x - end.x, -(other.z - end.z))));
                    end.heading = normaliseHeading(derived);
                } else {
                    end.heading = runway.heading;
                }
            } else {
                end.heading = runway.heading;
            }
        }
        runway.ends = ends;
    }

    /** Keeps any heading in 0..359 instead of snapping it to 0/90/180/270. */
    private static int normaliseHeading(int heading) {
        return Math.floorMod(heading, 360);
    }

    private static String claimId(String raw, String prefix, Set<String> used) {
        String trimmed = blankToNull(raw);
        if (trimmed != null && used.add(trimmed)) {
            return trimmed;
        }
        int number = 1;
        while (used.contains(prefix + number)) {
            number++;
        }
        String generated = prefix + number;
        used.add(generated);
        return generated;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static int clampCoord(int value) {
        return clamp(value, -30_000_000, 30_000_000);
    }

    private static float clamp01(float value, float fallback) {
        if (value < 0.0f || value > 1.0f) {
            return fallback;
        }
        return value;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
