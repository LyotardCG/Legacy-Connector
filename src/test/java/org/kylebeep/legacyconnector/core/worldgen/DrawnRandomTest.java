package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** A modern feature that draws from a mod's random takes the old game's numbers and leaves the random where the old feature left it. */
class DrawnRandomTest {
    @Test
    void theDungeonsDrawsAreTheOriginalsAndTheNextStepGoesOnFromThere() {
        Random old = new Random(861394610L), mod = new Random(861394610L);
        RandomSource feature = DrawnRandom.of(mod);
        for (int i = 0; i < 50; i++) {
            assertEquals(old.nextInt(2), feature.nextInt(2)); // the half size of the room
            assertEquals(old.nextInt(4), feature.nextInt(4)); // mossy or not
            assertEquals(old.nextInt(7), feature.nextInt(7)); // the chest's place, no power of two
            assertEquals(old.nextLong(), feature.nextLong()); // the chest's loot
        }
        assertEquals(old.nextInt(16), mod.nextInt(16));
    }

    @Test
    void aRangeIsDrawnAsTheOldHelperDrewIt() {
        Random old = new Random(5L), mod = new Random(5L);
        RandomSource feature = DrawnRandom.of(mod);
        for (int i = 0; i < 50; i++) assertEquals(old.nextInt(9 - 3) + 3, feature.nextInt(3, 9)); // not Java 17's nextInt(from, to)
        assertEquals(old.nextLong(), mod.nextLong());
    }

    @Test
    void floatingDrawsAreTheSameNumbersAsTheGamesOwn() {
        RandomSource own = new net.minecraft.world.level.levelgen.LegacyRandomSource(42L), feature = DrawnRandom.of(new Random(42L));
        for (int i = 0; i < 50; i++) {
            assertEquals(own.nextFloat(), feature.nextFloat());
            assertEquals(own.nextDouble(), feature.nextDouble());
            assertEquals(own.nextGaussian(), feature.nextGaussian());
            assertEquals(own.nextBoolean(), feature.nextBoolean());
        }
    }
}
