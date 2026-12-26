package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Block entities that turn with the structure they stand in: up to 1.16 a structure template called {@code mirror} and {@code rotate} of each block entity
 * it had placed and loaded; 1.17 removed both, so a mod's block entity (a spreader's aim, a lift's facing) kept the direction of the saved template.
 * {@code TemplateTurn1165Mixin} asks the overrides, which forward/1.16.5/mc-bridges.tsv marks with the interfaces here.
 */
public final class Turned1165 {
    private Turned1165() {}

    /** A block entity with its own {@code mirror}. */
    public interface Mirrors {
        void mirror(Mirror mirror);
    }

    /** A block entity with its own {@code rotate}. */
    public interface Rotates {
        void rotate(Rotation rotation);
    }

    public static void turn(BlockEntity placed, Mirror mirror, Rotation rotation) {
        turn((Object) placed, mirror, rotation);
    }

    /** The mirror first, then the rotation, as the template turns its blocks. */
    static void turn(Object placed, Mirror mirror, Rotation rotation) {
        if (placed instanceof Mirrors own) own.mirror(mirror);
        if (placed instanceof Rotates own) own.rotate(rotation);
    }
}
