package legacyconnector.v1_7_10.net.minecraft.tileentity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's chest class has no modern chest behind it and keeps its items itself. */
class TileEntityChestTest {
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

    private static class ModChest extends TileEntityChest {}

    @Test
    void aModsChestHoldsItems() {
        TileEntityChest chest = new ModChest();
        assertEquals(27, chest.getSizeInventory());
        ItemStack stack = new ItemStack(Items.stick, 10);
        chest.setInventorySlotContents(4, stack);
        assertSame(stack, chest.getStackInSlot(4));
        assertEquals(3, chest.decrStackSize(4, 3).mcc$count());
        assertEquals(7, chest.getStackInSlot(4).mcc$count());
        assertEquals(7, chest.decrStackSize(4, 64).mcc$count());
        assertNull(chest.getStackInSlot(4));
        chest.setInventorySlotContents(26, stack);
        chest.getStackInSlotOnClosing(26);
        assertNull(chest.getStackInSlot(26));
    }

    @Test
    void theOpenCountArrivesAsABlockEvent() {
        TileEntityChest chest = new ModChest();
        assertTrue(chest.receiveClientEvent(1, 2));
        assertEquals(2, chest.numPlayersUsing);
    }
}
