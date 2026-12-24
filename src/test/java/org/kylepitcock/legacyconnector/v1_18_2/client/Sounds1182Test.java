package org.kylepitcock.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.Weighted;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** The 1.16-1.18.2 sound members {@link Sounds1182} answers, on the 1.21.1 classes ({@code sampled} needs a bootstrapped game: loader row test only). */
class Sounds1182Test {
    @Test
    void weightedPicksWithTheLayersRandom() {
        Weighted<String> one = new Weighted<>() {
            @Override
            public int getWeight() {
                return 1;
            }

            @Override
            public String getSound(RandomSource random) {
                return random == null ? null : "picked";
            }

            @Override
            public void preloadIfRequired(SoundEngine engine) {}
        };
        assertEquals("picked", Sounds1182.weightedSound(one));
    }
}
