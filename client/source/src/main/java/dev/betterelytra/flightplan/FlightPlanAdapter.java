package dev.betterelytra.flightplan;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.integration.FlightAssistantControlBridge;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Converts our airport/navaid route into FlightAssistant's FlightPlan structure
 * so the existing autopilot / HUD keeps working without exposing FA's old FMS UI.
 */
public final class FlightPlanAdapter {
    private FlightPlanAdapter() {
    }

    public static boolean activate(RoutePlan plan) {
        if (plan == null || !plan.referencesValidData(NavDataStore.data())) {
            return false;
        }
        Object planComputer = FlightAssistantControlBridge.planComputer();
        if (planComputer == null) {
            BetterElytraFlight.LOGGER.warn("FlightAssistant flight plan computer is not ready");
            return false;
        }
        try {
            NavData data = NavDataStore.data();
            NavData.Airport departure = data.airport(plan.departure);
            NavData.Airport arrival = data.airport(plan.arrival);

            Class<?> departureClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$DepartureData");
            Class<?> waypointClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$EnrouteWaypoint");
            Class<?> activeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$EnrouteWaypoint$Active");
            Class<?> arrivalClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$ArrivalData");
            Class<?> planClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$FlightPlan");
            Class<?> minimumsClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$ArrivalData$MinimumsType");

            Object departureData = departureClass.getConstructor(int.class, int.class, int.class, float.class)
                    .newInstance(departure.x, departure.z, departure.elevation, departure.takeoffThrust);

            List<Object> waypoints = new ArrayList<>();
            int waypointIndex = 0;
            int lastNavaidAltitude = Integer.MIN_VALUE;
            for (String navaidId : plan.navaids) {
                NavData.Navaid navaid = data.navaid(navaidId);
                if (navaid == null) {
                    continue;
                }
                Object active = waypointIndex == 0
                        ? Enum.valueOf(activeClass.asSubclass(Enum.class), "TARGET")
                        : null;
                // Navaids now only carry position + altitude: speed 0 keeps the thrust-only
                // phases (climb/cruise/descent) free of a speed target; the synthetic approach
                // fix below carries the airport's approach speed instead.
                waypoints.add(waypointClass
                        .getConstructor(int.class, int.class, int.class, int.class, activeClass, UUID.class)
                        .newInstance(navaid.x, navaid.z, navaid.altitude, 0, active, UUID.randomUUID()));
                lastNavaidAltitude = navaid.altitude;
                waypointIndex++;
            }

            // FA's phase machine needs a final enroute target before the arrival data.
            // Without it, passing the last user-selected navaid leaves no target and
            // the autopilot/auto-thrust lose their modes. Append a synthetic final
            // approach fix slightly before the airport instead of using the airport
            // itself: approach/localizer math divides by the leg length, and a
            // zero-length final leg produces NaN and faults the pitch computer.
            double lastX = departure.x;
            double lastZ = departure.z;
            if (!waypoints.isEmpty()) {
                Object last = waypoints.get(waypoints.size() - 1);
                lastX = (Integer) waypointClass.getMethod("getCoordinatesX").invoke(last);
                lastZ = (Integer) waypointClass.getMethod("getCoordinatesZ").invoke(last);
            }
            double dx = arrival.x - lastX;
            double dz = arrival.z - lastZ;
            double distance = Math.hypot(dx, dz);
            if (distance < 1.0) {
                dx = 1.0;
                dz = 0.0;
                distance = 1.0;
            }
            double approachDistance = Math.min(100.0, Math.max(10.0, distance * 0.35));
            int fixX = (int) Math.round(arrival.x - dx / distance * approachDistance);
            int fixZ = (int) Math.round(arrival.z - dz / distance * approachDistance);
            if (fixX == arrival.x && fixZ == arrival.z) {
                fixX = arrival.x - 10;
            }
            waypoints.add(waypointClass
                    .getConstructor(int.class, int.class, int.class, int.class, activeClass, UUID.class)
                    .newInstance(fixX, fixZ,
                            lastNavaidAltitude == Integer.MIN_VALUE
                                    ? arrival.elevation + 60
                                    : lastNavaidAltitude,
                            arrival.approachSpeedOrDefault(),
                            null, UUID.randomUUID()));

            Object minimums = Enum.valueOf(minimumsClass.asSubclass(Enum.class), "ABSOLUTE");
            Object arrivalData = arrivalClass
                    .getConstructor(int.class, int.class, int.class, float.class, int.class, minimumsClass, int.class, int.class)
                    .newInstance(arrival.x, arrival.z, arrival.elevation, arrival.landingThrust, 0, minimums, 0, 0);

            Object flightPlan = planClass.getConstructor(departureClass, List.class, arrivalClass)
                    .newInstance(departureData, waypoints, arrivalData);
            planComputer.getClass().getMethod("load", planClass).invoke(planComputer, flightPlan);
            BetterElytraFlight.LOGGER.info("Activated route plan {}: {} -> {} -> {} (approach {} m/s)",
                    plan.displayName(), plan.departure, plan.navaids, plan.arrival,
                    arrival.approachSpeedOrDefault());
            return true;
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not convert route plan to FlightAssistant plan", throwable);
            return false;
        }
    }

