package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoutePlanTest {
    @Test
    void copyKeepsTheExplicitLandingEnd() {
        RoutePlan plan = new RoutePlan();
        plan.name = "test";
        plan.departure = "CSD";
        plan.arrival = "JXS";
        plan.navaids = List.of("JXS04");
        plan.arrivalRunwayId = "R2";
        plan.arrivalEndId = "E04";

        RoutePlan copy = plan.copy();

        assertEquals("R2", copy.arrivalRunwayId);
        assertEquals("E04", copy.arrivalEndId);
        assertTrue(copy.hasLandingEnd());
        copy.clearLandingEnd();
        assertFalse(copy.hasLandingEnd());
        assertNull(copy.arrivalRunwayId);
        assertNull(copy.arrivalEndId);
        assertEquals("R2", plan.arrivalRunwayId, "clearing the copy must not touch the original");
    }

    @Test
    void oldPlansWithoutLandingEndStillValidate() {
        RoutePlan plan = new RoutePlan();
        plan.departure = "CSD";
        plan.arrival = "JXS";
        plan.navaids = List.of();

        NavData data = new NavData();
        data.airports.add(new NavData.Airport("CSD", "CSD", 0, 0, 0));
        data.airports.add(new NavData.Airport("JXS", "JXS", 0, 0, 0));

        assertFalse(plan.hasLandingEnd());
        assertTrue(plan.referencesValidData(data));
    }

    @Test
    void aMissingExplicitEndDoesNotInvalidateTheRoute() {
        RoutePlan plan = new RoutePlan();
        plan.departure = "CSD";
        plan.arrival = "JXS";
        plan.navaids = List.of();
        plan.arrivalRunwayId = "R404";
        plan.arrivalEndId = "E404";

        NavData data = new NavData();
        data.airports.add(new NavData.Airport("CSD", "CSD", 0, 0, 0));
        data.airports.add(new NavData.Airport("JXS", "JXS", 0, 0, 0));

        assertTrue(plan.referencesValidData(data),
                "old or stale landing-end ids must fall back to automatic selection, not break the plan");
    }
}
