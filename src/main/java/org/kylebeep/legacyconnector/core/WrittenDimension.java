package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * The number a mod wrote to {@code entity.dimension} (Minecraft 1.12.2 and older) before it moves the entity itself. Mods carried a copy of the game's own
 * {@code transferPlayerToDimension}, which writes the field first and then asks for the world of {@code player.dimension}: with the write lost they got the
 * world the player was leaving, and the player stayed there (#106).
 *
 * <p>The entity is where its level is, so the number counts only while the move is under way: until the entity is in another level, or the server's next tick
 * when nothing moved it.
 */
public final class WrittenDimension {
    private final int dimension;
    private final Object from;
    private final int tick;

    WrittenDimension(int dimension, Object from, int tick) {
        this.dimension = dimension;
        this.from = from;
        this.tick = tick;
    }

    /** What to keep for a write, or null where no move can follow (a client's entity). */
    public static WrittenDimension of(Entity entity, int dimension) {
        return entity.level() instanceof ServerLevel level ? new WrittenDimension(dimension, level, level.getServer().getTickCount()) : null;
    }

    /** The dimension legacy code reads: the written one during its move, else that of the level. */
    public static int read(WrittenDimension written, Entity entity, int actual) {
        return written == null || !(entity.level() instanceof ServerLevel level) ? actual : written.read(level, level.getServer().getTickCount(), actual);
    }

    int read(Object level, int now, int actual) {
        return level == from && now == tick ? dimension : actual;
    }
}
