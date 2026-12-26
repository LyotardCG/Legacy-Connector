package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemReed;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.pack.SmeltingContent;

/** A mod's furnace list may hand out new stacks on every call: the recipes in it are still the same ones. */
class SmeltingListCopiesTest {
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

    private static Map<Object, Object> list(int results) {
        Map<Object, Object> map = new HashMap<>();
        map.put(new ItemStack(Items.apple, 1, 32767), new ItemStack(Items.coal, results, 1));
        map.put(new ItemStack(Items.stick, 1, 0), new ItemStack(Items.diamond, 1, 0));
        return map;
    }

    private static long digest(Map<?, ?> list) {
        return SmeltingContent.digest(RecipeBridge.smeltingEntries(list));
    }

    @Test
    void copiesOfTheSameRecipesAreNoChange() {
        assertEquals(digest(list(1)), digest(list(1)));
        assertNotEquals(digest(list(1)), digest(list(2)));
        Map<Object, Object> fewer = list(1);
        fewer.remove(fewer.keySet().iterator().next());
        assertNotEquals(digest(list(1)), digest(fewer));
    }

    @Test
    void aRecipeIsStillListedWhenTheListHoldsCopies() {
        var listed = SmeltingContent.set(RecipeBridge.smeltingEntries(list(1)));
        assertTrue(listed.contains(RecipeBridge.entry(new ItemStack(Items.apple, 1, 32767), new ItemStack(Items.coal, 1, 1))));
        assertFalse(listed.contains(RecipeBridge.entry(new ItemStack(Items.apple, 1, 32767), new ItemStack(Items.coal, 1, 0))));
        assertFalse(listed.contains(RecipeBridge.entry(new ItemStack(Items.apple, 1, 0), new ItemStack(Items.coal, 1, 1))));
    }

    @Test
    void vanillaReedLikeItemsKnowTheirBlock() {
        for (Item item : new Item[] {Items.reeds, Items.cauldron, Items.brewing_stand, Items.cake, Items.repeater, Items.comparator, Items.flower_pot}) {
            Block block = ItemReed.mcc$get$field_150935_a((ItemReed) item);
            assertNotNull(block, item.mcc$vanilla.legacyName());
        }
        assertEquals(Block.getBlockFromName("unpowered_repeater"), ItemReed.mcc$get$field_150935_a((ItemReed) Items.repeater));
    }
}
