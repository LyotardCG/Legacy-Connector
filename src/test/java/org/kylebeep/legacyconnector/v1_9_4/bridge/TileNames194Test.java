package org.kylebeep.legacyconnector.v1_9_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityEndPortal;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code TileEntity.classToNameMap} up to 1.10.2. */
class TileNames194Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theGamesClassesHaveTheirOldNames() {
        var names = Redirects194.TILE_CLASS_TO_NAME;
        assertEquals("Chest", names.get(TileEntityChest.class));
        assertEquals("Airportal", names.get(TileEntityEndPortal.class));
        assertTrue(names.containsKey(TileEntityChest.class));
        assertTrue(names.containsValue("Furnace"));
        assertNull(names.get(TileEntity.class));
        assertFalse(names.containsKey("Chest"));
    }
}
