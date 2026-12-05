package dev.betterelytra.callout;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.config.BetterElytraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Radio-altitude callouts, triggered when the player's AGL height crosses a threshold
 * while gliding.
 */
public final class CalloutEngine {
    private final BetterElytraConfig config;
    private final CalloutTracker tracker = new CalloutTracker();

    private boolean wasFlying;
    private long flightStartMs;
    private Identifier lastPlayed;

    public CalloutEngine(BetterElytraConfig config) {
        this.config = config;
    }

    public void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            reset();
            return;
        }
        if (minecraft.isPaused() || !this.config.enabled) {
            return;
        }

        if (!player.isFallFlying()) {
            if (this.wasFlying) {
                reset();
            }
            this.wasFlying = false;
            return;
        }

        long now = System.currentTimeMillis();
        if (!this.wasFlying) {
            this.wasFlying = true;
            this.flightStartMs = now;
            this.tracker.reset();
        }

        BlockPos position = player.blockPosition();
        if (!level.isLoaded(position)) {
            return;
        }

        int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE, player.getBlockX(), player.getBlockZ());
        int agl = Math.max(0, player.getBlockY() - groundY);

        if (now - this.flightStartMs < this.config.startupSilenceMs) {
            this.tracker.setPreviousAgl(agl);
            return;
        }

        boolean descending = !this.config.descendingOnly || player.getDeltaMovement().y < -0.05;
        int threshold = this.tracker.update(agl, descending, now, this.config::isCalloutEnabled);
        if (threshold >= 0) {
            play(minecraft, threshold);
        }
    }

    private void play(Minecraft minecraft, int threshold) {
        SoundEvent event = CalloutSounds.callout(threshold);
        if (event == null) {
            return;
        }
        if (this.lastPlayed != null) {
            minecraft.getSoundManager().stop(this.lastPlayed, SoundSource.PLAYERS);
        }
        minecraft.getSoundManager().play(new CalloutSoundInstance(event, this.config.volumeAsFloat()));
        this.lastPlayed = BetterElytraFlight.id(Integer.toString(threshold));
        if (Boolean.getBoolean("betterelytra.debugLog")) {
            BetterElytraFlight.LOGGER.info("callout {}", threshold);
        }
    }

    private void reset() {
        this.wasFlying = false;
        this.lastPlayed = null;
        this.tracker.reset();
    }
}
