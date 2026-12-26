package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathFinder;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** Where the path of a 1.7.10 mob ends: half its width is taken off the target, since a path's point is the low corner of the blocks it covers. */
class PathTarget1710Test {
    /** The middle a mob of the width walks to at a path's point ({@code PathEntity.getVectorFromIndex}). */
    private static double middle(int point, float width) {
        return point + (int) (width + 1.0F) * 0.5D;
    }

    @Test
    void aWideMobEndsOnTheTargetAndNotBesideIt() {
        BlockPos end = PathFinder.mcc$target(3.0F, 10.5D, 64.0D, -4.5D);
        assertEquals(new BlockPos(9, 64, -6), end);
        assertEquals(11.0D, middle(end.getX(), 3.0F)); // without the half width 12.0
        assertEquals(-4.0D, middle(end.getZ(), 3.0F));
    }

    @Test
    void aSmallMobEndsInTheBlockItself() {
        assertEquals(new BlockPos(10, 64, -5), PathFinder.mcc$target(0.6F, 10.5D, 64.0D, -4.5D));
    }
}
