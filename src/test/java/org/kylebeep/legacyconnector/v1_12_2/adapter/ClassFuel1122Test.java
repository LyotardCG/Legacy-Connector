package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBow;
import legacyconnector.v1_12_2.net.minecraft.item.ItemSword;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12.2's furnace burned any block of wood and wooden tools, without a tag or a fuel handler. */
class ClassFuel1122Test {
    @BeforeAll static void bootstrap() throws Exception { ItemBarAndFood1122Test.bootstrap(); }

    private static int time(Item item) { return new ItemCallbacks1122(item).classBurnTime(); }

    @Test void woodBurnsByMaterial() {
        assertEquals(300, time(new ItemBlock(new Block(Material.WOOD))));
        assertEquals(0, time(new ItemBlock(new Block(Material.ROCK))));
        assertEquals(200, time(new ItemSword(Item.ToolMaterial.WOOD)));
        assertEquals(0, time(new ItemSword(Item.ToolMaterial.IRON)));
        assertEquals(300, time(new ItemBow()));
        assertEquals(0, time(new Item()));
    }
}
