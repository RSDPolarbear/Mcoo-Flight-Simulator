package dev.betterelytra.flightplan;

/**
 * Runtime description of one selected runway end: threshold, course, effective glideslope
 * (fixed 3 degrees in this release), DH and the arrival airport's approach speed.
 */
public record IlsApproach(
        String label,
        int thresholdX,
        int thresholdZ,
        int elevation,
        int heading,
        float glideslope,
        int decisionHeight,
        float landingThrust,
        int approachSpeed) {
}
