package org.kylepitcock.legacyconnector.v1_16_5.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * 1.16's {@code MutableBoundingBox} constructors for a mod's own subclass (the loader's {@code SuperStandIn1165Pass} makes a class extend this one when
 * its constructor calls the column constructor 1.17 removed). {@code (x0, z0, x1, z1)} was a box of every height 1.16 built at (1 to 512); the
 * others are the game's, spelled as 1.16 had them, since the subclass's every super call comes here.
 */
public class BoundingBox1165 extends BoundingBox {
    /** 1.16 {@code MutableBoundingBox(minX, minZ, maxX, maxZ)}: heights 1 to 512. */
    public BoundingBox1165(int minX, int minZ, int maxX, int maxZ) {
        super(minX, 1, minZ, maxX, 512, maxZ);
    }

    public BoundingBox1165(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        super(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** 1.16 {@code MutableBoundingBox(box)}: a copy. */
    public BoundingBox1165(BoundingBox box) {
        super(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    /** 1.16 {@code MutableBoundingBox(a, b)}: the box between two corners. */
    public BoundingBox1165(Vec3i a, Vec3i b) {
        super(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }

    public BoundingBox1165(BlockPos pos) {
        super(pos);
    }
}
