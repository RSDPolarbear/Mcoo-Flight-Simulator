package dev.betterelytra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FlightAssistant switches to a minimal/disabled display profile whenever the player
 * is not fall-flying. In creative mode it also ignores a worn elytra, so landing makes
 * the whole HUD disappear. Keep the full flying HUD while an elytra is equipped.
 */
@Mixin(targets = "ru.octol1ttle.flightassistant.config.FAConfig")
public class FAConfigDisplayMixin {
    private static Object flyingDisplay;

    @Inject(method = "getDisplay", at = @At("HEAD"), cancellable = true)
    private void elytraFlightSimulator$keepHudWithElytra(CallbackInfoReturnable<Object> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isFallFlying()) {
            return;
        }
        if (!player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER)) {
            return;
        }
        Object display = resolveFlyingDisplay();
        if (display != null) {
            cir.setReturnValue(display);
        }
    }

    private static Object resolveFlyingDisplay() {
        if (flyingDisplay != null) {
            return flyingDisplay;
        }
        try {
            Class<?> configClass = Class.forName("ru.octol1ttle.flightassistant.config.FAConfig");
            Object config = configClass.getField("INSTANCE").get(null);
            Object storage = configClass.getMethod("getDisplaysStorage$flightassistant_fabric").invoke(config);
            flyingDisplay = storage.getClass().getMethod("getFlying").invoke(storage);
        } catch (Throwable ignored) {
            // FlightAssistant may not be present; leave vanilla behavior alone.
        }
        return flyingDisplay;
    }
}
