package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.entity.Entity;

/**
 * Up to 1.16.5 a level moved an entity to the chunk section it had walked into in {@code updateChunkPos(entity)}, which a mod could cancel to keep the
 * entity where it was put (one that reaches over a chunk border). Since 1.17 the entity's section callback does it. The levels have the method back
 * ({@code ServerLevelChunkPosLegacy1165Mixin}, {@code ClientLevelChunkPosLegacy1165Mixin}); the callbacks ask it before they move an entity, only when
 * a translated mixin hooks it.
 */
public final class EntityChunkPos1165 {
    private EntityChunkPos1165() {}

    /** A level with {@code updateChunkPos} put back. */
    public interface Level {
        /** False when a hook cancelled {@code updateChunkPos(entity)}; true without one. */
        boolean legacyconnector$mayChangeSection(Entity entity);
    }

    /** Whether the entity keeps its section, whatever its position. */
    public static boolean stays(Object entity) {
        if (!(entity instanceof Entity)) return false;
        Entity moved = (Entity) entity;
        Object level = moved.level();
        return level instanceof Level && !((Level) level).legacyconnector$mayChangeSection(moved);
    }
}
