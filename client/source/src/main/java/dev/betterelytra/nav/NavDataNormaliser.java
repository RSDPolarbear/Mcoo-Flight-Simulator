package dev.betterelytra.nav;

import dev.betterelytra.BetterElytraFlight;

import java.util.HashSet;
import java.util.Set;

/**
 * Validates and clamps a freshly parsed {@link NavData}. Kept separate from
 * {@link NavDataStore} so the rules can be unit-tested without the Fabric runtime.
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
                if (airport.runway != null) {
                    airport.runway.glideslope = Math.max(1.0f, Math.min(6.0f, airport.runway.glideslope));
                    airport.runway.decisionHeight = clamp(airport.runway.decisionHeight, 0, 500);
                    if (airport.runway.ends != null && !airport.runway.ends.isEmpty()) {
                        for (NavData.End end : airport.runway.ends) {
                            if (end == null) {
                                continue;
                            }
                            end.x = clampCoord(end.x);
                            end.z = clampCoord(end.z);
                            end.elevation = clamp(end.elevation, -1024, 8192);
                            end.approachNavaid = blankToNull(end.approachNavaid);
                        }
                        for (int i = 0; i < airport.runway.ends.size(); i++) {
                            NavData.End end = airport.runway.ends.get(i);
                            if (end == null) {
                                continue;
                            }
                            if (end.heading != null) {
                                end.heading = snapCardinal(end.heading);
                            } else if (airport.runway.ends.size() > 1) {
                                NavData.End other = airport.runway.ends.get((i + 1) % airport.runway.ends.size());
                                if (other != null && (other.x != end.x || other.z != end.z)) {
                                    int rawHeading = (int) Math.round(Math.toDegrees(Math.atan2(
                                            other.x - end.x, -(other.z - end.z))));
                                    end.heading = snapCardinal(rawHeading);
                                } else {
                                    end.heading = snapCardinal(airport.runway.heading);
                                }
                            } else {
                                end.heading = snapCardinal(airport.runway.heading);
                            }
                        }
                    } else {
                        airport.runway.heading = snapCardinal(airport.runway.heading);
                    }
                }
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

    private static int snapCardinal(int heading) {
        return Math.floorMod(Math.round(heading / 90.0f) * 90, 360);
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
