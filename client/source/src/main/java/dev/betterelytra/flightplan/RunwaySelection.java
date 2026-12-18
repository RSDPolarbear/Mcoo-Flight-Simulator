package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure runway-end selection helpers shared by the flight-plan chart, EFB and ILS controller.
 *
 * <p>All methods work on the normalised navdata model (no Minecraft classes), so the selection
 * rules can be unit-tested. Runways may have two ends or - for legacy data - only a heading.</p>
 */
public final class RunwaySelection {
    private RunwaySelection() {
    }

    /**
     * One runway plus one of its ends. {@code end} is null only for a legacy runway that has no
     * ends; such a runway uses the airport reference point and its stored heading.
     */
    public record Candidate(NavData.Runway runway, NavData.End end) {
        public boolean hasEnd() {
            return this.end != null;
        }

        public int heading() {
            if (this.end != null && this.end.heading != null) {
                return Math.floorMod(this.end.heading, 360);
            }
            return this.runway == null ? 0 : Math.floorMod(this.runway.heading, 360);
        }

        public int thresholdX(NavData.Airport airport) {
            return this.end != null ? this.end.x : airport.x;
        }

        public int thresholdZ(NavData.Airport airport) {
            return this.end != null ? this.end.z : airport.z;
        }

        public int elevation(NavData.Airport airport) {
            return this.end != null ? this.end.elevation : airport.elevation;
        }

        public int decisionHeight() {
            return this.runway == null ? 10 : this.runway.decisionHeight;
        }

        public float glideslope() {
            return this.runway == null ? 3.0f : this.runway.glideslope;
        }
    }

    /** All usable runway ends in editor order (airport runways, then each runway's ends). */
    public static List<Candidate> endCandidates(NavData.Airport airport) {
        List<Candidate> result = new ArrayList<>();
        if (airport == null || airport.runways == null) {
            return result;
        }
        for (NavData.Runway runway : airport.runways) {
            if (runway == null || runway.ends == null) {
                continue;
            }
            for (NavData.End end : runway.ends) {
                if (end != null) {
                    result.add(new Candidate(runway, end));
                }
            }
        }
        return result;
    }

    /**
     * All ILS candidates: every runway end, plus one threshold-less candidate for a legacy runway
     * that has no ends.
     */
    public static List<Candidate> candidates(NavData.Airport airport) {
        List<Candidate> result = new ArrayList<>();
        if (airport == null || airport.runways == null) {
            return result;
        }
        for (NavData.Runway runway : airport.runways) {
            if (runway == null) {
                continue;
            }
            boolean hasEnd = false;
            if (runway.ends != null) {
                for (NavData.End end : runway.ends) {
                    if (end != null) {
                        result.add(new Candidate(runway, end));
                        hasEnd = true;
                    }
                }
            }
            if (!hasEnd) {
                result.add(new Candidate(runway, null));
            }
        }
        return result;
    }

    /** Resolves a saved explicit landing end. Null when either id is missing or unknown. */
    public static Candidate explicit(NavData.Airport airport, String runwayId, String endId) {
        String wantedRunway = trimToNull(runwayId);
        String wantedEnd = trimToNull(endId);
        if (airport == null || wantedRunway == null || wantedEnd == null || airport.runways == null) {
            return null;
        }
        for (NavData.Runway runway : airport.runways) {
            if (runway == null || !wantedRunway.equals(trimToNull(runway.id)) || runway.ends == null) {
                continue;
            }
            for (NavData.End end : runway.ends) {
                if (end != null && wantedEnd.equals(trimToNull(end.id))) {
                    return new Candidate(runway, end);
                }
            }
        }
        return null;
    }

    /** First runway end whose {@code approachNavaid} equals the given navaid id. */
    public static Candidate boundToNavaid(NavData.Airport airport, String navaidId) {
        String wanted = trimToNull(navaidId);
        if (wanted == null) {
            return null;
        }
        for (Candidate candidate : endCandidates(airport)) {
            String binding = candidate.end().approachNavaid;
            if (binding != null && wanted.equals(binding.trim())) {
                return candidate;
            }
        }
        return null;
    }

