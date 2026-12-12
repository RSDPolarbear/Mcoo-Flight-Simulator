package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Picks the runway end the pilot is approaching and resolves the navaid bound to it.
 *
 * <p>The flight-plan chart appends that navaid as the last plan waypoint, so the pilot no
 * longer has to pick the final approach point by hand. Everything here is pure data logic
 * (no Minecraft classes) so it can be unit-tested.</p>
 */
public final class ApproachNavaids {
    private ApproachNavaids() {
    }

    /**
     * One end/binding pair. {@code end} is null when the airport has no runway ends;
     * {@code navaid} is null when the end exists but has no usable binding.
     */
    public record Match(NavData.End end, NavData.Navaid navaid) {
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
        NavData.End end = selectEnd(arrival, useNearest, x, z);
        if (end == null) {
            return new Match(null, null);
        }
        String id = end.approachNavaid;
        NavData.Navaid navaid = id == null || id.isBlank() || data == null
                ? null
                : data.navaid(id.trim());
        return new Match(end, navaid);
    }

    /**
     * Resolves the runway end from the route rather than from the live player position: the end
     * nearest to the last waypoint the pilot selected before the arrival airport wins. Without a
     * selected waypoint the departure airport is used (direct airport-to-airport plans), and only
     * when the route has neither does it fall back to the first editor-order end.
     */
    public static Match resolveForRoute(NavData.Airport arrival, NavData data,
                                        NavData.Navaid lastWaypoint, NavData.Airport departure) {
        if (lastWaypoint != null) {
            return resolve(arrival, data, true, lastWaypoint.x, lastWaypoint.z);
        }
        if (departure != null) {
            return resolve(arrival, data, true, departure.x, departure.z);
        }
        return resolve(arrival, data, false, 0.0, 0.0);
    }

    /**
     * Nearest runway-end threshold to the given world position (ties keep the earlier end),
     * or null when the airport has no ends.
     */
    public static NavData.End nearestEnd(NavData.Airport arrival, double x, double z) {
        return selectEnd(arrival, true, x, z);
    }

    private static NavData.End selectEnd(NavData.Airport arrival, boolean useNearest, double x, double z) {
        List<NavData.End> ends = ends(arrival);
        if (ends.isEmpty()) {
            return null;
        }
        if (!useNearest) {
            return ends.get(0);
        }
        NavData.End best = null;
        double bestDistance = Double.MAX_VALUE;
        for (NavData.End end : ends) {
            double dx = x - end.x;
            double dz = z - end.z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = end;
            }
        }
        return best;
    }

    private static List<NavData.End> ends(NavData.Airport arrival) {
        if (arrival == null || arrival.runway == null || arrival.runway.ends == null) {
            return List.of();
        }
        return arrival.runway.ends.stream().filter(end -> end != null).collect(Collectors.toList());
    }
}
