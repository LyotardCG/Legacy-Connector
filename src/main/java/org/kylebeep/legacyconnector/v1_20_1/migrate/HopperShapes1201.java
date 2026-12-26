package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The hopper's pick-up area as a shape (until 1.20.1; 1.21.1 asks for a box, {@code Hopper.getSuckAabb()}). */
public final class HopperShapes1201 {
    private static VoxelShape above;
    private static VoxelShape suck;

    private HopperShapes1201() {}

    /** {@code Hopper.ABOVE}: the block above the hopper. */
    public static synchronized VoxelShape above() {
        if (above == null) above = Block.box(0.0, 16.0, 0.0, 16.0, 32.0, 16.0);
        return above;
    }

    /** {@code Hopper.SUCK}: the hopper's inside and the block above it. */
    public static synchronized VoxelShape suck() {
        if (suck == null) suck = Shapes.or(Round12Compat.hopperInside(), above());
        return suck;
    }

    /** {@code hopper.getSuckShape()}. */
    public static VoxelShape suckShape(Hopper hopper) {
        AABB box = hopper.getSuckAabb();
        return box.equals(Hopper.SUCK_AABB) ? suck() : Shapes.create(box);
    }

    /** The answer of a mod's own {@code getSuckShape()} for the game's box question (an empty shape: a box that touches nothing). */
    public static AABB suckBox(VoxelShape shape) {
        return shape == null || shape.isEmpty() ? new AABB(0, 0, 0, 0, 0, 0) : shape.bounds();
    }

    /** {@code hopper.getLevel()} (until 1.16): the block entity's or the minecart's level. */
    public static net.minecraft.world.level.Level level(Hopper hopper) {
        if (hopper instanceof net.minecraft.world.level.block.entity.BlockEntity block) return block.getLevel();
        return hopper instanceof net.minecraft.world.entity.Entity entity ? entity.level() : null;
    }
}
