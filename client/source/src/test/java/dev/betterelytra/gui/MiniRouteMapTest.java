package dev.betterelytra.gui;

import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.nav.NavData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiniRouteMapTest {
    private static NavData twoAirports() {
        NavData data = new NavData();
        data.airports.add(new NavData.Airport("AAA", "Alpha", 0, 0, 64));
        data.airports.add(new NavData.Airport("BBB", "Bravo", 1000, 500, 64));
        return data;
    }

    private static RoutePlan plan(String departure, String arrival) {
        RoutePlan plan = RoutePlan.empty();
        plan.departure = departure;
        plan.arrival = arrival;
        return plan;
    }

    private static MiniRouteMap fitted(RoutePlan plan, NavData data) {
        MiniRouteMap map = new MiniRouteMap();
        map.setBounds(10, 20, MiniRouteMap.MAX_SIZE);
        map.ensureFit(plan, data, false, 0.0, 0.0);
        return map;
    }

    @Test
    void fitsThePlanIntoThePaddedViewport() {
        MiniRouteMap map = fitted(plan("AAA", "BBB"), twoAirports());

        assertEquals(500.0, map.centerX(), 1e-6);
        assertEquals(250.0, map.centerZ(), 1e-6);
        assertEquals(96.0 / 1000.0, map.scale(), 1e-9);

        // Both route ends sit exactly on the padded edges of the 110 px square.
        assertEquals(17.0, map.screenX(0), 1e-6);
        assertEquals(113.0, map.screenX(1000), 1e-6);
        assertEquals(51.0, map.screenY(0), 1e-6);
        assertEquals(99.0, map.screenY(500), 1e-6);
    }

    @Test
    void screenAndWorldProjectionAreInverse() {
        MiniRouteMap map = fitted(plan("AAA", "BBB"), twoAirports());
        for (double world : new double[]{-1637.0, 0.0, 512.5, 1000.0}) {
            assertEquals(world, map.worldX(map.screenX(world)), 1e-6);
        }
        for (double world : new double[]{-500.0, 0.0, 250.0, 900.0}) {
            assertEquals(world, map.worldZ(map.screenY(world)), 1e-9);
        }
    }

    @Test
    void unresolvablePlanFallsBackToAllNavData() {
        MiniRouteMap map = fitted(plan("MISSING", "ALSO_MISSING"), twoAirports());
        assertEquals(500.0, map.centerX(), 1e-6);
        assertEquals(250.0, map.centerZ(), 1e-6);
    }

    @Test
    void noDataFallsBackToThePilotPosition() {
        MiniRouteMap map = new MiniRouteMap();
        map.setBounds(10, 20, 110);
        map.ensureFit(null, NavData.empty(), true, 100.0, -200.0);

        assertEquals(100.0, map.centerX(), 1e-6);
        assertEquals(-200.0, map.centerZ(), 1e-6);
        // A single point keeps the minimum 256-block range instead of zooming to infinity.
        assertEquals(96.0 / 256.0, map.scale(), 1e-9);
        assertEquals(65.0, map.screenX(100.0), 1e-6);
        assertEquals(75.0, map.screenY(-200.0), 1e-6);
    }

    @Test
    void emptyWorldStaysFinite() {
        MiniRouteMap map = fitted(null, NavData.empty());
        assertEquals(0.0, map.centerX(), 0.0);
        assertEquals(0.0, map.centerZ(), 0.0);
        assertTrue(map.scale() > 0.0);
        assertTrue(Double.isFinite(map.screenX(0.0)));
        assertTrue(Double.isFinite(map.screenY(0.0)));
    }

    @Test
    void draggingPansTheViewByTheDragDistanceInBlocks() {
        MiniRouteMap map = fitted(plan("AAA", "BBB"), twoAirports());
        double scale = map.scale();

        map.beginDrag(60.0, 70.0);
        map.dragTo(50.0, 60.0);

        assertEquals(500.0 + 10.0 / scale, map.centerX(), 1e-6);
        assertEquals(250.0 + 10.0 / scale, map.centerZ(), 1e-6);
        assertTrue(map.isDragging());

        map.endDrag();
        map.dragTo(0.0, 0.0);
        assertFalse(map.isDragging());
        assertEquals(500.0 + 10.0 / scale, map.centerX(), 1e-6);
    }

    @Test
    void refitOnlyHappensWhenInputsChangeSoPanSurvivesRelayout() {
        NavData data = twoAirports();
        RoutePlan plan = plan("AAA", "BBB");
        MiniRouteMap map = new MiniRouteMap();
        map.setBounds(10, 20, 110);
        map.ensureFit(plan, data, false, 0.0, 0.0);
        map.beginDrag(60.0, 70.0);
        map.dragTo(40.0, 50.0);
        map.endDrag();
        double pannedX = map.centerX();

        // Re-layout (panel scroll) calls ensureFit again with the same inputs: the view must not reset.
        map.setBounds(12, 22, 110);
        map.ensureFit(plan, data, false, 0.0, 0.0);
        assertEquals(pannedX, map.centerX(), 1e-9);

        // A genuinely different plan does refit.
        map.ensureFit(plan("AAA", "BBB"), data, false, 0.0, 0.0);
        assertEquals(500.0, map.centerX(), 1e-6);
    }

    @Test
    void gridStepIsAReadableOneTwoFiveDecade() {
        assertEquals(1000.0, MiniRouteMap.gridStep(0.02), 1e-9);
        assertEquals(100.0, MiniRouteMap.gridStep(0.2), 1e-9);
        assertEquals(50.0, MiniRouteMap.gridStep(0.5), 1e-9);
        assertEquals(10.0, MiniRouteMap.gridStep(2.0), 1e-9);
        for (double scale : new double[]{0.02, 0.031, 0.064, 0.2, 0.5, 1.0, 2.0}) {
            double step = MiniRouteMap.gridStep(scale);
            assertTrue(step * scale >= 20.0, "grid too dense at scale " + scale);
            double mantissa = step / Math.pow(10.0, Math.floor(Math.log10(step)));
            assertTrue(Math.abs(mantissa - 1.0) < 1e-9 || Math.abs(mantissa - 2.0) < 1e-9
                    || Math.abs(mantissa - 5.0) < 1e-9, "not a 1/2/5 decade: " + step);
        }
    }

    @Test
    void rangeLabelRoundsToACompactBlockSpan() {
        assertEquals("1700格", MiniRouteMap.rangeLabel(110.0 / 1718.75, 110));
        assertEquals("550格", MiniRouteMap.rangeLabel(0.2, 110));
        assertEquals("55格", MiniRouteMap.rangeLabel(2.0, 110));
    }
}
