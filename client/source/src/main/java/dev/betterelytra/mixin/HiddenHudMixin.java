package dev.betterelytra.mixin;

import dev.betterelytra.hud.AirportDistanceHud;
import dev.betterelytra.hud.IlsPromptHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F1 toggles {@code Hud.isHidden}, which skips vanilla HUD elements. FlightAssistant's
 * HUD is injected at the tail of Hud.extractRenderState and still renders; this mixin
 * keeps the airport-distance line alongside it.
 */
@Mixin(Gui.class)
public abstract class HiddenHudMixin {
    @Shadow
    private GuiRenderState guiRenderState;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void elytraFlightSimulator$renderDistanceWhenHudHidden(DeltaTracker deltaTracker,
                                                                   boolean renderHud,
                                                                   boolean renderScreen,
                                                                   CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.gui.hud.isHidden() || minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, this.guiRenderState, 0, 0);
        AirportDistanceHud.render(graphics);
        IlsPromptHud.render(graphics);
    }
}
