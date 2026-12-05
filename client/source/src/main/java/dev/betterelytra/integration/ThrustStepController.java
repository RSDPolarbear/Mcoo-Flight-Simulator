package dev.betterelytra.integration;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Replaces FlightAssistant's continuous manual thrust adjustment with a 5% step
 * per key press. The FA key mappings are consumed here before FA's render tick.
 */
public final class ThrustStepController {
    private static final String INCREASE = "key.category.flightassistant.thrust.increase_thrust";
    private static final String DECREASE = "key.category.flightassistant.thrust.decrease_thrust";
    private static final int STEPS = 20;

    private ThrustStepController() {
    }

    public static void tick(Minecraft minecraft) {
        if (!FlightAssistantControlBridge.isReady() || minecraft.gui.screen() != null) {
            return;
        }
        KeyMapping increase = KeyMapping.get(INCREASE);
        KeyMapping decrease = KeyMapping.get(DECREASE);
        if (increase == null || decrease == null) {
            return;
        }
        int direction = 0;
        while (increase.consumeClick()) {
            direction++;
        }
        while (decrease.consumeClick()) {
            direction--;
        }
        if (direction == 0) {
            return;
        }
        int currentStep = Math.round(FlightAssistantControlBridge.getThrustCurrent() * STEPS);
        int nextStep = Math.max(0, Math.min(STEPS, currentStep + direction));
        FlightAssistantControlBridge.setManualThrust(nextStep / (float) STEPS);
    }
}
