package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A villager a mod spawns gets a random profession; one whose class chooses it itself (1.5.2's hook) keeps that. */
class VillagerProfession1710Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    public static class Recording extends EntityVillager {
        List<Integer> set;

        public Recording() {
            super((World) null);
        }

        @Override
        public World mcc$world() {
            return world;
        }

        World world;

        @Override
        public void setProfession(int id) {
            set.add(id);
        }
    }

    public static class Choosing extends Recording {
        @Override
        public void initCreature() {
            setProfession(42);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Recording> T spawned(Class<T> type) throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) f.get(null);
        T villager = (T) unsafe.allocateInstance(type); // no level behind it
        villager.set = new ArrayList<>();
        villager.world = (World) unsafe.allocateInstance(World.class);
        villager.world.rand = new java.util.Random(1);
        villager.onSpawnWithEgg(null);
        return villager;
    }

    @Test
    void aSpawnedVillagerGetsAProfession() throws Exception {
        List<Integer> set = spawned(Recording.class).set;
        assertEquals(1, set.size());
        assertTrue(set.get(0) >= 0 && set.get(0) < 5, set.toString());
    }

    public static class Hired extends EntityVillager {
        int profession;

        public Hired(int profession) {
            super(null, profession);
        }

        public Hired() {
            super((World) null);
            profession += 10;
        }

        @Override
        public void setProfession(int id) {
            profession = id;
        }
    }

    @Test
    void theConstructorGivesTheProfession() {
        assertEquals(3, new Hired(3).profession);
        assertEquals(10, new Hired().profession);
    }

    @Test
    void itsOwnChoiceStays() throws Exception {
        assertEquals(List.of(42), spawned(Choosing.class).set);
    }
}
