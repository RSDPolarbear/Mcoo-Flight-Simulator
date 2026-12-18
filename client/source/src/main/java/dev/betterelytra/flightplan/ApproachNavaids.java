package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;

/**
 * Picks the runway end the pilot is approaching and resolves the navaid bound to it.
 *
 * <p>The flight-plan chart appends that navaid as the last plan waypoint, so the pilot no
 * longer has to pick the final approach point by hand. All runways of the arrival airport are
 * searched. Everything here is pure data logic (no Minecraft classes) so it can be unit-tested.</p>
 */
public final class ApproachNavaids {
    private ApproachNavaids() {
    }

    /**
     * One runway/end/binding triple. {@code end} is null when the airport has no runway ends;
     * {@code navaid} is null when the end exists but has no usable binding.
     */
    public record Match(NavData.Runway runway, NavData.End end, NavData.Navaid navaid) {
        public boolean hasRunway() {
            return this.runway != null;
        }

        public boolean hasEnd() {
            return this.end != null;
        }

        public boolean hasNavaid() {
            return this.navaid != null;
        }
    }

    /**
     * @param useNearest true when a live player/vehicle position is available; false falls
     *                   back to the first (editor order) runway end.
     */
    public static Match resolve(NavData.Airport arrival, NavData data, boolean useNearest, double x, double z) {
        RunwaySelection.Candidate candidate = useNearest
                ? RunwaySelection.nearestEnd(arrival, x, z)
                : RunwaySelection.firstEnd(arrival);
        return match(candidate, data);
    }

    /** Resolves an explicitly selected landing runway end (saved in the plan). */
    public static Match resolveSelected(NavData.Airport arrival, NavData data,
                                        String runwayId, String endId) {
        return match(RunwaySelection.explicit(arrival, runwayId, endId), data);
    }

    /**
     * Resolves the runway end from the route rather than from the live player position: the end
     * bound to (or nearest to) the last waypoint the pilot selected before the arrival airport
     * wins. Without a selected waypoint the departure airport is used (direct airport-to-airport
     * plans), and only when the route has neither does it fall back to the first end in editor
     * order.
     */
    public static Match resolveForRoute(NavData.Airport arrival, NavData data,
                                        NavData.Navaid lastWaypoint, NavData.Airport departure) {
        return match(RunwaySelection.fromRoute(arrival, lastWaypoint, departure), data);
    }

    /**
     * Chart rule: an explicit landing end saved in the draft wins; otherwise fall back to the
     * route-based choice (binding of the last waypoint, then nearest end, departure, first end).
     */
    public static Match resolveForChart(NavData.Airport arrival, NavData data,
                                        String runwayId, String endId,
                                        NavData.Navaid lastWaypoint, NavData.Airport departure) {
        RunwaySelection.Candidate explicit = RunwaySelection.explicit(arrival, runwayId, endId);
        if (explicit != null) {
            return match(explicit, data);
        }
        return resolveForRoute(arrival, data, lastWaypoint, departure);
    }

    /**
     * Nearest runway-end threshold to the given world position (ties keep the earlier end),
     * or null when the airport has no ends.
     */
    public static NavData.End nearestEnd(NavData.Airport arrival, double x, double z) {
        RunwaySelection.Candidate candidate = RunwaySelection.nearestEnd(arrival, x, z);
        return candidate == null ? null : candidate.end();
    }

    private static Match match(RunwaySelection.Candidate candidate, NavData data) {
        if (candidate == null || candidate.end() == null) {
            return new Match(null, null, null);
        }
        NavData.End end = candidate.end();
        String id = end.approachNavaid == null ? null : end.approachNavaid.trim();
        NavData.Navaid navaid = id == null || id.isEmpty() || data == null ? null : data.navaid(id);
        return new Match(candidate.runway(), end, navaid);
    }
}
