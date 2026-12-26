package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFalling;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;

/** 1.12.2's falling blocks scheduled their fall when they were written, in world generation too; a mod's block inherits that. */
class GeneratedFalls1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    static class OreSand extends BlockFalling {
    }

    private static <T extends Block> T hosted(T block, String name) {
        block.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("generatedfalls", name));
        block.mcc$modern = new Legacy1122PlainBlock(block, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        return block;
    }

    @Test
    void aModsSandSetIntoTheAirWillFall() throws ReflectiveOperationException {
        var region = GenRegionForTests.empty();
        var world = WorldBridge1122.wrap(region);
        assertTrue(world.setBlockState(new BlockPos(3, 70, 5), hosted(new OreSand(), "ore").getDefaultState(), 2));
        assertTrue(world.setBlockState(new BlockPos(4, 70, 5), hosted(new Block(Material.ROCK), "rock").getDefaultState(), 2));
        assertEquals(List.of("3 70 5 itself 2"), region.ticks);
    }
}
