package com.faypond.music;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class Song extends AbstractTickableSoundInstance {
    private static final int FADE_TICKS = 80; // 4 segundos
    private boolean fading;
    int age;

    Song(String name, boolean loop) {
        super(SoundEvent.createVariableRangeEvent(new ResourceLocation("faypondmusic", name)),
                SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.looping = loop; // Ámbar se repite hasta /stopmusic
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 1f;
    }

    void fadeOut() { fading = true; }

    @Override
    public void tick() {
        if (!fading) return;
        volume -= 1f / FADE_TICKS;
        if (volume <= 0f) stop();
    }
}
