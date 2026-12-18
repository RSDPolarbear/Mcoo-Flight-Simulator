package dev.betterelytra.nav;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavDataNormaliserTest {
    private static final Gson GSON = new Gson();

    private static NavData parse(String json) {
        return NavDataNormaliser.normalise(GSON.fromJson(json, NavData.class));
    }

    @Test
    void legacyNavaidSpeedIsIgnored() {
        NavData data = parse("""
                {
                  "airports": [],
                  "navaids": [
                    { "id": "JXSN1", "name": "JXSN1", "x": -1637, "z": 70, "altitude": 120, "speed": 15 }
                  ]
                }
                """);

        NavData.Navaid navaid = data.navaid("JXSN1");
        assertNotNull(navaid);
        assertEquals(120, navaid.altitude);
        assertEquals(-1637, navaid.x);
    }

    @Test
    void legacyRunwayIsMigratedIntoTheRunwayList() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runway": { "heading": 0, "ends": [
                        { "name": "北端", "x": 0, "z": -100, "elevation": -61, "heading": 180 }
                      ] } }
                  ],
                  "navaids": []
                }
                """);

        NavData.Airport airport = data.airport("JXS");
        assertNotNull(airport);
        assertNull(airport.runway, "legacy runway must not remain after normalisation");
        assertEquals(1, airport.runways.size());
        NavData.Runway runway = airport.runways.get(0);
        assertEquals("R1", runway.id);
        assertEquals(1, runway.ends.size());
        assertEquals("E1", runway.ends.get(0).id);
        assertEquals(15, airport.approachSpeed);
        assertEquals(15, airport.approachSpeedOrDefault());
        assertNull(runway.ends.get(0).approachNavaid);
        assertNull(runway.name);
    }

    @Test
    void newApproachFieldsAreKeptAndTrimmed() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "approachSpeed": 25,
                      "runways": [ { "id": " R9 ", "name": " 09/27 ", "heading": 0, "ends": [
                        { "id": " E9 ", "name": "北端", "x": 0, "z": -100, "elevation": -61, "heading": 180,
                          "approachNavaid": "  JXSN1  " }
                      ] } ] }
                  ],
                  "navaids": [ { "id": "JXSN1", "name": "JXSN1", "x": 0, "z": 200, "altitude": 120 } ]
                }
                """);

        NavData.Airport airport = data.airport("JXS");
        assertEquals(25, airport.approachSpeed);
        assertEquals(25, airport.approachSpeedOrDefault());
        NavData.Runway runway = airport.runways.get(0);
        assertEquals("R9", runway.id);
        assertEquals("09/27", runway.name);
        assertEquals("E9", runway.ends.get(0).id);
        assertEquals("JXSN1", runway.ends.get(0).approachNavaid);
    }

    @Test
    void approachSpeedIsClampedAndZeroFallsBackToFifteen() {
        assertEquals(15, parse(airportWithApproachSpeed("0")).airport("JXS").approachSpeed);
        assertEquals(15, parse(airportWithApproachSpeed("-5")).airport("JXS").approachSpeed);
        assertEquals(100, parse(airportWithApproachSpeed("150")).airport("JXS").approachSpeed);
        assertEquals(1, parse(airportWithApproachSpeed("1")).airport("JXS").approachSpeed);
    }

    @Test
    void blankApproachNavaidBecomesNull() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runways": [ { "ends": [
                        { "name": "北端", "x": 0, "z": -100, "elevation": -61, "heading": 180,
                          "approachNavaid": "   " }
                      ] } ] }
                  ],
                  "navaids": []
                }
                """);

        assertNull(data.airport("JXS").runways.get(0).ends.get(0).approachNavaid);
    }

    @Test
    void duplicateIdsAreDropped() {
        NavData data = parse("""
                {
                  "airports": [],
                  "navaids": [
                    { "id": "JXSN1", "name": "A", "x": 0, "z": 0, "altitude": 100 },
                    { "id": "JXSN1", "name": "B", "x": 5, "z": 5, "altitude": 110 }
                  ]
                }
                """);

        assertEquals(1, data.navaids.size());
        assertEquals("A", data.navaids.get(0).name);
        assertNotNull(data.navaid("JXSN1"));
    }

    @Test
    void diagonalHeadingsAreNotSnapped() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runways": [ { "name": "斜向", "heading": 37, "ends": [
                        { "name": "04", "x": 100, "z": 100, "elevation": -61, "heading": 45 },
                        { "name": "22", "x": 0, "z": 0, "elevation": -61, "heading": 225 }
                      ] } ] }
                  ],
                  "navaids": []
                }
                """);

        NavData.Runway runway = data.airport("JXS").runways.get(0);
        assertEquals(37, runway.heading);
        assertEquals(45, runway.ends.get(0).heading);
        assertEquals(225, runway.ends.get(1).heading);

        NavData wrapped = parse(airportWithRunwayHeading("360", "").replace("\"ends\": []",
                "\"ends\": [ { \"name\": \"A\", \"x\": 0, \"z\": 0, \"heading\": 360 },"
                        + " { \"name\": \"B\", \"x\": 10, \"z\": 10, \"heading\": -45 } ]"));
        assertEquals(0, wrapped.airport("JXS").runways.get(0).heading);
        assertEquals(0, wrapped.airport("JXS").runways.get(0).ends.get(0).heading);
        assertEquals(315, wrapped.airport("JXS").runways.get(0).ends.get(1).heading);
    }

    @Test
    void missingEndHeadingIsDerivedWithoutSnapping() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runways": [ { "heading": 0, "ends": [
                        { "name": "A", "x": 0, "z": 0 },
                        { "name": "B", "x": 100, "z": 100, "heading": 315 }
                      ] } ] }
                  ],
                  "navaids": []
                }
                """);

        NavData.Runway runway = data.airport("JXS").runways.get(0);
        // Direction from A (0,0) toward B (100,100) is 135 degrees; it must not become 90/180.
        assertEquals(135, runway.ends.get(0).heading);
        assertEquals(315, runway.ends.get(1).heading);
    }

    @Test
    void multipleRunwaysKeepIndependentSettingsAndGenerateIds() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runways": [
                        { "name": "09/27", "glideslope": 3.0, "decisionHeight": 8, "ends": [
                          { "name": "09", "x": 0, "z": 0, "heading": 90 },
                          { "name": "27", "x": 0, "z": 500, "heading": 270 }
                        ] },
                        { "name": "04/22", "glideslope": 5.0, "decisionHeight": 21, "ends": [
                          { "name": "04", "x": 0, "z": 0, "heading": 45 },
                          { "name": "22", "x": 300, "z": 300, "heading": 225 }
                        ] }
                      ] }
                  ],
                  "navaids": []
                }
                """);

        NavData.Airport airport = data.airport("JXS");
        assertEquals(2, airport.runways.size());
        NavData.Runway first = airport.runways.get(0);
        NavData.Runway second = airport.runways.get(1);
        assertEquals("R1", first.id);
        assertEquals("R2", second.id);
        assertEquals("09/27", first.name);
        assertEquals(8, first.decisionHeight);
        assertEquals(3.0f, first.glideslope, 0.001f);
        assertEquals("04/22", second.name);
        assertEquals(21, second.decisionHeight);
        assertEquals(5.0f, second.glideslope, 0.001f);
        assertEquals("E1", first.ends.get(0).id);
        assertEquals("E2", first.ends.get(1).id);
        assertEquals("E1", second.ends.get(0).id);
        assertEquals("E2", second.ends.get(1).id);
        assertEquals(45, second.ends.get(0).heading);
        assertEquals(225, second.ends.get(1).heading);
    }

    @Test
    void runwaysTakePriorityOverTheLegacyRunway() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runways": [ { "name": "新跑道", "ends": [
                        { "name": "A", "x": 0, "z": 0, "heading": 45 },
                        { "name": "B", "x": 10, "z": 10, "heading": 225 }
                      ] } ],
                      "runway": { "name": "旧跑道", "heading": 0, "ends": [] } }
                  ],
                  "navaids": []
                }
                """);

        NavData.Airport airport = data.airport("JXS");
        assertEquals(1, airport.runways.size());
        assertEquals("新跑道", airport.runways.get(0).name);
        assertNull(airport.runway);
    }

    @Test
    void legacyRunwayWithoutEndsKeepsItsArbitraryHeading() {
        NavData data = parse(airportWithRunwayHeading("45", ""));
        NavData.Runway runway = data.airport("JXS").runways.get(0);
        assertEquals("R1", runway.id);
        assertEquals(45, runway.heading);
        assertTrue(runway.ends.isEmpty());
    }

    @Test
    void duplicateRunwayAndEndIdsAreReplaced() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runways": [
                        { "id": "R1", "ends": [
                          { "id": "E1", "name": "A", "x": 0, "z": 0, "heading": 10 },
                          { "id": "E1", "name": "B", "x": 10, "z": 10, "heading": 190 }
                        ] },
                        { "id": "R1", "ends": [] }
                      ] }
                  ],
                  "navaids": []
                }
                """);

        NavData.Airport airport = data.airport("JXS");
        NavData.Runway first = airport.runways.get(0);
        NavData.Runway second = airport.runways.get(1);
        assertEquals("R1", first.id);
        assertFalse("R1".equals(second.id));
        assertEquals("R2", second.id);
        assertEquals("E1", first.ends.get(0).id);
        assertFalse("E1".equals(first.ends.get(1).id));
        assertEquals("E2", first.ends.get(1).id);
    }

    private static String airportWithApproachSpeed(String speed) {
        return """
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "approachSpeed": %s }
                  ],
                  "navaids": []
                }
                """.formatted(speed);
    }

    private static String airportWithRunwayHeading(String heading, String ends) {
        return """
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "runway": { "heading": %s, "ends": [%s] } }
                  ],
                  "navaids": []
                }
                """.formatted(heading, ends);
    }
}
