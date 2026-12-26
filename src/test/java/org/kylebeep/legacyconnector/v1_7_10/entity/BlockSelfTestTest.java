package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BlockSelfTestTest {
    @BeforeAll
    static void boot() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** A block of air material (an invisible light source) is an air state of its own: it is gone only when it no longer stands there. */
    @Test
    void anAirLikeBlockThatStandsThereIsNotGone() {
        assertFalse(BlockSelfTest.gone(Blocks.CAVE_AIR.defaultBlockState(), Blocks.CAVE_AIR));
        assertTrue(BlockSelfTest.gone(Blocks.AIR.defaultBlockState(), Blocks.CAVE_AIR));
        assertTrue(BlockSelfTest.gone(Blocks.AIR.defaultBlockState(), Blocks.STONE));
        assertFalse(BlockSelfTest.gone(Blocks.STONE.defaultBlockState(), Blocks.STONE));
    }
}
