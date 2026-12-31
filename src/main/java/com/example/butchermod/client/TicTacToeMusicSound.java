package com.example.butchermod.client;

import com.example.butchermod.ButcherSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Quiet, seamless looping score for the forced Penang finale. */
public final class TicTacToeMusicSound extends AbstractTickableSoundInstance {
    private float targetVolume = 0.46F;

    public TicTacToeMusicSound() {
        super(ButcherSounds.TTT_MUSIC.get(), SoundSource.MUSIC, RandomSource.create());
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0F;
        this.pitch = 1.0F;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    @Override
    public void tick() {
        if (!(Minecraft.getInstance().screen instanceof TicTacToeScreen)) {
            stop();
            return;
        }
        // A gentle fade-in avoids an abrupt cut from the world ambience.
        this.volume = Mth.lerp(0.035F, this.volume, targetVolume);
        if (this.volume < 0.002F && targetVolume == 0.0F) stop();
    }

    public void fadeOut() {
        targetVolume = 0.0F;
    }

    public void stopNow() {
        stop();
    }
}
