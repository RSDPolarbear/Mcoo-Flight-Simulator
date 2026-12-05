package dev.betterelytra.flightplan;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.nav.NavDataStore;

import java.util.List;

public final class PlanManager {
    private static RoutePlan current;

    private PlanManager() {
    }

    public static void loadCurrent() {
        current = PlanStore.loadCurrent();
        if (current != null && !current.referencesValidData(NavDataStore.data())) {
            BetterElytraFlight.LOGGER.warn("Current route plan references missing navdata; keeping it for editing");
        }
    }

    public static RoutePlan current() {
        return current;
    }

    public static void setCurrent(RoutePlan plan) {
        current = plan == null ? null : plan.copy();
        if (current == null) {
            PlanStore.clearCurrent();
        } else {
            PlanStore.saveCurrent(current);
        }
    }

    public static boolean activateCurrent() {
        if (current == null) {
            return false;
        }
        return FlightPlanAdapter.activate(current);
    }

    public static boolean saveCurrent() {
        if (current == null) {
            return false;
        }
        current.name = current.displayName();
        return PlanStore.saveNamed(current);
    }

    public static boolean saveAs(String name) {
        if (current == null) {
            return false;
        }
        current.name = name;
        PlanStore.saveCurrent(current);
        return PlanStore.saveNamed(current);
    }

    public static boolean loadNamed(String name) {
        RoutePlan plan = PlanStore.byName(name);
        if (plan == null) {
            return false;
        }
        setCurrent(plan);
        if (plan.referencesValidData(NavDataStore.data())) {
            FlightPlanAdapter.activate(plan);
        }
        return true;
    }

    public static boolean deleteNamed(String name) {
        return PlanStore.deleteNamed(name);
    }

    public static List<RoutePlan> savedPlans() {
        return PlanStore.list();
    }

    public static void clear() {
        current = null;
        PlanStore.clearCurrent();
        FlightPlanAdapter.clear();
    }
}
