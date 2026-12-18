package dev.betterelytra.flightplan;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IlsProfileTest {
    @Test
    void glideslopeFieldDoesNotChangeTheFixedThreeDegreePath() {
        IlsApproach approach = new IlsApproach("test", 0, 0, -61, 45, 5.0f, 8, 0.4f, 25);

        double expected = -61 + IlsProfile.THRESHOLD_CROSSING_HEIGHT
                + 100 * Math.tan(Math.toRadians(3.0));
        assertEquals(expected, IlsProfile.altitude(approach, 100), 0.0001);
    }

    @Test
    void diagonalHeadingsUseSineAndCosine() {
        IlsApproach approach = new IlsApproach("test", 100, 100, -61, 45, 3.0f, 8, 0.4f, 25);
        int[] outer = IlsProfile.outerPoint(100, 100, approach.heading());
        int expectedX = (int) Math.round(100 - Math.sin(Math.toRadians(45)) * 400);
        int expectedZ = (int) Math.round(100 + Math.cos(Math.toRadians(45)) * 400);
        assertEquals(expectedX, outer[0]);
        assertEquals(expectedZ, outer[1]);
        int[] inner = IlsProfile.innerPoint(100, 100, approach.heading());
        assertEquals((int) Math.round(100 - Math.sin(Math.toRadians(45)) * 100), inner[0]);
        assertEquals((int) Math.round(100 + Math.cos(Math.toRadians(45)) * 100), inner[1]);
    }
}
