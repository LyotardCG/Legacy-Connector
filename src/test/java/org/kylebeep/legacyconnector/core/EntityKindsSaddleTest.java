package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mob a generator made changes its kind while it rides or is ridden: nothing may look at the level, which would wait for the chunk being made. */
class EntityKindsSaddleTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.entities();
    }

    /** As a living rider does: the place to stand is looked for beside a mount that is still there. */
    private static final class Rider extends PrimedTnt {
        Rider(net.minecraft.world.level.Level level) {
            super(EntityType.TNT, level);
        }

        @Override public void stopRiding() {
            Entity mount = getVehicle();
            super.stopRiding();
            if (mount != null) assertTrue(isRemoved() || mount.isRemoved(), "LivingEntity.dismountVehicle asks the level");
        }
    }

    @Test
    void theNewOneTakesTheOldOnesPlaceInTheSaddle() throws Exception {
        var level = Allocated.of(net.minecraft.client.multiplayer.ClientLevel.class); // its game events go nowhere
        Entity mount = new Rider(level), old = new Rider(level), rider = new Rider(level), fresh = new Rider(level);
        assertTrue(old.startRiding(mount, true));
        assertTrue(rider.startRiding(old, true));
        EntityKinds.replaceInSaddle(old, fresh);
        assertTrue(old.isRemoved());
        assertSame(mount, fresh.getVehicle());
        assertSame(fresh, rider.getVehicle());
        assertEquals(java.util.List.of(fresh), mount.getPassengers());
        assertEquals(java.util.List.of(rider), fresh.getPassengers());
        assertTrue(old.getPassengers().isEmpty());
    }
}
