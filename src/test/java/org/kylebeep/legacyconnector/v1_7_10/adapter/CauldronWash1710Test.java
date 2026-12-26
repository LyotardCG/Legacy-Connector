package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.item.ItemArmor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A cauldron washes armour of the cloth material. */
class CauldronWash1710Test {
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
    void theColourIsTakenOff() {
        var armor = new ItemArmor(ItemArmor.ArmorMaterial.CLOTH, 0, 1);
        var stack = new ItemStack(Items.STICK);
        assertFalse(CauldronWash1710.wash(armor, stack, false), "nothing to wash off");
        armor.func_82813_b(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack), 0x123456);
        assertTrue(CauldronWash1710.wash(armor, stack, true));
        assertTrue(armor.hasColor(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack)), "the client only asks");
        assertTrue(CauldronWash1710.wash(armor, stack, false));
        assertFalse(armor.hasColor(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack)));
    }
}
