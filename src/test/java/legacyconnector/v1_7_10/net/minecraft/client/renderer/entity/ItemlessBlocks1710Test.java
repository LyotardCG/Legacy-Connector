package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Stacks of blocks that have no item any more are drawn by their icon (Thaumcraft's Infernal Furnace page, #152); all others as they were. */
class ItemlessBlocks1710Test {
    @BeforeAll
    static void boot() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void lavaAndWaterAreDrawnByTheirIcon() {
        assertTrue(RenderItem.mcc$isItemless(new ItemStack(Blocks.lava)));
        assertTrue(RenderItem.mcc$isItemless(new ItemStack(Blocks.water).copy().splitStack(1)));
        assertEquals("Lava", new ItemStack(Blocks.lava).getDisplayName());
    }

    @Test
    void aBlockOrItemThatExistsIsNot() {
        assertFalse(RenderItem.mcc$isItemless(new ItemStack(Blocks.stone)));
        assertFalse(RenderItem.mcc$isItemless(new ItemStack(Items.apple)));
        assertFalse(RenderItem.mcc$isItemless(new ItemStack(Blocks.stone, 0)));
    }
}
