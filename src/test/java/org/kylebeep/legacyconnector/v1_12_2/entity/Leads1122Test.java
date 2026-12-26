package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Animals1122;

/** A lead on a mod's mob: the old game's rules, which the mob itself carries out, and where its eyes are. */
class Leads1122Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static <T extends EntityCreature> T led(Class<T> type, double away) throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        T mob = HostedMob1122.in(type, level);
        var holder = HostedMob1122.in(Animals1122.Cow.class, level);
        mob.setPosition(0.0, 64.0, 0.0);
        holder.setPosition(away, 64.0, 0.0);
        HostedMob1122.host(mob).setLeashedTo(HostedMob1122.host(holder), false);
        Entity.mcc$set$motionX(mob, 0.0);
        return mob;
    }

    @Test
    void itIsPulledAndToldHowFarItIs() throws ReflectiveOperationException {
        var mob = led(Animals1122.Kept.class, 8.0);
        mob.mcc$updateLeashedState();
        assertEquals(List.of(8.0F), mob.distances);
        assertEquals(0.4, Entity.mcc$get$motionX(mob), 1.0E-6);
        assertTrue(mob.hasHome());
        assertTrue(mob.getLeashed());
    }

    @Test
    void aSittingPetIsNotPulled() throws ReflectiveOperationException {
        var wolf = led(Animals1122.Wolf.class, 8.0);
        wolf.setTamed(true);
        wolf.setSitting(true);
        wolf.mcc$updateLeashedState();
        assertEquals(0.0, Entity.mcc$get$motionX(wolf));
        wolf.setSitting(false);
        wolf.mcc$updateLeashedState();
        assertEquals(0.4, Entity.mcc$get$motionX(wolf), 1.0E-6);
    }

    /** The modern pull would come on top of the old one. */
    @Test
    void theModernMobOnlyKeepsTheLead() throws ReflectiveOperationException {
        var host = HostedMob1122.host(led(Animals1122.Kept.class, 8.0));
        assertFalse(host.handleLeashAtDistance(host.getLeashHolder(), 8.0F));
    }

    @Test
    void theModsEyesAreTheMobs() throws ReflectiveOperationException {
        var mob = HostedMob1122.of(Animals1122.Kept.class);
        var host = HostedMob1122.host(mob);
        host.refreshDimensions();
        assertEquals(0.3F, host.getEyeHeight());
        var cow = HostedMob1122.of(Animals1122.PolarBear.class);
        HostedMob1122.host(cow).refreshDimensions();
        assertEquals(Entity.mcc$get$height(cow) * 0.85F, HostedMob1122.host(cow).getEyeHeight(), 1.0E-6F);
    }
}
