package dev.betterelytra.mixin;

import dev.betterelytra.hud.HudOpacity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FlightAssistant exposes HUD colors through these static getters. Apply a 50%
 * alpha while its HUD is rendering; warning/caution colors stay fully opaque for
 * safety readability.
 */
@Mixin(targets = "ru.octol1ttle.flightassistant.api.util.extensions.GuiGraphicsExtensionsKt")
public abstract class FAHudColorMixin {
    @Inject(method = "getPrimaryColor", at = @At("RETURN"), cancellable = true)
    private static void elytraFlightSimulator$primaryOpacity(CallbackInfoReturnable<Integer> callbackInfo) {
        callbackInfo.setReturnValue(HudOpacity.apply(callbackInfo.getReturnValue()));
    }

    @Inject(method = "getSecondaryColor", at = @At("RETURN"), cancellable = true)
    private static void elytraFlightSimulator$secondaryOpacity(CallbackInfoReturnable<Integer> callbackInfo) {
        callbackInfo.setReturnValue(HudOpacity.apply(callbackInfo.getReturnValue()));
    }

    @Inject(method = "getPrimaryAdvisoryColor", at = @At("RETURN"), cancellable = true)
    private static void elytraFlightSimulator$primaryAdvisoryOpacity(CallbackInfoReturnable<Integer> callbackInfo) {
        callbackInfo.setReturnValue(HudOpacity.apply(callbackInfo.getReturnValue()));
    }

    @Inject(method = "getSecondaryAdvisoryColor", at = @At("RETURN"), cancellable = true)
    private static void elytraFlightSimulator$secondaryAdvisoryOpacity(CallbackInfoReturnable<Integer> callbackInfo) {
        callbackInfo.setReturnValue(HudOpacity.apply(callbackInfo.getReturnValue()));
    }
}
