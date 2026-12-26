package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

/** 1.16's {@code BoundingBox.getUnknownBox()}: a tree feature collects its blocks in one and gives up when it stayed empty. */
class UnknownBox1165Test {
    @Test
    void theUnknownBoxIsEmptyAndGrowsWithWhatIsAdded() {
        BoundingBox box = Misc1165.unknownBox();
        assertTrue(box.minX > box.maxX, "no block was added");
        Misc1165.expand(box, Misc1165.box(new BlockPos(3, 60, -4), new BlockPos(3, 60, -4)));
        Misc1165.expand(box, Misc1165.box(new BlockPos(5, 66, -7), new BlockPos(5, 66, -7)));
        assertEquals(new BoundingBox(3, 60, -7, 5, 66, -4), box);
    }
}