    /**
     * Builds a straight-in ILS-style approach for the arrival airport:
     * outer and inner fixes on the extended runway centerline, both with the
     * configured glideslope altitude, then the airport as arrival data.
     */
    public static boolean activateIls(RoutePlan plan, IlsApproach approach) {
        if (plan == null || approach == null) {
            return false;
        }
        Object planComputer = FlightAssistantControlBridge.planComputer();
        if (planComputer == null) {
            BetterElytraFlight.LOGGER.warn("FlightAssistant flight plan computer is not ready");
            return false;
        }
        try {
            NavData data = NavDataStore.data();
            NavData.Airport departure = data.airport(plan.departure);
            if (departure == null) {
                return false;
            }
            Class<?> departureClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$DepartureData");
            Class<?> waypointClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$EnrouteWaypoint");
            Class<?> activeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$EnrouteWaypoint$Active");
            Class<?> arrivalClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$ArrivalData");
            Class<?> planClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$FlightPlan");
            Class<?> minimumsClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$ArrivalData$MinimumsType");

            Object departureData = departureClass.getConstructor(int.class, int.class, int.class, float.class)
                    .newInstance(departure.x, departure.z, departure.elevation, departure.takeoffThrust);

            // Fixed real-ILS-like profile for every runway: one 3° line,
            // outer at 400 blocks, inner at 100, threshold crossing height 5.
            double headingRadians = Math.toRadians(approach.heading());
            double forwardX = Math.sin(headingRadians);
            double forwardZ = -Math.cos(headingRadians);
            int outerDistance = IlsProfile.OUTER_DISTANCE;
            int innerDistance = IlsProfile.INNER_DISTANCE;
            int outerX = (int) Math.round(approach.thresholdX() - forwardX * outerDistance);
            int outerZ = (int) Math.round(approach.thresholdZ() - forwardZ * outerDistance);
            int innerX = (int) Math.round(approach.thresholdX() - forwardX * innerDistance);
            int innerZ = (int) Math.round(approach.thresholdZ() - forwardZ * innerDistance);
            int outerAltitude = (int) Math.round(IlsProfile.altitude(approach, outerDistance));
            int innerAltitude = (int) Math.round(IlsProfile.altitude(approach, innerDistance));

            Object target = Enum.valueOf(activeClass.asSubclass(Enum.class), "TARGET");
            int approachSpeed = approach.approachSpeed();
            List<Object> waypoints = new ArrayList<>();
            waypoints.add(waypointClass.getConstructor(int.class, int.class, int.class, int.class, activeClass, UUID.class)
                    .newInstance(outerX, outerZ, outerAltitude, approachSpeed, target, UUID.randomUUID()));
            waypoints.add(waypointClass.getConstructor(int.class, int.class, int.class, int.class, activeClass, UUID.class)
                    .newInstance(innerX, innerZ, innerAltitude, approachSpeed, null, UUID.randomUUID()));

            Object minimums = Enum.valueOf(minimumsClass.asSubclass(Enum.class), "ABSOLUTE");
            Object arrivalData = arrivalClass
                    .getConstructor(int.class, int.class, int.class, float.class, int.class, minimumsClass, int.class, int.class)
                    .newInstance(approach.thresholdX(), approach.thresholdZ(),
                            approach.elevation(),
                            approach.landingThrust(), approach.decisionHeight(), minimums,
                            approach.elevation() + approach.decisionHeight() + 100, 0);

            Object flightPlan = planClass.getConstructor(departureClass, List.class, arrivalClass)
                    .newInstance(departureData, waypoints, arrivalData);
            planComputer.getClass().getMethod("load", planClass).invoke(planComputer, flightPlan);
            BetterElytraFlight.LOGGER.info("Armed ILS for {} heading {} glideslope {} (fixed) DH {} (approach {} m/s)",
                    approach.label(), approach.heading(), IlsProfile.GLIDESLOPE_DEGREES,
                    approach.decisionHeight(),
                    approachSpeed);
            return true;
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not build ILS plan", throwable);
            return false;
        }
    }

    public static void clear() {
        Object planComputer = FlightAssistantControlBridge.planComputer();
        if (planComputer == null) {
            return;
        }
        try {
            Class<?> departureClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$DepartureData");
            Class<?> arrivalClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$ArrivalData");
            Class<?> planClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$FlightPlan");
            Class<?> minimumsClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$ArrivalData$MinimumsType");
            Object departure = departureClass.getConstructor(int.class, int.class, int.class, float.class)
                    .newInstance(0, 0, 0, 0.0f);
            Object minimums = Enum.valueOf(minimumsClass.asSubclass(Enum.class), "ABSOLUTE");
            Object arrival = arrivalClass
                    .getConstructor(int.class, int.class, int.class, float.class, int.class, minimumsClass, int.class, int.class)
                    .newInstance(0, 0, 0, 0.0f, 0, minimums, 0, 0);
            Object flightPlan = planClass.getConstructor(departureClass, List.class, arrivalClass)
                    .newInstance(departure, new ArrayList<>(), arrival);
            planComputer.getClass().getMethod("load", planClass).invoke(planComputer, flightPlan);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not clear FlightAssistant plan", throwable);
        }
    }
}
