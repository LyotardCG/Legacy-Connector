package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityAgeable;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIMate;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.stats.AchievementList;
import legacyconnector.v1_7_10.net.minecraft.stats.StatBase;
import legacyconnector.v1_7_10.net.minecraft.stats.StatList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's cow bred by a player counts in that player's statistics and earns the cow achievement, before the pair's age changes. */
class Breeding1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Feeder extends EntityPlayerMP {
        List<StatBase> earned;

        private Feeder() {
            super((net.minecraft.server.level.ServerPlayer) null);
        }

        @Override
        public void triggerAchievement(StatBase stat) {
            earned.add(stat);
        }
    }

    /** Made without a constructor; the birth stops at the first age it sets, when the player's part is over. */
    static class Cow extends EntityCow {
        EntityPlayer fedBy;
        boolean barren;

        private Cow() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override public EntityPlayer func_146083_cb() { return fedBy; }
        @Override public EntityCow createChild(EntityAgeable mate) { return barren ? null : this; }
        @Override public void setGrowingAge(int age) { throw new Aged(); }
    }

    static class Aged extends RuntimeException {
    }

    private static void breed(Cow cow, Cow mate) throws Exception {
        var task = Allocated.of(EntityAIMate.class);
        Allocated.set(task, EntityAIMate.class, "theAnimal", cow);
        Allocated.set(task, EntityAIMate.class, "targetMate", mate);
        var birth = EntityAIMate.class.getDeclaredMethod("spawnBaby");
        birth.setAccessible(true);
        try {
            birth.invoke(task);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (!(e.getCause() instanceof Aged)) throw e;
        }
    }

    @Test
    void theFeedingPlayerIsCredited() throws Exception {
        var player = Allocated.of(Feeder.class);
        player.earned = new ArrayList<>();
        var cow = Allocated.of(Cow.class);
        var mate = Allocated.of(Cow.class);
        breed(cow, mate);
        assertEquals(List.of(), player.earned, "nobody fed them");
        mate.fedBy = player; // the first animal has no player: the mate's counts
        breed(cow, mate);
        assertEquals(List.of(StatList.animalsBredStat, AchievementList.breedCow), player.earned);
        cow.barren = true;
        breed(cow, mate);
        assertEquals(2, player.earned.size(), "no child, nothing earned");
    }
}
