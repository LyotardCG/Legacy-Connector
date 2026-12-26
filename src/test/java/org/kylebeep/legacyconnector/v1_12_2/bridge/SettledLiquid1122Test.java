package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.block.BlockLiquid;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.flatten.VanillaFlattening;

/** Water and lava in the world are Blocks.WATER and Blocks.LAVA, as 1.12.2 had them once they no longer moved (#717). */
class SettledLiquid1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1122Test.bootstrap();
    }

    @Test
    void aSettledLiquidIsTheStillBlockWithItsLevel() {
        Blocks.STONE.getDefaultState(); // Blocks is there
        StatesBridge1122.forgetLegacy();
        for (int level = 0; level < 8; level++) {
            var lavaState = net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, level);
            var lava = StatesBridge1122.toLegacy(lavaState);
            var water = StatesBridge1122.toLegacy(net.minecraft.world.level.block.Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, level));
            assertSame(Blocks.LAVA, lava.getBlock());
            assertSame(Blocks.WATER, water.getBlock());
            assertEquals(level, lava.getValue(BlockLiquid.LEVEL));
            assertEquals(level, water.getValue(BlockLiquid.LEVEL));
            assertSame(lavaState, StatesBridge1122.toModern(lava));
        }
        assertSame(Blocks.LAVA, Vanilla1122.legacyBlockOf(net.minecraft.world.level.block.Blocks.LAVA));
        assertSame(Blocks.WATER, Vanilla1122.legacyBlockOf(net.minecraft.world.level.block.Blocks.WATER));
    }

    /** The key both shims read a liquid by: 1.7.10 takes the metadata only when the id is the still block's. */
    @Test
    void theKeyNamesTheStillBlockAtEveryLevel() {
        for (int level = 0; level < 16; level++) {
            var water = net.minecraft.world.level.block.Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, level);
            assertEquals(9 << 4 | level, VanillaFlattening.settledKey(VanillaFlattening.nearestLegacyKey(water)));
        }
        assertEquals(1 << 4 | 1, VanillaFlattening.settledKey(1 << 4 | 1));
    }
}
