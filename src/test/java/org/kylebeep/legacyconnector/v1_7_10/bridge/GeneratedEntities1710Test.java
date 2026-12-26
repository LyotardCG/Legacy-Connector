package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/** The search a generator makes before it spawns (#758). The spawning itself needs a level and is not covered. */
class GeneratedEntities1710Test {
    @Test
    void aSearchAsksForItsClassInItsBox() {
        var q = new GeneratedEntities1710.Question(Entity.class, new AABB(56, 10, 20, 116, 240, 80));
        assertFalse(q.asksFor(null, new AABB(86, 217, 50, 87, 219, 51)), "no entity");
        assertEquals(q, new GeneratedEntities1710.Question(Entity.class, new AABB(56, 10, 20, 116, 240, 80)), "asked again, it is the same search");
        assertFalse(q.equals(new GeneratedEntities1710.Question(EntityLivingBase.class, q.box())));
    }

    @Test
    void nothingSpawnedAnswersNothing() {
        assertTrue(GeneratedEntities1710.search(new Object(), Entity.class, new AABB(0, 0, 0, 1, 1, 1), null).isEmpty());
    }
}
