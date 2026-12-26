package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.Orb1122;

/** A mod's experience orb of 1.12.2 takes five points of damage and keeps what is left of them. */
class HostedOrb1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.entities();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static Orb1122 orb() throws ReflectiveOperationException {
        return new Orb1122(WorldBridge1122.wrap(BlocksLevel.of(Map.of())));
    }

    @Test
    void anOrbTakesFivePointsOfDamage() throws ReflectiveOperationException {
        var orb = orb();
        assertFalse(orb.attackEntityFrom(DamageSource.IN_FIRE, 4.0F));
        assertEquals(0, orb.removed);
        var tag = new NBTTagCompound();
        orb.writeEntityToNBT(tag);
        assertEquals(1, tag.getShort("Health"));
        assertFalse(orb.attackEntityFrom(DamageSource.IN_FIRE, 1.0F));
        assertEquals(1, orb.removed);
    }
}
