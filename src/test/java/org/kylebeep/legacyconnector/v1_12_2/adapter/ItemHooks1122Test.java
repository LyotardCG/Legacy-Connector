package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemArmor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnHooks;

/** Forge's rarity colours the name; a cauldron washes armour of the leather material. */
class ItemHooks1122Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theModsRarityColoursTheName() {
        var item = new OwnHooks.RareItem();
        item.setTranslationKey("test.rare");
        var name = ItemNames1122.name(item, new ItemStack(Items.STICK), 0);
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), name.getStyle().getColor());
    }

    @Test
    void aCauldronTakesTheColourOff() {
        var armor = new ItemArmor(ItemArmor.ArmorMaterial.LEATHER, 0, EntityEquipmentSlot.CHEST);
        var stack = new ItemStack(Items.LEATHER_CHESTPLATE);
        assertFalse(CauldronWash1122.wash(armor, stack, false), "nothing to wash off");
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(0x123456, true));
        assertTrue(CauldronWash1122.wash(armor, stack, true));
        assertTrue(stack.has(DataComponents.DYED_COLOR), "the client only asks");
        assertTrue(CauldronWash1122.wash(armor, stack, false));
        assertFalse(stack.has(DataComponents.DYED_COLOR));
    }
}
