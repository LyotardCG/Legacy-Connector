package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * 1.16's {@code ShulkerSharedHelper} (MCP ShulkerAABBHelper; forward stage A1, mc-classes.tsv): the space a shulker box lid needs to open, which
 * shulker-like blocks test for collisions before opening. 1.17 moved it into {@code Shulker.getProgressDeltaAabb}; 1.16's box, 1.16's algorithm.
 */
public final class ShulkerSharedHelper1165 {
    private ShulkerSharedHelper1165() {
    }

    /** The half block in front of the box's face, in the block next to it. */
    public static AABB openBoundingBox(BlockPos pos, Direction direction) {
        return Shapes.block().bounds()
                .expandTowards(0.5F * direction.getStepX(), 0.5F * direction.getStepY(), 0.5F * direction.getStepZ())
                .contract(direction.getStepX(), direction.getStepY(), direction.getStepZ())
                .move(pos.relative(direction));
    }
}
