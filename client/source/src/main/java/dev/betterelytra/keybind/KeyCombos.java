package dev.betterelytra.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import dev.betterelytra.BetterElytraFlightClient;
import dev.betterelytra.config.BetterElytraConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/**
 * Single-key binding helper. Multi-key chords are intentionally not supported: the
 * cockpit panel and flight controls are designed around one key per action.
 */
public final class KeyCombos {
    private KeyCombos() {
    }

    public static List<String> combo(KeyMapping mapping) {
        return List.of();
    }

    public static Component display(KeyMapping mapping) {
        return mapping.getTranslatedKeyMessage();
    }

    public static void bind(KeyMapping mapping, List<Integer> keys, Minecraft minecraft) {
        if (mapping == null || keys == null || keys.isEmpty()) {
            return;
        }
        mapping.setKey(InputConstants.Type.KEYSYM.getOrCreate(keys.getFirst()));
        BetterElytraConfig config = BetterElytraFlightClient.config();
        if (config != null && config.keyCombos != null) {
            config.keyCombos.remove(mapping.getName());
            config.save();
        }
        KeyMapping.resetMapping();
        if (minecraft != null) {
            minecraft.options.save();
        }
    }

    /**
     * Migrates old multi-key entries to their first key and removes the legacy map.
     */
    public static void applyAll(Minecraft minecraft) {
        BetterElytraConfig config = BetterElytraFlightClient.config();
        if (config == null || config.keyCombos == null || config.keyCombos.isEmpty()) {
            return;
        }
        for (Map.Entry<String, List<String>> entry : config.keyCombos.entrySet()) {
            List<String> keys = entry.getValue();
            if (keys == null || keys.isEmpty()) {
                continue;
            }
            KeyMapping mapping = KeyMapping.get(entry.getKey());
            if (mapping != null) {
                mapping.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode(keys.getFirst())));
            }
        }
        config.keyCombos.clear();
        config.save();
        KeyMapping.resetMapping();
        if (minecraft != null) {
            minecraft.options.save();
        }
    }

    private static int keyCode(String name) {
        try {
            return InputConstants.getKey(name).getValue();
        } catch (RuntimeException exception) {
            return InputConstants.UNKNOWN.getValue();
        }
    }
}
