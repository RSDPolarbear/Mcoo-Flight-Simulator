package dev.betterelytra.callout;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * A non-positional cockpit sound: no attenuation, always relative to the listener.
 */
public final class CalloutSoundInstance extends AbstractSoundInstance {
    public CalloutSoundInstance(SoundEvent event, float volume) {
        super(event, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = volume;
        this.pitch = 1.0f;
    }
}
