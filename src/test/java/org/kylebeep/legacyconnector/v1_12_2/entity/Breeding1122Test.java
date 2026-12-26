package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIMate;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.stats.StatBase;
import legacyconnector.v1_12_2.net.minecraft.stats.StatList;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The birth of a mod's animal asks Forge's BabyEntitySpawnEvent, and the player who fed the pair is credited. */
class Breeding1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Feeder extends EntityPlayerMP {
        List<StatBase> earned;

        private Feeder() {
            super((net.minecraft.server.level.ServerPlayer) null);
        }

        @Override public void addStat(StatBase stat) { earned.add(stat); }
        @Override public net.minecraft.server.level.ServerPlayer mcc$serverPlayer() { return null; }
    }

    /** Made without a constructor. */
    static class Cow extends EntityCow {
        EntityPlayerMP fedBy;
        Cow child;
        List<Integer> ages;
        int calmed;

        private Cow() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        static Cow make() throws ReflectiveOperationException {
            var cow = Allocated.of(Cow.class);
            cow.ages = new ArrayList<>();
            return cow;
        }

        @Override public EntityPlayerMP getLoveCause() { return fedBy; }
        @Override public EntityCow createChild(EntityAgeable mate) { return child; }
        @Override public void setGrowingAge(int age) { ages.add(age); }
        @Override public void resetInLove() { calmed++; }
        @Override public void setLocationAndAngles(double x, double y, double z, float yaw, float pitch) { throw new Placed(); }
        @Override public double mcc$x() { return 0; }
        @Override public double mcc$y() { return 0; }
        @Override public double mcc$z() { return 0; }
    }

    /** The child is on its way into the world, which this test has not. */
    static class Placed extends RuntimeException {
    }

    public static class Listener {
        final List<BabyEntitySpawnEvent> heard = new ArrayList<>();
        boolean cancel;
        EntityAgeable other;

        @SubscribeEvent
        public void born(BabyEntitySpawnEvent event) {
            heard.add(event);
            if (other != null) event.setChild(other);
            if (cancel) event.setCanceled(true);
        }
    }

    private final Listener listener = new Listener();
    private Cow cow;
    private Cow mate;
    private Feeder player;

    @BeforeEach
    void listen() throws Exception {
        MinecraftForge.EVENT_BUS.register(listener);
        cow = Cow.make();
        mate = Cow.make();
        cow.child = Cow.make();
        player = Allocated.of(Feeder.class);
        player.earned = new ArrayList<>();
        mate.fedBy = player;
    }

    @AfterEach
    void leave() {
        MinecraftForge.EVENT_BUS.unregister(listener);
    }

    /** Whether a child was put into the world. */
    private boolean breed() throws Exception {
        var task = Allocated.of(EntityAIMate.class);
        Allocated.set(task, EntityAIMate.class, "animal", cow);
        Allocated.set(task, EntityAIMate.class, "targetMate", mate);
        var birth = EntityAIMate.class.getDeclaredMethod("spawnBaby");
        birth.setAccessible(true);
        try {
            birth.invoke(task);
            return false;
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (!(e.getCause() instanceof Placed)) throw e;
            return true;
        }
    }

    @Test
    void theEventIsAskedAndThePlayerCredited() throws Exception {
        assertTrue(breed());
        var event = listener.heard.get(0);
        assertSame(cow, event.getParentA());
        assertSame(mate, event.getParentB());
        assertSame(player, event.getCausedByPlayer());
        assertEquals(List.of(StatList.ANIMALS_BRED), player.earned);
        assertEquals(List.of(6000), cow.ages);
        assertEquals(List.of(-24000), cow.child.ages);
    }

    @Test
    void aCancelledBirthCostsThePairItsTime() throws Exception {
        listener.cancel = true;
        assertFalse(breed());
        assertEquals(List.of(6000), cow.ages);
        assertEquals(List.of(6000), mate.ages);
        assertEquals(1, cow.calmed);
        assertEquals(1, mate.calmed);
        assertTrue(player.earned.isEmpty());
        assertTrue(cow.child.ages.isEmpty());
    }

    @Test
    void theListenersChildIsBornInstead() throws Exception {
        var other = Cow.make();
        listener.other = other;
        assertTrue(breed());
        assertEquals(List.of(-24000), other.ages);
        assertTrue(cow.child.ages.isEmpty());
        // also where the animals themselves made none
        cow.child = null;
        assertTrue(breed());
    }
}
