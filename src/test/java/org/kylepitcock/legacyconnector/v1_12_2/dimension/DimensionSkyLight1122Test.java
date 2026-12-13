package org.kylepitcock.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.Test;

/** A provider whose init() turns the sky light off gets a dimension type without sky light, although init() cannot run without a world. */
class DimensionSkyLight1122Test {
    /** As a cave dimension: init() needs the world first (here: reads it), then clears the sky light. */
    static class CaveProvider extends WorldProvider {
        @Override
        public DimensionType getDimensionType() {
            return null;
        }

        @Override
        public void init() {
            if (world.hashCode() == 0) return;
            this.hasSkyLight = false;
        }
    }

    /** A subclass that does not override init() keeps its parent's. */
    static class SubCaveProvider extends CaveProvider {}

    /** A subclass whose own init() turns the sky light back on: that one runs. */
    static class SkyAgainProvider extends CaveProvider {
        @Override
        public void init() {
            this.hasSkyLight = true;
        }
    }

    static class SurfaceProvider extends WorldProvider {
        @Override
        public DimensionType getDimensionType() {
            return null;
        }
    }

    @Test
    void readsTheConstantStoreOfTheMostDerivedInit() {
        assertTrue(Dimensions1122.initClearsSkyLight(CaveProvider.class));
        assertTrue(Dimensions1122.initClearsSkyLight(SubCaveProvider.class));
        assertFalse(Dimensions1122.initClearsSkyLight(SkyAgainProvider.class));
        assertFalse(Dimensions1122.initClearsSkyLight(SurfaceProvider.class));
    }
}
