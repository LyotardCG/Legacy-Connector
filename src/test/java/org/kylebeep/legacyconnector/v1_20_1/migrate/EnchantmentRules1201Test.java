package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.14 to 1.20.1: canEnchant asks canApplyAtEnchantingTable, whose default is the category's rule (#717). */
class EnchantmentRules1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class Ench extends LegacyEnchantment {
        Ench() {
            super(Rarity.COMMON, LegacyEnchantmentCategory.WEAPON, new EquipmentSlot[] {EquipmentSlot.MAINHAND});
        }
    }

    @Test
    void theCategoryDecidesByDefault() {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), bow = new ItemStack(Items.BOW);
        assertTrue(new Ench().canEnchant(sword));
        assertTrue(new Ench().canApplyAtEnchantingTable(sword));
        assertFalse(new Ench().canEnchant(bow));
    }

    @Test
    void anOverriddenTableRuleCountsForTheAnvilToo() {
        LegacyEnchantment e = new Ench() {
            @Override
            public boolean canApplyAtEnchantingTable(ItemStack stack) {
                return stack.is(Items.BOW);
            }
        };
        assertTrue(e.canEnchant(new ItemStack(Items.BOW)));
        assertFalse(e.canEnchant(new ItemStack(Items.DIAMOND_SWORD)));
    }
}
