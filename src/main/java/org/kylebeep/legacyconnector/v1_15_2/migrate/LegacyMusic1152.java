package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** 1.14/1.15's {@code MusicManager.Music}: the game's situations with their music (1.16: {@link Music} objects, many per biome). */
public enum LegacyMusic1152 {
    MENU(20, 600), GAME(12000, 24000), CREATIVE(1200, 3600), CREDITS(0, 0), NETHER(1200, 3600), END_BOSS(0, 0), END(6000, 24000), UNDER_WATER(12000, 24000);

    private final int minDelay;
    private final int maxDelay;

    LegacyMusic1152(int minDelay, int maxDelay) {
        this.minDelay = minDelay;
        this.maxDelay = maxDelay;
    }

    private Holder<SoundEvent> holder() {
        return switch (this) {
            case MENU -> SoundEvents.MUSIC_MENU;
            case GAME -> SoundEvents.MUSIC_GAME;
            case CREATIVE -> SoundEvents.MUSIC_CREATIVE;
            case CREDITS -> SoundEvents.MUSIC_CREDITS;
            case NETHER -> SoundEvents.MUSIC_BIOME_NETHER_WASTES;
            case END_BOSS -> SoundEvents.MUSIC_DRAGON;
            case END -> SoundEvents.MUSIC_END;
            case UNDER_WATER -> SoundEvents.MUSIC_UNDER_WATER;
        };
    }

    public SoundEvent getEvent() {
        return holder().value();
    }

    public int getMinDelay() {
        return minDelay;
    }

    public int getMaxDelay() {
        return maxDelay;
    }

    Music music() {
        return new Music(holder(), minDelay, maxDelay, true);
    }
}
