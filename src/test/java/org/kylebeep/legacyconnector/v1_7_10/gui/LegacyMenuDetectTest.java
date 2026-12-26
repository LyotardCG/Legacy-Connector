package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import org.junit.jupiter.api.Test;

/** A container without a listener is asked for its changes every tick, as 1.7.10 did, but not while it is being opened by hand. */
class LegacyMenuDetectTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Own extends Container {
        int detected;

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }

        @Override
        public void detectAndSendChanges() {
            detected++;
        }
    }

    @Test
    void askedWithoutAListener() {
        Own own = new Own();
        LegacyMenu menu = new LegacyMenu(null, 7, new net.minecraft.world.entity.player.Inventory(null), own, null);
        assertEquals(7, own.windowId);
        menu.mcc$setOpening(true);
        menu.broadcastChanges();
        assertEquals(0, own.detected);
        menu.mcc$setOpening(false);
        menu.broadcastChanges();
        assertEquals(1, own.detected);
    }
}
