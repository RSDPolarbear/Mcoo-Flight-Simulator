package dev.betterelytra.callout;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.config.BetterElytraConfig;
import dev.betterelytra.integration.PilotView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import ru.octol1ttle.flightassistant.FAMcooMode;
import ru.octol1ttle.flightassistant.FAMcooVehicleState;

/**
 * Radio-altitude callouts, triggered while piloting a Fly Me to the Mcoo vehicle.
 *
 * <p>The aircraft's own AGL and vertical speed are used; the old elytra-glide trigger is gone, so
 * gliding no longer produces altitude callouts.</p>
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

        if (!PilotView.inVehicle()) {
            if (this.wasFlying) {
                reset();
            }
            this.wasFlying = false;
            return;
        }

        FAMcooVehicleState vehicle = FAMcooMode.vehicleState;
        long now = System.currentTimeMillis();
        if (!this.wasFlying) {
            this.wasFlying = true;
            this.flightStartMs = now;
            this.tracker.reset();
        }

        double aglValue = vehicle.agl;
        if (!Double.isFinite(aglValue)) {
            // Platform has no terrain probe: fall back to the world surface under the aircraft.
            BlockPos position = BlockPos.containing(vehicle.x, vehicle.y, vehicle.z);
            if (!level.isLoaded(position)) {
                return;
            }
            int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE, position.getX(), position.getZ());
            aglValue = Math.max(0.0, vehicle.y - groundY);
        }
        int agl = (int) Math.round(aglValue);

        if (now - this.flightStartMs < this.config.startupSilenceMs) {
            this.tracker.setPreviousAgl(agl);
            return;
        }

        boolean descending = !this.config.descendingOnly || vehicle.velocityY < -0.05;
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
