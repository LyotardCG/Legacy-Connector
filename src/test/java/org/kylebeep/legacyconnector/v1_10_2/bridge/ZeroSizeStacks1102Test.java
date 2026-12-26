package org.kylebeep.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A size-0 stack names an ingredient for a mod of 1.8.9 to 1.10.2 and nothing for one of 1.11 or later. */
class ZeroSizeStacks1102Test {
    @BeforeAll static void start() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void theOldVersionsNeverLookedAtTheSize() {
        ItemStack none = new ItemStack(new Item(), 0, 7);
        none.setTagCompound(new NBTTagCompound());
        none.getTagCompound().setString("k", "v");
        for (String v : new String[] {"1.8", "1.8.9", "1.9", "1.9.4", "1.10", "1.10.2"}) {
            ItemStack one = ZeroSizeStacks1102.ingredient(none, v);
            assertFalse(one.isEmpty(), v);
            assertEquals(1, one.getCount());
            assertSame(none.getItem(), one.getItem());
            assertEquals(7, one.getMetadata());
            assertEquals("v", one.getTagCompound().getString("k"));
        }
        assertTrue(none.isEmpty(), "the mod's own stack is left alone");
        for (String v : new String[] {"1.11", "1.11.2", "1.12.2", "1.1", ""}) assertSame(none, ZeroSizeStacks1102.ingredient(none, v), v);
    }

    @Test void nothingStaysNothing() {
        assertNull(ZeroSizeStacks1102.ingredient(null, "1.8.9"));
        assertSame(ItemStack.EMPTY, ZeroSizeStacks1102.ingredient(ItemStack.EMPTY, "1.8.9"));
        ItemStack two = new ItemStack(new Item(), 2);
        assertSame(two, ZeroSizeStacks1102.ingredient(two, "1.8.9"));
    }
}
