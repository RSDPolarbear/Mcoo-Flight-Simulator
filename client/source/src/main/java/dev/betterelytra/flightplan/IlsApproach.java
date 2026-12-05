package dev.betterelytra.flightplan;

/**
 * Runtime description of one selected runway end: threshold, course, glideslope and DH.
 */
public record IlsApproach(
        String label,
        int thresholdX,
        int thresholdZ,
        int elevation,
        int heading,
        float glideslope,
        int decisionHeight,
        float landingThrust) {
}
