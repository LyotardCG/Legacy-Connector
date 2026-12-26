package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The stand-in slots of a 1.2.5 container GUI, and which stacks of the client's inventory its code wrote. */
class SingleWorldGuisTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    public static class Chest extends Container {
        public Chest(InventoryBasic inv) {
            for (int i = 0; i < 2; i++) {
                addSlotToContainer(new Slot(inv, i, 8 + 18 * i, 20) {
                    @Override
                    public int getSlotStackLimit() {
                        return 5;
                    }
                });
            }
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    @Test
    void theClientsSlotsLeaveTheServersInventoryAlone() {
        InventoryBasic inv = new InventoryBasic("chest", false, 2);
        var paper = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(new ItemStack(Items.PAPER, 3));
        inv.setInventorySlotContents(0, paper);
        Chest chest = new Chest(inv);
        var mirror = new SingleWorldGuis.Mirror(chest);
        assertEquals(2, mirror.inventorySlots.size());
        Slot first = (Slot) mirror.inventorySlots.get(0);
        assertNull(first.getStack(), "empty until the server sends it");
        first.putStack(paper.copy());
        assertEquals(1, first.decrStackSize(1).mcc$count());
        assertEquals(2, first.getStack().mcc$count());
        assertNotNullAndEmpty(first);
        assertEquals(3, inv.getStackInSlot(0).mcc$count());
        assertEquals(5, first.getSlotStackLimit());
        assertNull(mirror.transferStackInSlot(null, 0));
        ((Slot) chest.inventorySlots.get(1)).yDisplayPosition = -500;
        SingleWorldGuis.MirrorSlot second = (SingleWorldGuis.MirrorSlot) mirror.inventorySlots.get(1);
        second.follow();
        assertEquals(-500, second.yDisplayPosition);
        assertSame(inv, second.inventory);
    }

    private static void assertNotNullAndEmpty(Slot slot) {
        assertEquals(2, slot.decrStackSize(64).mcc$count());
        assertNull(slot.getStack());
        assertNull(slot.decrStackSize(1));
    }

    @Test
    void whatClientCodeWrote() {
        ItemStack held = new ItemStack(Items.PAPER, 4), was = held.copy();
        assertFalse(SharedStacks125.written(held, held, was, false), "untouched");
        assertTrue(SharedStacks125.written(ItemStack.EMPTY, held, was, false), "a key emptied the slot");
        assertFalse(SharedStacks125.written(ItemStack.EMPTY, held, was, true), "a click in a GUI with slots took it");
        held.set(DataComponents.REPAIR_COST, 3);
        assertTrue(SharedStacks125.written(held, held, was, true), "written in place");
        assertFalse(SharedStacks125.written(held.copy(), held, was, true), "the server's update");
        held.setCount(3);
        assertFalse(SharedStacks125.written(held, held, was, true), "a click changed the size");
        assertTrue(SharedStacks125.written(held, held, was, false));
    }

    @Test
    void theClassAMod125IsKnownBy() {
        assertFalse(Mc125Host.singleWorld(this));
        assertFalse(Mc125Host.singleWorldCaller());
    }
}
