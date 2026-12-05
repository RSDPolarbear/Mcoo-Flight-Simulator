package dev.betterelytra.callout;

import dev.betterelytra.BetterElytraFlight;
import net.minecraft.sounds.SoundEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sound events used by the callout system. The actual samples live in
 * {@code assets/elytra_flight_simulator/sounds/} and are listed in {@code sounds.json}.
 */
public final class CalloutSounds {
    public static final SoundEvent STALL = event("stall");
    public static final SoundEvent PULL_UP = event("pull_up");
    public static final SoundEvent ILS_CAPTURE = event("ils_capture");
    public static final SoundEvent MARKER_OUTER = event("marker_outer");
    public static final SoundEvent MARKER_INNER = event("marker_inner");

    private static final Map<Integer, SoundEvent> CALLOUTS = new LinkedHashMap<>();

    static {
        for (int threshold : new int[]{100, 50, 40, 30, 20, 10, 5}) {
            CALLOUTS.put(threshold, event(Integer.toString(threshold)));
        }
    }

    private CalloutSounds() {
    }

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(BetterElytraFlight.id(path));
    }

    public static SoundEvent callout(int threshold) {
        return CALLOUTS.get(threshold);
    }
}
