package dev.betterelytra.hud;

import dev.betterelytra.flightplan.IlsController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The action-bar ILS prompts are part of the vanilla HUD and disappear with F1.
 * Keep the same messages on a slim green HUD readout while F1 hides the vanilla HUD.
 */
public final class IlsPromptHud {
    private static final int Y = 18;
    private static final int GREEN = 0xFF5DFC7A;

    private IlsPromptHud() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        var font = minecraft.font;
        int y = Y;
        String prompt = IlsController.promptText();
        if (prompt != null && !prompt.isBlank()) {
            int x = (minecraft.getWindow().getGuiScaledWidth() - font.width(prompt)) / 2;
            graphics.text(font, prompt, x, y, GREEN, true);
            y += 12;
        }
        String transientText = IlsController.transientText();
        if (transientText != null && !transientText.isBlank()) {
            int x = (minecraft.getWindow().getGuiScaledWidth() - font.width(transientText)) / 2;
            graphics.text(font, transientText, x, y, GREEN, true);
        }
    }
}
