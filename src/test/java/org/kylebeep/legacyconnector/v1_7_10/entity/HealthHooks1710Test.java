package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import testmod1710.Healed1710;

/** The game heals and hurts a mod's mob through the mod's own {@code heal} and {@code setHealth}, and their super calls reach the game's once. */
class HealthHooks1710Test {
    /** Notes what reaches the game's own methods. */
    static class Host extends LegacyMobHost {
        List<String> game;

        Host() {
            super(null, null, null);
        }

        @Override
        public void mcc$superSetHealth(float health) {
            game.add("set " + health);
        }

        @Override
        public void mcc$superHeal(float amount) {
            game.add("heal " + amount);
        }
    }

    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static Host host(Entity legacy) throws ReflectiveOperationException {
        Host host = Allocated.of(Host.class);
        host.game = new ArrayList<>();
        Allocated.set(host, LegacyMobHost.class, "legacy", legacy);
        Allocated.set(legacy, Entity.class, "mcc$entity", host);
        return host;
    }

    @Test
    void theGameAsksTheMod() throws ReflectiveOperationException {
        var golem = Allocated.of(Healed1710.Golem.class);
        golem.asked = new ArrayList<>();
        Host host = host(golem);
        host.setHealth(12.0F);
        host.heal(3.0F);
        host.heal(100.0F);
        assertEquals(List.of("set 12.0", "heal 3.0", "heal 100.0"), golem.asked);
        assertEquals(List.of("set 12.0", "heal 3.0"), host.game, "a heal the mod refuses stays away");
    }

    @Test
    void aMobWithoutItsOwnMethodsReachesTheGameDirectly() throws ReflectiveOperationException {
        var plain = Allocated.of(Healed1710.Plain.class);
        Host host = host(plain);
        plain.setHealth(5.0F);
        plain.heal(2.0F);
        assertEquals(List.of("set 5.0", "heal 2.0"), host.game);
    }
}
