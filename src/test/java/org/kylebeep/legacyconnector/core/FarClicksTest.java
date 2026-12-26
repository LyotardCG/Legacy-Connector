package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;

/** Which clicks outside a block's cell count: on the block's own shape, for mods whose server had no check. */
class FarClicksTest {
    @Test
    void onlyVersionsWithoutTheCheck() {
        for (String old : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1"}) assertTrue(FarClicks.unchecked(old), old);
        for (String checked : new String[] {"", "1.18.2", "1.19.2", "1.20.1", "1.12.2"}) assertFalse(FarClicks.unchecked(checked), checked);
    }

    @Test
    void aPointOnTheShapeOutsideTheCell() {
        BlockPos pos = new BlockPos(-10, 64, 20);
        VoxelShape tall = Shapes.or(Shapes.box(0, 0, 0, 1, 1, 1), Shapes.box(0.25, 1, 0.25, 0.75, 3, 0.75));
        assertTrue(FarClicks.onShape(tall, pos, new Vec3(-9.5, 66.8, 20.25)));
        assertEquals(2.3, FarClicks.distance(pos, new Vec3(-9.5, 66.8, 20.25)), 1.0E-9);
        assertFalse(FarClicks.onShape(tall, pos, new Vec3(-9.05, 66.8, 20.25)), "beside the upper part");
        assertFalse(FarClicks.onShape(tall, pos, new Vec3(-9.5, 64.5, 20.0)), "inside its cell: the game's own rule");
        assertFalse(FarClicks.onShape(Shapes.empty(), pos, new Vec3(-9.5, 66.8, 20.25)));
    }
}
