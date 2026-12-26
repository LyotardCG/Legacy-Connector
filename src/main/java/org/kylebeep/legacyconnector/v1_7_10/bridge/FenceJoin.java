package org.kylebeep.legacyconnector.v1_7_10.bridge;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Whether a fence of the game joins a mod's fence. The mod's fences carry {@code minecraft:fences} for leads and their knots, and the game's fences
 * join what carries it; the old ones had rules of their own.
 */
public final class FenceJoin {
    private FenceJoin() {}

    /**
     * 1.7.10 {@code BlockFence.canConnectFenceTo}: itself, the game's gate and solid cubes, so never another block that is a fence. 1.12.2
     * {@code canConnectTo}: a fence of the same material. Null: the block is no old fence, the game decides.
     */
    public static Boolean joins(boolean wooden, BlockState neighbour) {
        if (neighbour.getBlock() instanceof org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter) return false;
        if (neighbour.getBlock() instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block host
                && host.legacy() instanceof legacyconnector.v1_12_2.net.minecraft.block.BlockFence fence) return joins(wooden, fence);
        return null;
    }

    static boolean joins(boolean wooden, legacyconnector.v1_12_2.net.minecraft.block.BlockFence fence) {
        return fence.getDefaultState().getMaterial() == (wooden ? legacyconnector.v1_12_2.net.minecraft.block.material.Material.WOOD
                : legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK);
    }
}
