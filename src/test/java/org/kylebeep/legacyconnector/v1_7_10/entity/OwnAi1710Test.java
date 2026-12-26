package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityJumpHelper;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityLookHelper;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathNavigate;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.control.LookControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnAi1710;

/** A mob whose class runs the look and jump helpers itself turns its head and jumps, once a tick. */
class OwnAi1710Test {
    private final int[] looks = {0}, jumps = {0};

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private <T extends OwnAi1710.Replaced> T mob(Class<T> type) throws Exception {
        T mob = Allocated.of(type);
        var host = Allocated.of(LegacyMobHost.class);
        Allocated.set(mob, Entity.class, "mcc$entity", host);
        Allocated.set(mob, EntityLiving.class, "lookHelper", new EntityLookHelper(mob));
        Allocated.set(mob, EntityLiving.class, "jumpHelper", new EntityJumpHelper(mob));
        Allocated.set(mob, EntityLiving.class, "navigator", new PathNavigate(mob, null));
        Allocated.set(host, Mob.class, "lookControl", new LookControl(host) {
            @Override
            public void tick() {
                looks[0]++;
            }
        });
        Allocated.set(host, Mob.class, "jumpControl", new JumpControl(host) {
            @Override
            public void tick() {
                if (jump) jumps[0]++;
                jump = false;
            }
        });
        mob.helpers = true;
        return mob;
    }

    @Test
    void theHostLeavesOutWhatTheModsOwnAiRan() throws Exception {
        var mob = mob(OwnAi1710.Replaced.class);
        mob.jumps = true;
        mob.mcc$serverAiStep();
        assertEquals(1, looks[0]);
        assertEquals(1, jumps[0]);
        assertTrue(mob.mcc$helperDone(2));
        assertTrue(mob.mcc$helperDone(4));
        assertFalse(mob.mcc$helperDone(2), "for this step only");
        mob.helpers = false;
        mob.mcc$serverAiStep();
        assertFalse(mob.mcc$helperDone(2));
        assertFalse(mob.mcc$helperDone(4));
    }

    @Test
    void aCallFromElsewhereTurnsTheHeadOnceMore() throws Exception {
        var mob = mob(OwnAi1710.Replaced.class);
        mob.getLookHelper().onUpdateLook();
        assertEquals(1, looks[0]);
        assertFalse(mob.mcc$helperDone(2));
    }
}
