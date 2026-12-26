package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's own tile entities have their 1.12.2 ids, and what a mod keeps on one can be saved and read back (#133: AbyssalCraft's spirit altar). */
class TileViewData1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void gameTilesHaveTheirIds() {
        assertEquals("minecraft:chest", String.valueOf(TileEntity.getKey(TileEntityChest.class)));
        assertSame(TileEntityChest.class, TileEntityBridge1122.classOf("minecraft:chest"));
    }

    @Test
    void tileDataComesBack() {
        TileEntityChest chest = new TileEntityChest();
        chest.getTileData().setInteger("route", 7);
        NBTTagCompound saved = chest.mcc$saveAttached();
        TileEntityChest again = new TileEntityChest();
        again.mcc$loadAttached(saved);
        assertEquals(7, again.getTileData().getInteger("route"));
        assertEquals(true, new TileEntityChest().mcc$saveAttached().getKeySet().isEmpty());
    }
}
