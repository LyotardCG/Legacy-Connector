package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;

/**
 * 1.16's entity queries of a world with a filter took {@code null} for "no filter": the chunk sections tested {@code filter == null || filter.test(e)}.
 * 1.17 tests the predicate unconditionally, so a 1.16 caller passing {@code null} (alexsmobs' cockroach looks for its band that way) threw in the
 * server tick. Stage A1 rows send the filtered queries here; {@code null} becomes a filter that takes every entity, any other filter is passed on.
 */
public final class EntityQueries1165 {
    private EntityQueries1165() {}

    private static final Predicate<Object> ANY = e -> true;

    @SuppressWarnings("unchecked")
    private static <T> Predicate<? super T> orAny(Predicate<? super T> filter) {
        return filter != null ? filter : (Predicate<? super T>) ANY;
    }

    /** {@code level.getEntitiesOfClass(type, box, filter)} (1.16 {@code getEntitiesWithinAABB}); also 1.16's {@code getLoadedEntitiesOfClass}. */
    public static <T extends Entity> List<T> getEntitiesOfClass(EntityGetter level, Class<T> type, AABB box, Predicate<? super T> filter) {
        return level.getEntitiesOfClass(type, box, orAny(filter));
    }

    /** {@code level.getEntities(except, box, filter)} (1.16 {@code getEntitiesInAABBexcluding}). */
    public static List<Entity> getEntities(EntityGetter level, Entity except, AABB box, Predicate<? super Entity> filter) {
        return level.getEntities(except, box, orAny(filter));
    }
}
