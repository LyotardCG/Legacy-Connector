package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemArmor;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What Forge 1.12.2 (14.23.5.2859) registers itself in {@code OreDictionary.initVanillaEntries}, and the icon colour of a 1.8 mod's armour. */
class VanillaOreNames1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static List<net.minecraft.world.item.Item> items(String name) {
        return OreDictionary.getOres(name).stream().map(s -> Stacks1122.toModern(s).getItem()).toList();
    }

    @Test
    void woolHasItsColourNames() {
        assertEquals(List.of(net.minecraft.world.item.Items.BLACK_WOOL), items("woolBlack"));
        assertEquals(List.of(net.minecraft.world.item.Items.LIGHT_BLUE_WOOL), items("woolLightBlue"));
    }

    @Test
    void theNamesOfSeveralBlocksHaveAllOfThem() {
        assertEquals(3, OreDictionary.getOres("chest").size());
        assertEquals(2, OreDictionary.getOres("sandstone").size());
    }

    @Test
    void dustIsNoGlowstoneBlock() {
        assertFalse(items("glowstone").contains(net.minecraft.world.item.Items.GLOWSTONE_DUST));
        assertTrue(items("glowstone").contains(net.minecraft.world.item.Items.GLOWSTONE));
        assertEquals(List.of(net.minecraft.world.item.Items.GLOWSTONE_DUST), items("dustGlowstone"));
    }

    @Test
    void armourOf18ColoursTheFirstLayerOnly() {
        ItemArmor leather = (ItemArmor) Items.LEATHER_CHESTPLATE;
        ItemStack dyed = new ItemStack(leather);
        leather.setColor(dyed, 0x123456);
        assertEquals(0x123456, leather.getColorFromItemStack(dyed, 0));
        assertEquals(16777215, leather.getColorFromItemStack(dyed, 1));
        ItemArmor iron = new ItemArmor(ItemArmor.ArmorMaterial.IRON, 0, EntityEquipmentSlot.CHEST);
        assertEquals(16777215, iron.getColorFromItemStack(new ItemStack(leather), 0));
    }
}
