package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.material.Fluid;

/**
 * 1.18.2 and 1.19.2's {@code BlockPredicate.matchesBlock(Block, Vec3i)} and {@code matchesFluid(Fluid, Vec3i)} (forward stage C): 1.19.3 put the offset
 * first and kept only the varargs forms. The list and tag forms are {@code =swap} rows of the same table.
 */
public final class BlockPredicates1192 {
    private BlockPredicates1192() {}

    public static BlockPredicate matchesBlock(Block block, Vec3i offset) {
        return BlockPredicate.matchesBlocks(offset, block);
    }

    public static BlockPredicate matchesFluid(Fluid fluid, Vec3i offset) {
        return BlockPredicate.matchesFluids(offset, fluid);
    }
}
