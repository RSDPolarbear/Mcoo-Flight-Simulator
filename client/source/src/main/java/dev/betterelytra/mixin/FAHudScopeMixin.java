package dev.betterelytra.mixin;

import dev.betterelytra.hud.HudOpacity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Activate the HUD alpha only while FlightAssistant's HUD host is drawing.
 */
@Mixin(targets = "ru.octol1ttle.flightassistant.impl.display.HudDisplayHost")
public abstract class FAHudScopeMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void elytraFlightSimulator$beginHud(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
        HudOpacity.begin();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void elytraFlightSimulator$endHud(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
        HudOpacity.end();
    }
}
