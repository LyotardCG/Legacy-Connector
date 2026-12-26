package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_6_4.cpw.mods.fml.common.IDispenseHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import modtest.v1_6_4.PickupMods;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The hooks ModLoader called from the patched game reach the mods that override them. */
class ModLoaderCallbacksTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void craftingFurnaceAndDispenserReachTheMod() {
        var mod = new PickupMods.Counting();
        ModLoaderCallbacks.register(mod);
        ModLoaderCallbacks.register(new PickupMods.Quiet());
        FMLCommonHandler.instance().firePlayerCraftingEvent(null, null, null);
        FMLCommonHandler.instance().firePlayerSmeltedEvent(null, null);
        assertEquals(List.of("crafted", "smelted"), mod.seen);
        mod.seen.clear();

        ItemStack slot = ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 5));
        assertEquals(1, Dispense164.tryDispense(null, 3, 4, 5, 1, 0, slot, null, 4.1D, 4.5D, 5.5D));
        assertEquals(-1, Dispense164.tryDispense(null, 3, 4, 5, -1, 0, slot, null, 2.9D, 4.5D, 5.5D));
        assertEquals(List.of("dispense 4.1 1 1", "dispense 2.9 -1 1"), mod.seen);
        assertEquals(5, slot.mcc$count());

        // FML's own handlers: asked after the mods before them, and one that fails has no say
        IDispenseHandler failing = (x, y, z, xVel, zVel, world, item, random, entX, entY, entZ) -> {
            throw new IllegalStateException("a mod's failure");
        };
        IDispenseHandler dropping = (x, y, z, xVel, zVel, world, item, random, entX, entY, entZ) -> x == 3.0D ? 0 : -1;
        Dispense164.register(failing);
        Dispense164.register(dropping);
        assertEquals(0, Dispense164.tryDispense(null, 3, 4, 5, -1, 0, slot, null, 0, 0, 0));
        assertEquals(-1, Dispense164.tryDispense(null, 4, 4, 5, -1, 0, slot, null, 0, 0, 0));
    }

    @Test
    void aCallbackThatIgnoresItsArgumentsIsTheClients() {
        assertTrue(ModLoaderCallbacks.ignoresArguments(PickupMods.Sorting.class, "onItemPickup", EntityPlayer.class, ItemStack.class));
        assertFalse(ModLoaderCallbacks.ignoresArguments(PickupMods.Counting.class, "onItemPickup", EntityPlayer.class, ItemStack.class));
        assertFalse(ModLoaderCallbacks.overrides(PickupMods.Quiet.class, "onItemPickup", EntityPlayer.class, ItemStack.class));
    }
}
