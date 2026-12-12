package dev.betterelytra.nav;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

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
    void missingApproachFieldsFallBackToDefaults() {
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
        assertEquals(15, airport.approachSpeed);
        assertEquals(15, airport.approachSpeedOrDefault());
        assertNull(airport.runway.ends.get(0).approachNavaid);
    }

    @Test
    void newApproachFieldsAreKeptAndTrimmed() {
        NavData data = parse("""
                {
                  "airports": [
                    { "id": "JXS", "name": "JXS", "x": 0, "z": 0, "elevation": -61,
                      "approachSpeed": 25,
                      "runway": { "heading": 0, "ends": [
                        { "name": "北端", "x": 0, "z": -100, "elevation": -61, "heading": 180,
                          "approachNavaid": "  JXSN1  " }
                      ] } }
                  ],
                  "navaids": [ { "id": "JXSN1", "name": "JXSN1", "x": 0, "z": 200, "altitude": 120 } ]
                }
                """);

        NavData.Airport airport = data.airport("JXS");
        assertEquals(25, airport.approachSpeed);
        assertEquals(25, airport.approachSpeedOrDefault());
        assertEquals("JXSN1", airport.runway.ends.get(0).approachNavaid);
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
                      "runway": { "heading": 0, "ends": [
                        { "name": "北端", "x": 0, "z": -100, "elevation": -61, "heading": 180,
                          "approachNavaid": "   " }
                      ] } }
                  ],
                  "navaids": []
                }
                """);

        assertNull(data.airport("JXS").runway.ends.get(0).approachNavaid);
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
}
