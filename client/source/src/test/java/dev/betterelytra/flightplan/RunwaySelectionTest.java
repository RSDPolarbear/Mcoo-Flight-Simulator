package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class RunwaySelectionTest {
    private static NavData.Airport airportWithTwoRunways() {
        NavData.Airport airport = new NavData.Airport("JXS", "Jinxi", 0, 0, -61);

        NavData.Runway r1 = new NavData.Runway(90, 3.0f, 8);
        r1.id = "R1";
        r1.name = "09/27";
        NavData.End e09 = new NavData.End("09", 0, 0, -61, 90);
        e09.id = "E09";
        e09.approachNavaid = "JXS09";
        NavData.End e27 = new NavData.End("27", 0, 500, -61, 270);
        e27.id = "E27";
        e27.approachNavaid = "JXS27";
        r1.ends.add(e09);
        r1.ends.add(e27);
        airport.runways.add(r1);

        NavData.Runway r2 = new NavData.Runway(45, 5.0f, 21);
        r2.id = "R2";
        r2.name = "04/22";
        NavData.End e04 = new NavData.End("04", 100, 100, -61, 45);
        e04.id = "E04";
        e04.approachNavaid = "JXS04";
        NavData.End e22 = new NavData.End("22", 300, 300, -61, 225);
        e22.id = "E22";
        e22.approachNavaid = "JXS22";
        r2.ends.add(e04);
        r2.ends.add(e22);
        airport.runways.add(r2);
        return airport;
    }

    @Test
    void explicitSelectionResolvesByIdsWithTrimmedValues() {
        NavData.Airport airport = airportWithTwoRunways();

        RunwaySelection.Candidate candidate = RunwaySelection.explicit(airport, " R2 ", " E22 ");

        assertNotNull(candidate);
        assertEquals("R2", candidate.runway().id);
        assertEquals("22", candidate.end().displayName());
        assertEquals(225, candidate.heading());
    }

    @Test
    void missingOrUnknownExplicitSelectionReturnsNull() {
        NavData.Airport airport = airportWithTwoRunways();

        assertNull(RunwaySelection.explicit(airport, null, "E22"));
        assertNull(RunwaySelection.explicit(airport, "R2", null));
        assertNull(RunwaySelection.explicit(airport, "R2", "E99"));
        assertNull(RunwaySelection.explicit(airport, "R9", "E22"));
        assertNull(RunwaySelection.explicit(null, "R2", "E22"));
    }

    @Test
    void candidateUsesEndDataAndRunwayDecisionHeight() {
        NavData.Airport airport = airportWithTwoRunways();
        RunwaySelection.Candidate candidate = RunwaySelection.explicit(airport, "R2", "E04");

        assertEquals(100, candidate.thresholdX(airport));
        assertEquals(100, candidate.thresholdZ(airport));
        assertEquals(-61, candidate.elevation(airport));
        assertEquals(45, candidate.heading());
        assertEquals(21, candidate.decisionHeight());
        assertEquals(5.0f, candidate.glideslope(), 0.001f);
    }

    @Test
    void endCandidatesCoverEveryRunwayWhileHeadingOnlyRunwayIsIlsOnly() {
        NavData.Airport airport = new NavData.Airport("OLD", "Old", 10, 20, 64);
        NavData.Runway legacy = new NavData.Runway(37, 3.0f, 10);
        legacy.id = "R1";
        airport.runways.add(legacy);

        assertEquals(0, RunwaySelection.endCandidates(airport).size());
        List<RunwaySelection.Candidate> all = RunwaySelection.candidates(airport);
        assertEquals(1, all.size());
        assertNull(all.get(0).end());
        assertEquals(37, all.get(0).heading());
        assertEquals(10, all.get(0).thresholdX(airport));
        assertEquals(20, all.get(0).thresholdZ(airport));
        assertEquals(64, all.get(0).elevation(airport));

        NavData.Airport multi = airportWithTwoRunways();
        assertEquals(4, RunwaySelection.endCandidates(multi).size());
        assertEquals(4, RunwaySelection.candidates(multi).size());
    }

    @Test
    void routeSelectionPrefersTheBoundNavaidOverAHostileNearestEnd() {
        NavData.Airport airport = airportWithTwoRunways();
        // Positioned right on top of R1's 09 end, but bound to R2's 04 end.
        NavData.Navaid waypoint = new NavData.Navaid("JXS04", "JXS04", 0, 20, 200);

        RunwaySelection.Candidate candidate = RunwaySelection.fromRoute(airport, waypoint, null);

        assertNotNull(candidate);
        assertEquals("R2", candidate.runway().id);
        assertEquals("04", candidate.end().displayName());
    }

    @Test
    void routeSelectionFallsBackToNearestWaypointThenDeparture() {
        NavData.Airport airport = airportWithTwoRunways();
        NavData.Navaid unbound = new NavData.Navaid("WPT", "WPT", 300, 310, 200);

        RunwaySelection.Candidate byWaypoint = RunwaySelection.fromRoute(airport, unbound, null);
        assertNotNull(byWaypoint);
        assertEquals("R2", byWaypoint.runway().id);
        assertEquals("22", byWaypoint.end().displayName());

        NavData.Airport departure = new NavData.Airport("DEP", "Dep", 0, -50, 64);
        RunwaySelection.Candidate byDeparture = RunwaySelection.fromRoute(airport, null, departure);
        assertNotNull(byDeparture);
        assertEquals("R1", byDeparture.runway().id);
        assertEquals("09", byDeparture.end().displayName());
    }

    @Test
    void liveScoreFollowsTheDiagonalApproachCourse() {
        NavData.Airport airport = airportWithTwoRunways();
        // 100 blocks before the 04 threshold along a 45 degree approach course.
        double forwardX = Math.sin(Math.toRadians(45));
        double forwardZ = -Math.cos(Math.toRadians(45));
        double x = 100 - forwardX * 100;
        double z = 100 - forwardZ * 100;

        RunwaySelection.Candidate candidate = RunwaySelection.liveScore(airport, x, z, 45);

        assertNotNull(candidate);
        assertEquals("R2", candidate.runway().id);
        assertEquals("04", candidate.end().displayName());
    }

    @Test
    void headingFromKeepsArbitraryAngles() {
        assertEquals(0, RunwaySelection.headingFrom(0, 0, 0, -100));
        assertEquals(90, RunwaySelection.headingFrom(0, 0, 100, 0));
        assertEquals(135, RunwaySelection.headingFrom(0, 0, 100, 100));
        assertEquals(225, RunwaySelection.headingFrom(0, 0, -100, 100));
        assertEquals(315, RunwaySelection.headingFrom(0, 0, -100, -100));
        assertNull(RunwaySelection.headingFrom(5, 5, 5, 5));
    }

    @Test
    void labelsIncludeRunwayAndEndNames() {
        NavData.Airport airport = airportWithTwoRunways();
        NavData.Runway r1 = airport.runways.get(0);
        NavData.End end = r1.ends.get(0);

        assertEquals("09/27", RunwaySelection.runwayLabel(airport, r1));
        assertEquals("09/27 · 09", RunwaySelection.endLabel(airport, r1, end));
        assertEquals("Jinxi 09/27 · 09", RunwaySelection.describe(airport, r1, end));

        NavData.Runway unnamed = new NavData.Runway(37, 3.0f, 10);
        unnamed.id = "R9";
        assertEquals("R9", RunwaySelection.runwayLabel(unnamed, 0));
        assertEquals("R9（航向 37°）", RunwaySelection.endLabel(airport, unnamed, null));
    }

    @Test
    void boundToNavaidTrimsAndMatchesEveryRunway() {
        NavData.Airport airport = airportWithTwoRunways();

        RunwaySelection.Candidate candidate = RunwaySelection.boundToNavaid(airport, "  JXS22 ");

        assertNotNull(candidate);
        assertEquals("R2", candidate.runway().id);
        assertEquals("22", candidate.end().displayName());
        assertNull(RunwaySelection.boundToNavaid(airport, "MISSING"));
        assertNull(RunwaySelection.boundToNavaid(airport, "  "));
    }
}
