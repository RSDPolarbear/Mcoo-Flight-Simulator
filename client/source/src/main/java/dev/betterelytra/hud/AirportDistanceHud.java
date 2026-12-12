package dev.betterelytra.hud;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.flightplan.PlanManager;
import dev.betterelytra.flightplan.RoutePlan;
import dev.betterelytra.integration.FlightAssistantBridge;
import dev.betterelytra.integration.PilotView;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Minimal HUD line: horizontal distance from the player to the arrival airport,
 * centered at the top of the screen with no background.
 */
public final class AirportDistanceHud implements HudElement {
    private static final int Y = 5;
    private static final int GREEN = 0xFF5DFC7A;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        render(graphics);
    }

    /**
     * Also callable from the F1 (hidden HUD) render path.
     */
    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        if (FlightAssistantBridge.isReady()
                && (!FlightAssistantBridge.getGlobalBoolean("modEnabled")
                || !FlightAssistantBridge.getGlobalBoolean("hudEnabled"))) {
            return;
        }
        RoutePlan plan = PlanManager.current();
        if (plan == null || plan.arrival == null || plan.arrival.isBlank()) {
            return;
        }
        NavData.Airport airport = NavDataStore.data().airport(plan.arrival);
        if (airport == null) {
            return;
        }
        double dx = PilotView.x() - airport.x;
        double dz = PilotView.z() - airport.z;
        int distance = (int) Math.round(Math.hypot(dx, dz));
        String text = airport.displayName() + "  " + distance + " 格";
        var font = minecraft.font;
        int x = (minecraft.getWindow().getGuiScaledWidth() - font.width(text)) / 2;
        graphics.text(font, text, x, Y, GREEN, true);
    }

    public static void register() {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
                BetterElytraFlight.id("airport_distance"), new AirportDistanceHud());
    }
}
