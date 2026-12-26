package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.RidingWither1122;

/** The wither and the dragon ride nothing, and a mod's mob built on them keeps that unless it answers itself. */
class BossesRideNothing1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class MyWither extends EntityWither {
        private MyWither() {
            super((World) null);
        }
    }

    static class MyDragon extends EntityDragon {
        private MyDragon() {
            super((World) null);
        }
    }

    static class MyCow extends EntityCow {
        private MyCow() {
            super((World) null);
        }
    }

    @Test
    void bossesRefuse() throws ReflectiveOperationException {
        assertEquals(false, HostForwards1122.canRide(Allocated.of(MyWither.class), null));
        assertEquals(false, HostForwards1122.canRide(Allocated.of(MyDragon.class), null));
    }

    @Test
    void aModsOwnAnswerCounts() throws ReflectiveOperationException {
        assertEquals(true, HostForwards1122.canRide(Allocated.of(RidingWither1122.class), null));
    }

    @Test
    void anyOtherMobIsLeftToTheGame() throws ReflectiveOperationException {
        assertNull(HostForwards1122.canRide(Allocated.of(MyCow.class), null));
    }
}
