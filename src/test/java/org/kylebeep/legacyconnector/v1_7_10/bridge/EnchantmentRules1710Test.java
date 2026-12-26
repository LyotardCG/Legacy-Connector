package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureAttribute;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10: canApplyAtEnchantingTable answers what canApply answers; and the damage of a mod's enchantment in each form the versions had (#717). */
class EnchantmentRules1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class Ench extends Enchantment {
        Ench(int id) {
            super(id, 1, EnumEnchantmentType.weapon);
        }
    }

    @Test
    void theTableFollowsAnOverriddenCanApply() {
        Enchantment e = new Ench(200) {
            @Override
            public boolean canApply(ItemStack stack) {
                return stack == null;
            }
        };
        assertTrue(e.canApplyAtEnchantingTable(null));
        assertFalse(new Ench(201).canApplyAtEnchantingTable(null));
    }

    @Test
    void damageComesFromTheMethodTheModOverrides() throws Exception {
        // an entity without a world: only its creature attribute is asked
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var target = (EntityLivingBase) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie.class);
        Enchantment byKind = new Ench(202) {
            @Override
            public float func_152376_a(int level, EnumCreatureAttribute kind) {
                return level * 2.0F;
            }
        };
        assertEquals(6.0F, Enchantments1710.damage(byKind, 3, target));
        Enchantment float164 = new Ench(203) {
            public float calcModifierLiving(int level, EntityLivingBase living) {
                return level + 0.5F;
            }
        };
        assertEquals(3.5F, Enchantments1710.damage(float164, 3, target));
        Enchantment int147 = new Ench(204) {
            public int calcModifierLiving(int level, EntityLivingBase living) {
                return level * 4;
            }
        };
        assertEquals(12.0F, Enchantments1710.damage(int147, 3, target));
        assertEquals(0.0F, Enchantments1710.damage(new Ench(205), 3, target));
    }
}
