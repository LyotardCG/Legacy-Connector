package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Water and lava in the world are Beta's still blocks (9, 11) at every level, and their metadata survives a read and a write (#717). */
class SettledLiquidB173Test {
    @BeforeAll static void bootstrap() throws Exception { FurnaceAndHoeB173Test.bootstrap(); }

    @Test void everyLevelIsTheStillBlockWithItsMetadata() {
        for (int meta = 0; meta < 16; meta++) {
            var water = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, meta);
            var lava = Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, meta);
            assertEquals(9, BlocksB173.legacyId(water));
            assertEquals(11, BlocksB173.legacyId(lava));
            assertEquals(meta, BlocksB173.legacyMeta(water));
            assertEquals(meta, BlocksB173.legacyMeta(lava));
            for (int id = 8; id < 12; id++) assertSame(id < 10 ? water : lava, BlocksB173.modernState(id, meta));
        }
    }
}