    /** Nearest runway-end threshold to a world position; ties keep the earlier end. */
    public static Candidate nearestEnd(NavData.Airport airport, double x, double z) {
        Candidate best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Candidate candidate : endCandidates(airport)) {
            double dx = x - candidate.end().x;
            double dz = z - candidate.end().z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    public static Candidate firstEnd(NavData.Airport airport) {
        List<Candidate> ends = endCandidates(airport);
        return ends.isEmpty() ? null : ends.get(0);
    }

    /**
     * Route-based end selection for the chart and auto-approach navaid: the end bound to the last
     * waypoint wins; otherwise the end nearest to that waypoint, then the departure airport, then
     * the first end in editor order.
     */
    public static Candidate fromRoute(NavData.Airport arrival, NavData.Navaid lastWaypoint,
                                      NavData.Airport departure) {
        if (arrival == null) {
            return null;
        }
        if (lastWaypoint != null) {
            Candidate bound = boundToNavaid(arrival, lastWaypoint.id);
            if (bound != null) {
                return bound;
            }
            Candidate nearest = nearestEnd(arrival, lastWaypoint.x, lastWaypoint.z);
            if (nearest != null) {
                return nearest;
            }
        }
        if (departure != null) {
            Candidate nearest = nearestEnd(arrival, departure.x, departure.z);
            if (nearest != null) {
                return nearest;
            }
        }
        return firstEnd(arrival);
    }

    /**
     * Live ILS scoring across every runway end (and legacy heading-only runway): closest to the
     * aircraft wins, with a heading-alignment penalty and a penalty for already being past the
     * threshold.
     */
    public static Candidate liveScore(NavData.Airport airport, double x, double z, int playerHeading) {
        Candidate best = null;
        double bestScore = Double.MAX_VALUE;
        for (Candidate candidate : candidates(airport)) {
            int heading = candidate.heading();
            double dx = x - candidate.thresholdX(airport);
            double dz = z - candidate.thresholdZ(airport);
            double distance = Math.hypot(dx, dz);
            double alignment = Math.abs(Math.floorMod(playerHeading - heading + 180, 360) - 180);
            double forwardX = Math.sin(Math.toRadians(heading));
            double forwardZ = -Math.cos(Math.toRadians(heading));
            double along = dx * forwardX + dz * forwardZ;
            double score = distance + alignment * 4.0 + (along > 20.0 ? 1000.0 : 0.0);
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Compass heading from one world point to another (0 = north = -Z), or null when the points
     * coincide. Any integer 0..359 is kept; there is no cardinal snapping.
     */
    public static Integer headingFrom(int fromX, int fromZ, int toX, int toZ) {
        double dx = toX - fromX;
        double dz = toZ - fromZ;
        if (Math.abs(dx) < 0.01 && Math.abs(dz) < 0.01) {
            return null;
        }
        int raw = (int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)));
        return Math.floorMod(raw, 360);
    }

    public static int runwayIndex(NavData.Airport airport, NavData.Runway runway) {
        if (airport == null || airport.runways == null || runway == null) {
            return -1;
        }
        for (int index = 0; index < airport.runways.size(); index++) {
            if (airport.runways.get(index) == runway) {
                return index;
            }
        }
        return -1;
    }

    public static String runwayLabel(NavData.Runway runway, int index) {
        if (runway == null) {
            return "跑道";
        }
        if (runway.name != null && !runway.name.isBlank()) {
            return runway.name.trim();
        }
        if (runway.id != null && !runway.id.isBlank()) {
            return runway.id.trim();
        }
        return "跑道" + (index + 1);
    }

    public static String runwayLabel(NavData.Airport airport, NavData.Runway runway) {
        int index = runwayIndex(airport, runway);
        return runwayLabel(runway, index < 0 ? 0 : index);
    }

    /** Short runway/end label, e.g. {@code 09/27 · 27}; heading is shown for heading-only data. */
    public static String endLabel(NavData.Airport airport, NavData.Runway runway, NavData.End end) {
        String runwayText = runwayLabel(airport, runway);
        if (end == null) {
            int heading = runway == null ? 0 : Math.floorMod(runway.heading, 360);
            return runwayText + "（航向 " + heading + "°）";
        }
        return runwayText + " · " + end.displayName();
    }

    public static String describe(NavData.Airport airport, NavData.Runway runway, NavData.End end) {
        String airportName = airport == null ? "机场" : airport.displayName();
        return airportName + " " + endLabel(airport, runway, end);
    }

    public static String describe(NavData.Airport airport, Candidate candidate) {
        if (candidate == null) {
            return airport == null ? "机场" : airport.displayName();
        }
        return describe(airport, candidate.runway(), candidate.end());
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
