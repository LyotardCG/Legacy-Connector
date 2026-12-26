package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityPotion;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A thrown potion saves which one it is. */
class PotionKeys1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void thePotionComesBack() {
        var thrown = new EntityPotion((World) null);
        thrown.setPotionDamage(16388);
        var tag = new NBTTagCompound();
        thrown.writeEntityToNBT(tag);
        assertTrue(tag.hasKey("Potion", 10));
        var back = new EntityPotion((World) null);
        back.readEntityFromNBT(tag);
        assertEquals(16388, back.getPotionDamage());
        var old = new NBTTagCompound();
        old.setInteger("potionValue", 16385);
        back.readEntityFromNBT(old);
        assertEquals(16385, back.getPotionDamage());
    }
}
