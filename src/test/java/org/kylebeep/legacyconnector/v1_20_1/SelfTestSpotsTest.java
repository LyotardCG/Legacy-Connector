package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** The in-place self test gives each block a spot of its own, whose cleared surroundings (two blocks around, one below, three above) touch no other spot. */
class SelfTestSpotsTest {
    @Test
    void surroundingsOfTheSpotsDoNotOverlap() {
        BlockPos at = new BlockPos(100, 220, -50);
        int spots = SelfTest1201.ROW * SelfTest1201.ROW * SelfTest1201.LAYERS;
        Set<BlockPos> used = new HashSet<>();
        for (int i = 0; i < spots; i++) {
            BlockPos pos = SelfTest1201.spot(at, i);
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 3, 2))) assertTrue(used.add(p.immutable()), "spot " + i);
            // the spawn chunks reach at least 32 blocks to each side; the block self test tries values from 27 above this height on
            assertTrue(Math.abs(pos.getX() - at.getX()) + 2 <= 32 && Math.abs(pos.getZ() - at.getZ()) + 2 <= 32, "spot " + i + " leaves the spawn chunks");
            assertTrue(pos.getY() + 3 < at.getY() + 27, "spot " + i + " reaches the other test");
        }
        assertEquals(SelfTest1201.spot(at, 0), SelfTest1201.spot(at, spots));
    }
}
