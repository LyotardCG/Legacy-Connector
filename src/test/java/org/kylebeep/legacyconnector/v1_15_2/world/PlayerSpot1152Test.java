package org.kylebeep.legacyconnector.v1_15_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** The columns a 1.15 dimension is asked for when a player appears in it. */
class PlayerSpot1152Test {
    private static final BlockPos SPAWN = new BlockPos(100, 64, -200);

    @Test
    void everyColumnWithinTheRadiusIsAskedOnce() {
        for (int radius : new int[] {0, 1, 5, 10}) {
            Set<BlockPos> asked = new HashSet<>();
            int[] calls = new int[1];
            assertNull(ModDimensions1152.search(SPAWN, radius, new Random(3), (x, z) -> {
                calls[0]++;
                asked.add(new BlockPos(x, 0, z));
                return null;
            }, p -> true));
            int side = radius * 2 + 1;
            assertEquals(side * side, calls[0]);
            assertEquals(side * side, asked.size());
            assertTrue(asked.stream().allMatch(p -> Math.abs(p.getX() - 100) <= radius && Math.abs(p.getZ() + 200) <= radius));
        }
    }

    @Test
    void aPlaceWhereThePlayerDoesNotFitIsPassedOver() {
        assertEquals(new BlockPos(98, 70, -201), ModDimensions1152.search(SPAWN, 3, new Random(5), (x, z) -> new BlockPos(x, 70, z),
                p -> p.getX() == 98 && p.getZ() == -201));
    }

    @Test
    void aHugeRadiusEnds() {
        int[] calls = new int[1];
        assertNull(ModDimensions1152.search(SPAWN, 29_000_000, new Random(7), (x, z) -> {
            calls[0]++;
            return null;
        }, p -> true));
        assertEquals(ModDimensions1152.MAX_COLUMNS, calls[0]);
    }
}
