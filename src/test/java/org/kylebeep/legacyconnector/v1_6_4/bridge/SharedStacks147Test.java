package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which stacks a 1.4.7 GUI changed on the client, and the menu slots they are sent as. */
class SharedStacks147Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void onlyAStackWrittenInPlaceCounts() {
        ItemStack held = new ItemStack(Items.PAPER);
        ItemStack was = held.copy();
        assertFalse(SharedStacks147.changedInPlace(held, held, was), "untouched");
        held.set(DataComponents.REPAIR_COST, 3);
        assertTrue(SharedStacks147.changedInPlace(held, held, was), "written by the GUI");
        ItemStack fromServer = held.copy();
        assertFalse(SharedStacks147.changedInPlace(fromServer, held, was), "another object: the server's update");
        held.setCount(0);
        assertFalse(SharedStacks147.changedInPlace(held, held, was), "used up");
    }

    @Test
    void menuSlots() {
        assertEquals(36, SharedStacks147.menuSlot(0));
        assertEquals(44, SharedStacks147.menuSlot(8));
        assertEquals(9, SharedStacks147.menuSlot(9));
        assertEquals(35, SharedStacks147.menuSlot(35));
        assertEquals(8, SharedStacks147.menuSlot(36), "boots");
        assertEquals(5, SharedStacks147.menuSlot(39), "helmet");
        assertEquals(45, SharedStacks147.menuSlot(40));
        assertEquals(-1, SharedStacks147.menuSlot(41));
    }
}
