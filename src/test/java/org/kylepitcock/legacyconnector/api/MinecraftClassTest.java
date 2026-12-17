package org.kylepitcock.legacyconnector.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MinecraftClassTest {
    @Test
    void legacyNamesFindTheHostedClasses() {
        assertEquals("legacyconnector.v1_7_10.net.minecraft.init.Blocks",
                LegacyApi.minecraftClass(LegacyVersion.V1_7_10, "net.minecraft.init.Blocks").orElseThrow().getName());
        assertEquals("legacyconnector.v1_7_10.net.minecraft.init.Blocks",
                LegacyApi.minecraftClass(LegacyVersion.V1_7_2, "net.minecraft.init.Blocks").orElseThrow().getName());
        assertEquals("legacyconnector.v1_12_2.net.minecraft.item.ItemStack",
                LegacyApi.minecraftClass(LegacyVersion.V1_12_2, "net.minecraft.item.ItemStack").orElseThrow().getName());
        assertEquals("net.minecraft.world.item.ItemStack",
                LegacyApi.minecraftClass(LegacyVersion.V1_20_1, "net.minecraft.world.item.ItemStack").orElseThrow().getName());
    }

    @Test
    void unknownNamesAreEmpty() {
        assertTrue(LegacyApi.minecraftClass(LegacyVersion.V1_7_10, "net.minecraft.nothing.Here").isEmpty());
        assertTrue(LegacyApi.minecraftClass(LegacyVersion.V1_7_10, "").isEmpty());
        assertTrue(LegacyApi.minecraftClass(null, "net.minecraft.init.Blocks").isEmpty());
    }
}
