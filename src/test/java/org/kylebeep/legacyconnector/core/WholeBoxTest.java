package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A door three blocks high whose every block answers the whole door's box. */
class WholeBoxTest {
    private static final AABB DOOR = new AABB(10, 60, 20, 11, 63, 20.125);
    private static final BlockPos TOP = new BlockPos(10, 62, 20), BOTTOM = new BlockPos(10, 60, 20);
    /** From above the door down to its lowest block: the look passes the top cell first, behind the panel's plane or before it. */
    private static final Vec3 EYE = new Vec3(10.5, 63.9, 21.5), END = new Vec3(10.5, 60.15, 19.9);

    private static boolean door(BlockPos p) {
        return p.getX() == 10 && p.getZ() == 20 && p.getY() >= 60 && p.getY() <= 62;
    }

    @Test
    void onlyTheCellTheLookEntersTheBoxInAnswers() {
        BlockPos met = WholeBox.meetingCell(DOOR, EYE, END);
        assertEquals(BOTTOM, met);
        assertTrue(WholeBox.target(DOOR, TOP, EYE, END, WholeBoxTest::door).isEmpty());
        assertEquals(new AABB(0, 0, 0, 1, 3, 0.125), WholeBox.target(DOOR, BOTTOM, EYE, END, WholeBoxTest::door).bounds());
    }

    @Test
    void aBoxNoOtherCellAnswersKeepsItsOwnPartWhenTheServerWouldRefuseTheClick() {
        assertFalse(WholeBox.clickAccepted(DOOR, TOP, EYE, END));
        assertEquals(new AABB(0, 0, 0, 1, 1, 0.125), WholeBox.target(DOOR, TOP, EYE, END, p -> false).bounds());
        BlockPos middle = new BlockPos(10, 61, 20);
        assertTrue(WholeBox.clickAccepted(DOOR, middle, EYE, END));
        assertEquals(3, WholeBox.target(DOOR, middle, EYE, END, p -> false).bounds().getYsize(), 1e-9);
    }

    @Test
    void onlyBoxesOutsideTheCellAreConcerned() {
        assertTrue(WholeBox.leaves(DOOR, TOP));
        assertFalse(WholeBox.leaves(new AABB(10, 60, 20, 11, 61, 21), BOTTOM));
        assertTrue(WholeBox.same(DOOR, DOOR.inflate(1e-9)));
        assertFalse(WholeBox.same(DOOR, DOOR.move(1, 0, 0)));
    }
}
