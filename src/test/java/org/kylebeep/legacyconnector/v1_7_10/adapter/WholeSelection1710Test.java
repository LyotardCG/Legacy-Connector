package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A door of several blocks (MalisisDoors' rusty hatch, 2x3x2 cells) answers one box from each of them: a flat lid in one layer of its cells. */
class WholeSelection1710Test {
    private static final AxisAlignedBB LID = AxisAlignedBB.getBoundingBox(10, 65, 20, 12, 65.125, 22);

    @Test void theLidIsTheTargetThroughACellBelowIt() {
        var shape = LegacyBlockCore.wholeSelection(LID, new BlockPos(10, 63, 20), new Vec3(10.5, 62, 20.5), new Vec3(10.5, 67, 20.5));
        assertEquals(new AABB(0, 2, 0, 2, 2.125, 2), shape.bounds());
        var hit = shape.clip(new Vec3(10.5, 62, 20.5), new Vec3(10.5, 67, 20.5), new BlockPos(10, 63, 20));
        assertEquals(65, hit.getLocation().y, 1e-6);
        assertEquals(new BlockPos(10, 63, 20), hit.getBlockPos());
    }

    @Test void theLidIsOutlinedWholeFromItsOwnCell() {
        var shape = LegacyBlockCore.wholeSelection(LID, new BlockPos(11, 65, 21), new Vec3(11.5, 68, 21.5), new Vec3(11.5, 63, 21.5));
        assertEquals(new AABB(-1, 0, -1, 1, 0.125, 1), shape.bounds());
    }

    @Test void aLookPastTheLidOrABoxInsideItsCellKeepsTheOrdinaryShape() {
        assertNull(LegacyBlockCore.wholeSelection(LID, new BlockPos(10, 63, 20), new Vec3(10.5, 63.5, 18), new Vec3(10.5, 63.5, 25)));
        assertNull(LegacyBlockCore.wholeSelection(AxisAlignedBB.getBoundingBox(10.25, 65, 20.25, 10.75, 65.5, 20.75), new BlockPos(10, 65, 20),
                new Vec3(10.5, 68, 20.5), new Vec3(10.5, 63, 20.5)));
        assertNull(LegacyBlockCore.wholeSelection(AxisAlignedBB.getBoundingBox(0, 0, 0, 0, 0, 0), new BlockPos(10, 65, 20),
                new Vec3(10.5, 68, 20.5), new Vec3(10.5, 63, 20.5)), "an empty selection box");
    }

    /** An open lid seen from above and outside: the look enters the door's cells a block above and beside where it meets the panel (the log of #667's client run). */
    @Test void aClickNamesTheCellItMeetsTheBoxIn() {
        var panel = AxisAlignedBB.getBoundingBox(0.125, 150.25, -0.25, 1.875, 152, -0.125);
        Vec3 eye = new Vec3(0.5, 154.62, -3.5), end = eye.add(new Vec3(1.0, 151.7, -0.1875).subtract(eye).normalize().scale(6));
        assertEquals(new BlockPos(0, 151, -1), LegacyBlockCore.meetingCell(panel, eye, end));
        assertFalse(LegacyBlockCore.clickAccepted(panel, new BlockPos(0, 152, -2), eye, end), "the first cell on the way is refused");
        assertTrue(LegacyBlockCore.clickAccepted(panel, new BlockPos(0, 151, -1), eye, end));
    }

    @Test void theUndersideAndTheTopOfALidBelongToItsOwnCell() {
        assertEquals(new BlockPos(10, 65, 20), LegacyBlockCore.meetingCell(LID, new Vec3(10.5, 62, 20.5), new Vec3(10.5, 67, 20.5)));
        var flush = AxisAlignedBB.getBoundingBox(10, 65.875, 20, 12, 66, 22); // its top is the border to the next cell
        assertEquals(new BlockPos(10, 65, 20), LegacyBlockCore.meetingCell(flush, new Vec3(10.5, 68, 20.5), new Vec3(10.5, 63, 20.5)));
        assertNull(LegacyBlockCore.meetingCell(LID, new Vec3(10.5, 65.05, 20.5), new Vec3(10.5, 63, 20.5)), "from inside");
    }
}
