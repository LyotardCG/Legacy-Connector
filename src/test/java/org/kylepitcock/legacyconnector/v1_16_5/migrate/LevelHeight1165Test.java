package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.16's static Level.isInWorldBounds / isOutsideBuildHeight answer the height of the level the caller holds (loader LevelHeight1165Pass passes
 * it): 1.21.1's overworld (-64 to 319) and the nether (0 to 255) differ, where 1.16 had 0 to 255 everywhere.
 */
class LevelHeight1165Test {
    private static final LevelHeightAccessor OVERWORLD = LevelHeightAccessor.create(-64, 384);
    private static final LevelHeightAccessor NETHER = LevelHeightAccessor.create(0, 256);

    @BeforeAll
    static void boot() {
        // the level-less answer reads DimensionType's height limits, whose class needs the game's registries
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theCallersLevelDecides() {
        assertFalse(Misc1165.isOutsideBuildHeight(-30, OVERWORLD), "y -30 is built on in the 1.21.1 overworld");
        assertTrue(Misc1165.isOutsideBuildHeight(-30, NETHER));
        assertTrue(Misc1165.isOutsideBuildHeight(256, NETHER), "the maximum is exclusive, as 1.16's 256");
        assertFalse(Misc1165.isOutsideBuildHeight(319, OVERWORLD));
        assertTrue(Misc1165.isOutsideBuildHeight(320, OVERWORLD));
        assertTrue(Misc1165.isInWorldBounds(new BlockPos(10, -30, 10), OVERWORLD));
        assertFalse(Misc1165.isInWorldBounds(new BlockPos(10, -30, 10), NETHER));
        assertFalse(Misc1165.isInWorldBounds(new BlockPos(30000000, 64, 0), OVERWORLD), "outside the world border's 30 million blocks");
        assertFalse(Misc1165.isOutsideBuildHeight(new BlockPos(0, 0, 0), NETHER));
    }

    @Test
    void theArrayAnswersItsFirstLevel() {
        // the caller's this and object parameters, when none is level-like by type: the first that has a level height answers
        assertSame(NETHER, Misc1165.heightOf(new Object[] {"an item", NETHER, OVERWORLD}));
        assertNull(Misc1165.heightOf(new Object[] {"an item", 3}));
        assertNull(Misc1165.heightOf(null));
        // no level known and no server running: every height a 1.21.1 level can have counts as inside
        assertFalse(Misc1165.isOutsideBuildHeight(-2000, null));
        assertTrue(Misc1165.isOutsideBuildHeight(5000, new Object[] {"none"}));
    }
}
