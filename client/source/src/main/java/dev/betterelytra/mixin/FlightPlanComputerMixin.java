package dev.betterelytra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * FlightAssistant treats "on the ground within 20 blocks of the departure airport"
 * as the TAKEOFF phase. This widens that radius to 50 blocks.
 */
@Mixin(targets = "ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer")
public class FlightPlanComputerMixin {
    @ModifyConstant(method = "updateFlightPhase", constant = @Constant(doubleValue = 20.0))
    private double elytraFlightSimulator$widenTakeoffRadius(double original) {
        return 50.0;
    }
}
