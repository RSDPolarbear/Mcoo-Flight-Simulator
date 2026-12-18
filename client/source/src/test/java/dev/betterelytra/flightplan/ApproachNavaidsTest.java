package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApproachNavaidsTest {
    private static NavData dataWithBothEndsBound() {
        NavData data = new NavData();
        NavData.Airport airport = new NavData.Airport("JXS", "Jinxi", -1637, 669, -61);
        airport.approachSpeed = 25;
        NavData.Runway runway = new NavData.Runway(0, 3.0f, 8);
        runway.id = "R1";
        runway.name = "09/27";
        NavData.End south = new NavData.End("南端", -1637, 769, -61, 0);
        south.id = "S";
        south.approachNavaid = "JXSS1";
        NavData.End north = new NavData.End("北端", -1637, 569, -61, 180);
        north.id = "N";
        north.approachNavaid = "JXSN1";
        runway.ends.add(south);
        runway.ends.add(north);
        airport.runways.add(runway);
        data.airports.add(airport);
        data.navaids.add(new NavData.Navaid("JXSN1", "JXSN1", -1637, 70, -21));
        data.navaids.add(new NavData.Navaid("JXSS1", "JXSS1", -1637, 1269, -21));
        return data;
    }

    private static NavData.Runway diagonalRunway() {
        NavData.Runway runway = new NavData.Runway(45, 3.0f, 10);
        runway.id = "R2";
        runway.name = "04/22";
        NavData.End a = new NavData.End("04", -1500, 1000, -61, 45);
        a.id = "A";
        a.approachNavaid = "DIAG1";
        NavData.End b = new NavData.End("22", -1400, 1100, -61, 225);
        b.id = "B";
        runway.ends.add(a);
        runway.ends.add(b);
        return runway;
    }

    @Test
    void picksTheNorthEndWhenThePilotIsNorthOfTheAirport() {
        NavData data = dataWithBothEndsBound();

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("JXS"), data, true, -1637, 500);

        assertEquals("北端", match.end().displayName());
        assertEquals("JXSN1", match.navaid().id);
        assertEquals("R1", match.runway().id);
    }

    @Test
    void picksTheSouthEndWhenThePilotIsSouthOfTheAirport() {
        NavData data = dataWithBothEndsBound();

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("JXS"), data, true, -1637, 900);

        assertEquals("南端", match.end().displayName());
        assertEquals("JXSS1", match.navaid().id);
    }

    @Test
    void exactTieKeepsTheFirstEnd() {
        NavData data = dataWithBothEndsBound();

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("JXS"), data, true, -1637, 669);

        assertEquals("南端", match.end().displayName());
        assertEquals("JXSS1", match.navaid().id);
    }

    @Test
    void withoutAPlayerPositionTheFirstEndIsUsed() {
        NavData data = dataWithBothEndsBound();

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("JXS"), data, false, 0, 0);

        assertEquals("南端", match.end().displayName());
        assertEquals("JXSS1", match.navaid().id);
    }

    @Test
    void airportWithoutRunwayFallsBackToManualSelection() {
        NavData data = new NavData();
        data.airports.add(new NavData.Airport("CSD", "Spawn", -114, 0, -61));

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("CSD"), data, true, 0, 0);

        assertNull(match.end());
        assertNull(match.navaid());
        assertNull(match.runway());
        assertFalse(match.hasEnd());
        assertFalse(match.hasNavaid());
    }

    @Test
    void unboundEndFallsBackToManualSelection() {
        NavData data = new NavData();
        NavData.Airport airport = new NavData.Airport("JXS", "Jinxi", -1637, 669, -61);
        NavData.Runway runway = new NavData.Runway(0, 3.0f, 8);
        runway.id = "R1";
        runway.ends.add(new NavData.End("南端", -1637, 769, -61, 0));
        airport.runways.add(runway);
        data.airports.add(airport);

        ApproachNavaids.Match match = ApproachNavaids.resolve(airport, data, true, -1637, 900);

        assertTrue(match.hasEnd());
        assertTrue(match.hasRunway());
        assertFalse(match.hasNavaid());
        assertNull(match.navaid());
    }

    @Test
    void bindingToAMissingNavaidIsIgnored() {
        NavData data = dataWithBothEndsBound();
        data.navaids.removeIf(navaid -> "JXSS1".equals(navaid.id));

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("JXS"), data, true, -1637, 900);

        assertTrue(match.hasEnd());
        assertFalse(match.hasNavaid());
    }

    @Test
    void bindingIsTrimmedBeforeLookup() {
        NavData data = dataWithBothEndsBound();
        data.airport("JXS").runways.get(0).ends.get(1).approachNavaid = "  JXSN1  ";

        ApproachNavaids.Match match = ApproachNavaids.resolve(
                data.airport("JXS"), data, true, -1637, 500);

        assertEquals("JXSN1", match.navaid().id);
    }

    @Test
    void missingDataObjectStillReportsTheSelectedEnd() {
        NavData data = dataWithBothEndsBound();

        ApproachNavaids.Match match = ApproachNavaids.resolve(data.airport("JXS"), null, true, -1637, 500);

        assertEquals("北端", match.end().displayName());
        assertNull(match.navaid());
    }

    @Test
    void routeSelectionUsesTheLastWaypoint() {
        NavData data = dataWithBothEndsBound();
        NavData.Navaid northWaypoint = data.navaid("JXSN1");

        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                data.airport("JXS"), data, northWaypoint, data.airport("CSD"));

        assertEquals("北端", match.end().displayName());
        assertEquals("JXSN1", match.navaid().id);
    }

    @Test
    void routeSelectionPrefersTheWaypointOverTheDepartureAirport() {
        NavData data = dataWithBothEndsBound();
        NavData.Airport departure = new NavData.Airport("CSD", "Spawn", -1637, 1200, 64);

        // The departure airport is far south, but the last selected waypoint is north: the
        // waypoint must decide which end is flown.
        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                data.airport("JXS"), data, data.navaid("JXSN1"), departure);

        assertEquals("北端", match.end().displayName());
        assertEquals("JXSN1", match.navaid().id);
    }

    @Test
    void routeSelectionUsesTheDepartureAirportWithoutWaypoints() {
        NavData data = dataWithBothEndsBound();
        NavData.Airport departure = new NavData.Airport("CSD", "Spawn", -1637, 1200, 64);

        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                data.airport("JXS"), data, null, departure);

        assertEquals("南端", match.end().displayName());
        assertEquals("JXSS1", match.navaid().id);
    }

    @Test
    void routeSelectionFallsBackToTheFirstEndWithoutAnyRoutePoint() {
        NavData data = dataWithBothEndsBound();

        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                data.airport("JXS"), data, null, null);

        assertEquals("南端", match.end().displayName());
        assertEquals("JXSS1", match.navaid().id);
    }

    @Test
    void routeSelectionOfAnAirportWithoutRunwayIsNull() {
        NavData data = dataWithBothEndsBound();
        data.airports.add(new NavData.Airport("PLN", "Plain", -800, 400, 64));

        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                data.airport("PLN"), data, data.navaid("JXSN1"), data.airport("CSD"));

        assertNull(match.end());
        assertNull(match.navaid());
    }

    @Test
    void nearestEndSearchesEveryRunway() {
        NavData data = dataWithBothEndsBound();
        NavData.Airport airport = data.airport("JXS");
        airport.runways.add(diagonalRunway());
        data.navaids.add(new NavData.Navaid("DIAG1", "DIAG1", -1500, 1000, 300));

        ApproachNavaids.Match match = ApproachNavaids.resolve(airport, data, true, -1500, 1000);

        assertEquals("R2", match.runway().id);
        assertEquals("04", match.end().displayName());
        assertEquals("DIAG1", match.navaid().id);
    }

    @Test
    void boundNavaidWinsOverAHostileNearestEndAcrossRunways() {
        NavData data = dataWithBothEndsBound();
        NavData.Airport airport = data.airport("JXS");
        airport.runways.add(diagonalRunway());
        data.navaids.add(new NavData.Navaid("DIAG1", "DIAG1", -1637, 900, 300));
        NavData.Navaid last = data.navaid("DIAG1");
        // The waypoint sits closer to the south end, but it is bound to the diagonal runway.
        ApproachNavaids.Match match = ApproachNavaids.resolveForRoute(
                airport, data, last, null);

        assertEquals("R2", match.runway().id);
        assertEquals("04", match.end().displayName());
        assertEquals("DIAG1", match.navaid().id);
    }

    @Test
    void explicitSelectionBeatsTheRouteEnd() {
        NavData data = dataWithBothEndsBound();
        NavData.Airport airport = data.airport("JXS");

        ApproachNavaids.Match match = ApproachNavaids.resolveForChart(
                airport, data, "R1", "N", data.navaid("JXSS1"), null);

        assertEquals("北端", match.end().displayName());
        assertEquals("JXSN1", match.navaid().id);
    }
}
