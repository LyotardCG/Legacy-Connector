package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlockSpecial;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12's items that place a block without being its block item. */
class VanillaBlockPlacers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void placer(Item item, Block block, net.minecraft.world.item.Item modern) {
        assertSame(block, assertInstanceOf(ItemBlockSpecial.class, item).getBlock());
        assertFalse((Object) item instanceof ItemBlock);
        assertSame(item, Vanilla1122.itemForModern(modern));
        assertSame(modern, Stacks1122.toModern(new ItemStack(item)).getItem());
        assertSame(item, Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(modern)).getItem());
        assertSame(item, Item.getItemFromBlock(block));
    }

    @Test
    void theyNameTheBlockTheyPlace() {
        placer(Items.REEDS, Blocks.REEDS, net.minecraft.world.item.Items.SUGAR_CANE);
        placer(Items.CAKE, Blocks.CAKE, net.minecraft.world.item.Items.CAKE);
        placer(Items.REPEATER, Blocks.UNPOWERED_REPEATER, net.minecraft.world.item.Items.REPEATER);
        placer(Items.COMPARATOR, Blocks.UNPOWERED_COMPARATOR, net.minecraft.world.item.Items.COMPARATOR);
        placer(Items.BREWING_STAND, Blocks.BREWING_STAND, net.minecraft.world.item.Items.BREWING_STAND);
        placer(Items.CAULDRON, Blocks.CAULDRON, net.minecraft.world.item.Items.CAULDRON);
        placer(Items.FLOWER_POT, Blocks.FLOWER_POT, net.minecraft.world.item.Items.FLOWER_POT);
        placer(Items.STRING, Blocks.TRIPWIRE, net.minecraft.world.item.Items.STRING);
    }

    @Test
    void otherBlocksKeepTheirBlockItem() {
        assertInstanceOf(ItemBlock.class, Vanilla1122.itemForModern(net.minecraft.world.item.Items.TORCH));
        assertInstanceOf(ItemBlock.class, Vanilla1122.itemForModern(net.minecraft.world.item.Items.HOPPER));
    }

    @Test
    void theirNamesStayThoseOfTheItem() {
        assertEquals("item.cake", Items.CAKE.getUnlocalizedName());
        assertEquals("item.string", Items.STRING.getUnlocalizedName());
    }
}
