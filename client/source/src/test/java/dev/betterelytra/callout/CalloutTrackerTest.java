package dev.betterelytra.callout;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalloutTrackerTest {
    private static final IntPredicate ALL = threshold -> true;

    @Test
    void announcesEveryThresholdOnceDuringANormalDescent() {
        CalloutTracker tracker = new CalloutTracker();
        List<Integer> played = new ArrayList<>();
        long now = 1_000L;
        for (int agl = 140; agl >= 0; agl--) {
            int result = tracker.update(agl, true, now, ALL);
            if (result >= 0) {
                played.add(result);
            }
            now += 50L;
        }
        assertEquals(List.of(100, 50, 40, 30, 20, 10, 5), played);
    }

    @Test
    void fastDescentAnnouncesTheLowestCrossedThresholdAndLatchesTheRest() {
        CalloutTracker tracker = new CalloutTracker();
        assertEquals(-1, tracker.update(120, true, 1_000L, ALL));
        assertEquals(50, tracker.update(45, true, 2_000L, ALL));
        assertTrue(tracker.isLatched(100));
        assertTrue(tracker.isLatched(50));
        assertFalse(tracker.isLatched(40));
    }

    @Test
    void climbingAboveTheMarginRearmsTheCallout() {
        CalloutTracker tracker = new CalloutTracker();
        assertEquals(-1, tracker.update(110, true, 1_000L, ALL));
        assertEquals(100, tracker.update(99, true, 2_000L, ALL));
        assertEquals(-1, tracker.update(96, true, 3_000L, ALL));
        assertEquals(-1, tracker.update(106, false, 4_000L, ALL));
        assertEquals(100, tracker.update(99, true, 5_000L, ALL));
    }

    @Test
    void smallClimbDoesNotRearm() {
        CalloutTracker tracker = new CalloutTracker();
        tracker.update(110, true, 1_000L, ALL);
        assertEquals(100, tracker.update(99, true, 2_000L, ALL));
        tracker.update(103, false, 3_000L, ALL);
        assertEquals(-1, tracker.update(99, true, 4_000L, ALL));
    }

    @Test
    void disabledThresholdIsSkipped() {
        CalloutTracker tracker = new CalloutTracker();
        tracker.update(110, true, 1_000L, ALL);
        assertEquals(100, tracker.update(99, true, 2_000L, ALL));
        assertEquals(-1, tracker.update(41, true, 3_000L, threshold -> threshold != 50));
        assertEquals(40, tracker.update(39, true, 3_100L, ALL));
        assertEquals(-1, tracker.update(38, true, 4_000L, ALL));
    }

    @Test
    void consecutiveThresholdsAreNotSuppressed() {
        CalloutTracker tracker = new CalloutTracker();
        tracker.update(110, true, 1_000L, ALL);
        assertEquals(100, tracker.update(99, true, 1_050L, ALL));
        assertEquals(50, tracker.update(49, true, 1_100L, ALL));
        assertEquals(40, tracker.update(39, true, 1_150L, ALL));
    }

    @Test
    void notDescendingDoesNotTrigger() {
        CalloutTracker tracker = new CalloutTracker();
        tracker.update(110, true, 1_000L, ALL);
        assertEquals(-1, tracker.update(99, false, 2_000L, ALL));
        assertEquals(-1, tracker.update(98, true, 3_000L, ALL));
    }
}
