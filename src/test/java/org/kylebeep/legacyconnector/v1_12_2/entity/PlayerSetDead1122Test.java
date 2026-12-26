package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.entity.EntityPlayerSP;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.InventoryMenu;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's EntityPlayer.setDead closes the inventory container and the open one: they give back or drop what lies in them. */
class PlayerSetDead1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Bench extends Container {
        final List<EntityPlayer> closed = new ArrayList<>();

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }

        @Override
        public void onContainerClosed(EntityPlayer player) {
            closed.add(player);
        }
    }

    @Test
    void theContainersHearIt() throws Exception {
        var local = Allocated.of(LocalPlayer.class);
        var menu = Allocated.of(InventoryMenu.class);
        Allocated.set(local, net.minecraft.world.entity.player.Player.class, "inventoryMenu", menu);
        local.containerMenu = menu;
        EntityPlayer legacy = Allocated.of(EntityPlayerSP.class);
        Allocated.set(legacy, Entity.class, "mcc$entity", local);
        var bench = new Bench();
        // the setter compares with a view of the menu, which needs a real one
        var field = EntityPlayer.class.getDeclaredField("INVENTORY_CONTAINERS");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var containers = (java.util.Map<Object, Container>) field.get(null);
        containers.put(local, bench);
        try {
            legacy.setDead();
            // with nothing else open both fields hold the inventory container, which the original then closed twice
            assertEquals(List.of(legacy, legacy), bench.closed);
        } finally {
            containers.remove(local);
        }
    }
}
