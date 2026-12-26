package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's own world that stands for no level hands its blocks to its chunk (IC2's drop scan does): the chunk keeps them and never asks back. */
class StandInWorldTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    static class StandIn extends World {
        private Chunk chunk;
        private int asked;

        StandIn() {
            super((net.minecraft.world.level.Level) null);
        }

        private Chunk chunk() {
            if (chunk == null) chunk = new Chunk(this, 0, 0);
            return chunk;
        }

        @Override
        public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
            asked++;
            return chunk().setBlockIDWithMetadata(x & 15, y, z & 15, block, meta);
        }

        @Override
        public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
            asked++;
            return chunk().setBlockMetadata(x & 15, y, z & 15, meta);
        }
    }

    @Test
    void theChunkKeepsTheBlocks() {
        StandIn world = new StandIn();
        assertTrue(world.setBlock(3, 70, 5, Blocks.stone, 2, 3));
        assertSame(Blocks.stone, world.chunk().getBlock(3, 70, 5));
        assertEquals(2, world.chunk().getBlockMetadata(3, 70, 5));
        assertTrue(world.setBlockMetadataWithNotify(3, 70, 5, 4, 3));
        assertEquals(4, world.chunk().getBlockMetadata(3, 70, 5));
        assertEquals(2, world.asked);
    }
}
