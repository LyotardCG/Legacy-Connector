package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/** 1.16 entity queries took a null filter for "no filter"; {@link EntityQueries1165} hands 1.21.1 one that takes every entity. */
class EntityQueries1165Test {
    /** A level that records the filter it was asked with (the 1.21.1 lookups test it unconditionally). */
    private static final class Recording implements EntityGetter {
        Predicate<?> filter;

        @Override
        public List<Entity> getEntities(Entity except, AABB box, Predicate<? super Entity> filter) {
            this.filter = filter;
            return List.of();
        }

        @Override
        public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> test, AABB box, Predicate<? super T> filter) {
            this.filter = filter;
            return List.of();
        }

        @Override
        public List<? extends Player> players() {
            return List.of();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void aNullFilterTakesEveryEntityAndAnotherIsPassedOn() {
        Recording level = new Recording();
        AABB box = new AABB(0, 0, 0, 1, 1, 1);

        EntityQueries1165.getEntitiesOfClass(level, Entity.class, box, null);
        assertNotNull(level.filter);
        assertTrue(((Predicate<Object>) level.filter).test("any entity"));

        EntityQueries1165.getEntities(level, null, box, null);
        assertNotNull(level.filter);
        assertTrue(((Predicate<Object>) level.filter).test("any entity"));

        Predicate<Entity> mine = e -> false;
        EntityQueries1165.getEntities(level, null, box, mine);
        assertSame(mine, level.filter);
        EntityQueries1165.getEntitiesOfClass(level, Entity.class, box, mine);
        assertSame(mine, level.filter);
    }
}
