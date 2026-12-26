package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.BlockFence;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's fences join a 1.12.2 mod's fence of their own material only. */
class FenceJoinTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void byMaterial() {
        assertTrue(FenceJoin.joins(true, new BlockFence(Material.WOOD)));
        assertFalse(FenceJoin.joins(false, new BlockFence(Material.WOOD)));
        assertTrue(FenceJoin.joins(false, new BlockFence(Material.ROCK)));
        assertFalse(FenceJoin.joins(true, new BlockFence(Material.IRON)));
        assertFalse(FenceJoin.joins(false, new BlockFence(Material.IRON)));
        assertNull(FenceJoin.joins(true, Blocks.OAK_FENCE.defaultBlockState()), "the game's own business");
    }

    /** 1.7.10 {@code canConnectFenceTo}, read from its bytecode: itself, the gate, and solid cubes but gourds. */
    @Test
    void whatA1710FenceJoins() {
        var wood = legacyconnector.v1_7_10.net.minecraft.block.material.Material.wood;
        var fence = new legacyconnector.v1_7_10.net.minecraft.block.BlockFence("a", wood);
        var other = new legacyconnector.v1_7_10.net.minecraft.block.BlockFence("b", wood);
        var around = new java.util.HashMap<Integer, legacyconnector.v1_7_10.net.minecraft.block.Block>();
        around.put(1, fence);
        around.put(2, other);
        around.put(3, legacyconnector.v1_7_10.net.minecraft.init.Blocks.fence_gate);
        around.put(4, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone);
        around.put(5, legacyconnector.v1_7_10.net.minecraft.init.Blocks.pumpkin);
        around.put(6, legacyconnector.v1_7_10.net.minecraft.init.Blocks.fence);
        var world = (legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess) java.lang.reflect.Proxy.newProxyInstance(FenceJoinTest.class.getClassLoader(),
                new Class<?>[] {legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess.class}, (self, method, args) -> around.get((Integer) args[0]));
        var joined = new java.util.ArrayList<Integer>();
        for (int x = 1; x <= 6; x++) if (fence.canConnectFenceTo(world, x, 0, 0)) joined.add(x);
        assertEquals(java.util.List.of(1, 3, 4), joined);
    }
}
