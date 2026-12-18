package dev.betterelytra.flightplan;

/**
 * Fixed real-ILS-like geometry shared by every runway: one straight 3° glideslope,
 * outer at 400 blocks, inner at 100 blocks, and a 5-block threshold crossing height.
 * The per-runway {@code glideslope} field is recorded data only and does not change this.
 */
public final class IlsProfile {
    public static final int OUTER_DISTANCE = 400;
    public static final int INNER_DISTANCE = 100;
    public static final int THRESHOLD_CROSSING_HEIGHT = 5;
    public static final double GLIDESLOPE_DEGREES = 3.0;
    private static final double TANGENT = Math.tan(Math.toRadians(GLIDESLOPE_DEGREES));

    private IlsProfile() {
    }

    /** Desired absolute Y on the single 3° path at the given horizontal distance. */
    public static double altitude(IlsApproach approach, double distance) {
        return approach.elevation() + THRESHOLD_CROSSING_HEIGHT + Math.max(0.0, distance) * TANGENT;
    }

    public static int[] outerPoint(int thresholdX, int thresholdZ, int heading) {
        return pointAt(thresholdX, thresholdZ, heading, OUTER_DISTANCE);
    }

    public static int[] innerPoint(int thresholdX, int thresholdZ, int heading) {
        return pointAt(thresholdX, thresholdZ, heading, INNER_DISTANCE);
    }

    public static int[] pointAt(int thresholdX, int thresholdZ, int heading, int distance) {
        double radians = Math.toRadians(heading);
        double forwardX = Math.sin(radians);
        double forwardZ = -Math.cos(radians);
        return new int[]{
                (int) Math.round(thresholdX - forwardX * distance),
                (int) Math.round(thresholdZ - forwardZ * distance)
        };
    }
}
