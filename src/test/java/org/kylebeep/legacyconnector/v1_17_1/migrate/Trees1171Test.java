package org.kylebeep.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyTreeGrower;

/** The game's grower made for a sapling knows keys only: a grower that answers a feature runs its own {@code growTree}. */
class Trees1171Test {
    private static class ByKey extends LegacyTreeGrower {}

    private static class ByFeature extends LegacyTreeGrower implements Trees1171.Grower {
        @Override
        public ConfiguredFeature<?, ?> getConfiguredFeature(Random random, boolean hasFlowers) {
            return null;
        }
    }

    @Test
    void aGrowerOfFeaturesGrowsItself() {
        assertTrue(new ByFeature().legacyconnector$growsItself());
        assertFalse(new ByKey().legacyconnector$growsItself());
    }
}
