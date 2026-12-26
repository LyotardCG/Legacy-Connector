package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import testmod1710.Despawners1710;

/** Which of 1.7.10's mobs go when no player is near, for the mods' mobs that extend them. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class CanDespawn1710Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void golemsAndVillagersStay() throws ReflectiveOperationException {
        assertFalse(Allocated.of(Despawners1710.Golem.class).mcc$canDespawn());
        assertFalse(Allocated.of(Despawners1710.Villager.class).mcc$canDespawn());
    }

    @Test
    void aZombieStaysWhileItIsCured() throws ReflectiveOperationException {
        var zombie = Allocated.of(Despawners1710.Zombie.class);
        assertTrue(zombie.mcc$canDespawn());
        zombie.cured = true;
        assertFalse(zombie.mcc$canDespawn());
    }

    @Test
    void wolvesAndOcelotsGoWhenWildAndTwoMinutesOld() throws ReflectiveOperationException {
        var wolf = Allocated.of(Despawners1710.Wolf.class);
        var ocelot = Allocated.of(Despawners1710.Ocelot.class);
        for (int age : new int[] {2400, 2401}) {
            Entity.mcc$set$ticksExisted(wolf, age);
            Entity.mcc$set$ticksExisted(ocelot, age);
            assertEquals(age > 2400, wolf.mcc$canDespawn());
            assertEquals(age > 2400, ocelot.mcc$canDespawn());
        }
        wolf.tamed = ocelot.tamed = true;
        assertFalse(wolf.mcc$canDespawn());
        assertFalse(ocelot.mcc$canDespawn());
    }

    /** The same mobs as a mod of {@code version} has them: its classes in a class loader of their own. */
    private static Object old(String version, String name) throws Exception {
        var loader = new ClassLoader(CanDespawn1710Test.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String n, boolean resolve) throws ClassNotFoundException {
                if (!n.startsWith("testmod1710.Despawners1710")) return super.loadClass(n, resolve);
                Class<?> known = findLoadedClass(n);
                if (known != null) return known;
                try (var in = getParent().getResourceAsStream(n.replace('.', '/') + ".class")) {
                    byte[] b = in.readAllBytes();
                    return defineClass(n, b, 0, b.length);
                } catch (java.io.IOException e) {
                    throw new ClassNotFoundException(n, e);
                }
            }
        };
        var ids = legacyconnector.v1_6_4.net.minecraft.util.Ids.enter(version, loader);
        legacyconnector.v1_6_4.net.minecraft.util.Ids.leave(ids);
        return Allocated.of(loader.loadClass("testmod1710.Despawners1710$" + name));
    }

    private static boolean goes(Object mob, String... yes) throws Exception {
        for (String field : yes) mob.getClass().getField(field).setBoolean(mob, true);
        boolean goes = ((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) mob).mcc$canDespawn();
        for (String field : yes) mob.getClass().getField(field).setBoolean(mob, false);
        return goes;
    }

    @Test
    void theRulesBefore16() throws Exception {
        for (String version : new String[] {"1.5.2", "1.4.7"}) {
            Object wolf = old(version, "Wolf"), ocelot = old(version, "Ocelot"), zombie = old(version, "Zombie");
            assertFalse(goes(wolf));
            assertTrue(goes(wolf, "angry"));
            assertEquals(version.equals("1.4.7"), goes(wolf, "angry", "tamed"));
            assertTrue(goes(ocelot));
            assertFalse(goes(ocelot, "tamed"));
            assertTrue(goes(zombie, "cured"));
            assertFalse(goes(old(version, "Golem")));
            assertFalse(goes(old(version, "Villager")));
        }
        Object wolf = old("1.6.4", "Wolf"), ocelot = old("1.6.4", "Ocelot");
        assertFalse(goes(wolf, "angry"));
        assertFalse(goes(ocelot));
        Entity.mcc$set$ticksExisted((Entity) wolf, 2401);
        assertTrue(goes(wolf));
        assertFalse(goes(old("1.6.4", "Zombie"), "cured"));
    }

    @Test
    void aChickenGoesOnlyAsAJockeysMount() throws ReflectiveOperationException {
        var chicken = Allocated.of(Despawners1710.Chicken.class);
        assertFalse(chicken.mcc$canDespawn());
        chicken.func_152117_i(true);
        assertTrue(chicken.mcc$canDespawn());
    }

    @Test
    void theSameIn1122() throws ReflectiveOperationException {
        var chicken = Allocated.of(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityChicken.class);
        assertFalse(chicken.mcc$canDespawn());
        chicken.setChickenJockey(true);
        assertTrue(chicken.mcc$canDespawn());
    }
}
