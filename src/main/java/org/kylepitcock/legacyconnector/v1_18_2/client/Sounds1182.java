package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.client.sounds.Weighted;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.util.valueproviders.SampledFloat;

/** Sound API Minecraft kept from 1.16 through 1.18.2 and 1.19 reshaped ({@code forward/1.18.2/mc-calls.tsv}, stage B). */
public final class Sounds1182 {
    private Sounds1182() {}

    /** {@code =args} token of {@code new Sound(name, volume, pitch, ...)}: 1.19 made volume and pitch sampled values; a float is a constant one. */
    public static SampledFloat sampled(float value) {
        return ConstantFloat.of(value);
    }

    /**
     * {@code weighted.getSound()}: 1.19 hands the pick a random source. A fresh one per pick: picks run on the game and the sound thread, and a shared
     * {@code RandomSource.create()} throws when two threads use it at once (mods call this rarely, for their music).
     */
    public static Object weightedSound(Weighted<?> weighted) {
        return weighted.getSound(RandomSource.create());
    }
}
