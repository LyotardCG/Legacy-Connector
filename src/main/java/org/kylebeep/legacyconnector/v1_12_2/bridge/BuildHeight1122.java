package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.world.ChunkCache;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * The build range behind a 1.12.2 position check that hard-codes 0..255 ({@code pos.getY() < 0}); the loader's {@code PosHeightChecks} asks here
 * with what the calling method holds (a world, entity or tile entity). Generation views, {@code legacy.deepWorld1122 = false} and a caller that
 * holds no world keep 1.12's range (see {@link World#mcc$buildBottom()}).
 */
public final class BuildHeight1122 {
    private BuildHeight1122() {}

    /** The lowest y (0 in 1.12.2). */
    public static int bottom(Object context) {
        World world = worldOf(context);
        return world == null ? 0 : world.mcc$buildBottom();
    }

    /** A void threshold an entity compares its own height with ({@code posY < 0}), counted from the bottom of the level it is in. */
    public static double shiftBottom(Object entity, double threshold) {
        return threshold + bottom(entity);
    }

    /** One above the highest y (256 in 1.12.2). */
    public static int top(Object context) {
        World world = worldOf(context);
        return world == null ? 256 : world.mcc$buildTop();
    }

    /** The highest y (255 in 1.12.2). */
    public static int lastY(Object context) {
        return top(context) - 1;
    }

    private static World worldOf(Object context) {
        if (context instanceof World w) return w;
        if (context instanceof ChunkCache c) return c.mcc$world();
        if (context instanceof TileEntity t) return t.getWorld();
        if (context instanceof Entity e) return Entity.mcc$get$world(e);
        return null;
    }
}
