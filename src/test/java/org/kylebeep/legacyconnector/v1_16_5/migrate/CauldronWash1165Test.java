package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyDyeableLeatherItem;

/** A cauldron washes the dyed items of mods that are older than the cauldron's table. */
class CauldronWash1165Test {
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
        var item = new LegacyDyeableLeatherItem() {};
        var stack = new ItemStack(Items.STICK);
        assertFalse(CauldronWash1165.wash(item, stack, false), "nothing to wash off");
        item.setColor(stack, 0x123456);
        assertTrue(CauldronWash1165.wash(item, stack, true));
        assertTrue(item.hasCustomColor(stack), "the client only asks");
        assertTrue(CauldronWash1165.wash(item, stack, false));
        assertFalse(item.hasCustomColor(stack));
    }

    @Test
    void onlyModsWithoutATableOfTheirOwn() {
        for (String old : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5")) assertTrue(CauldronWash1165.beforeTable(old), old);
        for (String other : List.of("", "1.12.2", "1.17.1", "1.18.2", "1.20.1")) assertFalse(CauldronWash1165.beforeTable(other), other);
    }
}
