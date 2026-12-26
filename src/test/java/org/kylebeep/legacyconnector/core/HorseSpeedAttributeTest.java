package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Both versions' horses take a quarter of an attribute "Speed", when a horse has one, as their movement speed at loading. */
class HorseSpeedAttributeTest {
    /** Its chest looks at the world, which it does not have here. */
    public static class Horse1710 extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse {
        public Horse1710() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public void func_110226_cD() {}
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.entities();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void of1122() {
        var horse = new legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        var speed = legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes.MOVEMENT_SPEED;
        horse.getEntityAttribute(speed).setBaseValue(0.3D);
        horse.readEntityFromNBT(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound());
        assertEquals(0.3D, horse.getEntityAttribute(speed).getBaseValue(), 1.0E-9D, "a horse without it");
        horse.getAttributeMap().registerAttribute(new legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.RangedAttribute(null, "Speed", 0.8D, 0.0D, 2.0D));
        horse.readEntityFromNBT(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound());
        assertEquals(0.2D, horse.getEntityAttribute(speed).getBaseValue(), 1.0E-9D);
    }

    @Test
    void of1710() {
        var horse = new Horse1710();
        var speed = legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes.movementSpeed;
        horse.getEntityAttribute(speed).setBaseValue(0.3D);
        horse.readEntityFromNBT(new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound());
        assertEquals(0.3D, horse.getEntityAttribute(speed).getBaseValue(), 1.0E-9D, "a horse without it");
        horse.getAttributeMap().registerAttribute(new legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.RangedAttribute("Speed", 0.8D, 0.0D, 2.0D));
        horse.readEntityFromNBT(new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound());
        assertEquals(0.2D, horse.getEntityAttribute(speed).getBaseValue(), 1.0E-9D);
    }
}
