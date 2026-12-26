package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockChest;
import legacyconnector.v1_12_2.net.minecraft.block.BlockEnderChest;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSign;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSkull;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Chests, signs and skulls of mods crack in their tile entity's renderer; every other block's model cracks. */
class CanRenderBreaking1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static boolean asks(Class<? extends Block> type) throws Exception {
        Block block = type == null ? null : Allocated.of(type);
        return new TileEntity() {
            @Override
            public Block getBlockType() {
                return block;
            }
        }.canRenderBreaking();
    }

    @Test
    void onlyBlocksDrawnByTheirTileEntity() throws Exception {
        assertTrue(asks(BlockChest.class));
        assertTrue(asks(BlockEnderChest.class));
        assertTrue(asks(StandingSign.class));
        assertTrue(asks(BlockSkull.class));
        assertFalse(asks(Block.class));
        assertFalse(asks(null));
    }

    public static class StandingSign extends BlockSign {
    }
}
