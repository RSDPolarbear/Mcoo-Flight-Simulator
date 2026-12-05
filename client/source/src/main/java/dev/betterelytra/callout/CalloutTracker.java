package dev.betterelytra.callout;

import java.util.function.IntPredicate;

/**
 * Pure altitude-crossing state machine, split from {@link CalloutEngine} so it can be unit
 * tested without a running client.
 *
 * <p>Each threshold is latched once crossed and only re-armed after the player climbs more
 * than {@link #REARM_MARGIN} blocks above it. A single descent therefore never repeats a
 * callout, while a go-around (climb-out) re-arms the whole chain. Different thresholds may
 * follow each other closely (a fast dive really does produce "FIFTY, FORTY, THIRTY").</p>
 */
public final class CalloutTracker {
    public static final int REARM_MARGIN = 5;

    private final boolean[] latched = new boolean[CalloutHeights.VALUES.length];
    private int previousAgl = -1;

    /**
     * @return the threshold that should be announced, or {@code -1}.
     */
    public int update(int agl, boolean descending, long nowMs, IntPredicate enabled) {
        for (int i = 0; i < CalloutHeights.VALUES.length; i++) {
            if (agl > CalloutHeights.VALUES[i] + REARM_MARGIN) {
                latched[i] = false;
            }
        }

        if (this.previousAgl < 0) {
            this.previousAgl = agl;
            return -1;
        }

        int result = -1;
        if (descending) {
            int lowest = -1;
            for (int i = 0; i < CalloutHeights.VALUES.length; i++) {
                int threshold = CalloutHeights.VALUES[i];
                if (this.previousAgl > threshold && agl <= threshold && !latched[i] && enabled.test(threshold)) {
                    latched[i] = true;
                    if (lowest < 0 || threshold < lowest) {
                        lowest = threshold;
                    }
                }
            }
            result = lowest;
        }

        this.previousAgl = agl;
        return result;
    }

    public void setPreviousAgl(int agl) {
        this.previousAgl = agl;
    }

    public void reset() {
        java.util.Arrays.fill(this.latched, false);
        this.previousAgl = -1;
    }

    public boolean isLatched(int threshold) {
        for (int i = 0; i < CalloutHeights.VALUES.length; i++) {
            if (CalloutHeights.VALUES[i] == threshold) {
                return this.latched[i];
            }
        }
        return false;
    }
}
