package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSword;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.7.10's furnace burned wooden tools by their material, a mod's as well. */
class WoodFuel1710Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void woodenToolsBurn() {
        assertEquals(200, ItemCallbacks.woodBurnTime(new ItemSword(Item.ToolMaterial.WOOD)));
        assertEquals(0, ItemCallbacks.woodBurnTime(new ItemSword(Item.ToolMaterial.IRON)));
        assertEquals(0, ItemCallbacks.woodBurnTime(new Item()));
    }
}
