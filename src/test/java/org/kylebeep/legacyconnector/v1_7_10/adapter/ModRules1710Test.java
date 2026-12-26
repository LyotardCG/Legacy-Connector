package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_6_4.net.minecraft.src.forge.ISpecialResistance;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Answers of a mod's own items and blocks that the modern game asks for through the adapters. */
class ModRules1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anItemWithoutRepairIsNotCombined() {
        assertTrue(ItemCallbacks.combinable(new Item().setMaxStackSize(1).setMaxDamage(100)));
        assertFalse(ItemCallbacks.combinable(new Item().setMaxStackSize(1).setMaxDamage(100).setNoRepair()));
        assertFalse(ItemCallbacks.combinable(new Item() {
            @Override
            public boolean isRepairable() {
                throw new IllegalStateException("a mod's failure");
            }
        }));
    }

    private static final class Plain extends Block {
        Plain() {
            super(Material.rock);
            setResistance(10.0F);
        }
    }

    private static final class Special extends Block implements ISpecialResistance {
        Special() {
            super(Material.rock);
        }

        @Override
        public float getSpecialExplosionResistance(World world, int x, int y, int z, double ex, double ey, double ez, Entity exploder) {
            return y < 10 ? 6000.0F : 1.0F;
        }
    }

    @Test
    void aBlockDecidesItsResistanceByThePlace() {
        assertEquals(6.0F, new Plain().getExplosionResistance(null, null, 0, 5, 0, 0, 0, 0));
        assertEquals(6000.0F, new Special().getExplosionResistance(null, null, 0, 5, 0, 0, 0, 0));
        assertEquals(1.0F, new Special().getExplosionResistance(null, null, 0, 50, 0, 0, 0, 0));
    }
}
