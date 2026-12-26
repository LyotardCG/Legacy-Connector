package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import testmod1710.Begun1710;

/** The game's constructor sets a mob's full health through the mob's own {@code setHealth}. */
class StartHealth1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    private static final class Host extends LegacyMobHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Level level) {
            super((EntityType) EntityType.ZOMBIE, level, null);
        }

        /** Gives the mob's type its size through a mixin, which a unit test has not. */
        @Override
        public void mcc$setSize(float width, float height) {}

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    @Test
    void theModsOwnMethodIsAsked() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var host = new Host(level);
        Begun1710.Weak.asked = 0;
        assertNotNull(LegacyHosts.construct(Begun1710.Weak.class, host, level));
        assertEquals(host.getMaxHealth(), Begun1710.Weak.asked);
        assertEquals(7.0F, host.getHealth());
    }

    @Test
    void aMobWhoseMethodFailsThatEarlyIsMadeWithFullHealth() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var host = new Host(level);
        host.setHealth(3.0F);
        assertNotNull(LegacyHosts.construct(Begun1710.Early.class, host, level));
        assertEquals(host.getMaxHealth(), host.getHealth());
    }

    @Test
    void aViewOfALivingEntityLeavesItsHealthAlone() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var host = new Host(level);
        host.setHealth(3.0F);
        EntityBridge.construct(host, () -> new Begun1710.Weak(null));
        assertEquals(3.0F, host.getHealth());
    }
}
