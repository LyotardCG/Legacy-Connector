package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A ShapedRecipe subclass with its own matcher (a script mod's shaped recipe) reads the size and ingredients Forge opened and calls the per-offset
 * {@code matches(inv, x, y, mirror)}; on 1.21.1 those come from the pattern.
 */
class ShapedMatchesAt1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Stone left of dirt, one row. */
    private static ShapedRecipe stoneThenDirt() {
        NonNullList<Ingredient> items = NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.STONE), Ingredient.of(Items.DIRT));
        return new ShapedRecipe("", CraftingBookCategory.MISC, new ShapedRecipePattern(2, 1, items, Optional.empty()), new ItemStack(Items.DIAMOND));
    }

    private static TransientCraftingContainer grid(ItemStack... slots) {
        NonNullList<ItemStack> list = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < slots.length; i++) list.set(i, slots[i]);
        return new TransientCraftingContainer(null, 3, 3, list);
    }

    @Test
    void sizeAndItemsComeFromThePattern() {
        ShapedRecipe r = stoneThenDirt();
        assertEquals(2, RecipeCompat.shapedWidth(r));
        assertEquals(1, RecipeCompat.shapedHeight(r));
        assertEquals(2, RecipeCompat.shapedItems(r).size());
    }

    @Test
    void matchesAtAnOffsetAndMirrored() {
        ShapedRecipe r = stoneThenDirt();
        ItemStack stone = new ItemStack(Items.STONE), dirt = new ItemStack(Items.DIRT);
        // row 0: _, stone, dirt
        TransientCraftingContainer shifted = grid(ItemStack.EMPTY, stone, dirt);
        assertTrue(RecipeCompat.shapedMatchesAt(r, shifted, 1, 0, false));
        assertFalse(RecipeCompat.shapedMatchesAt(r, shifted, 0, 0, false));
        // row 0: dirt, stone, _ : only mirrored
        TransientCraftingContainer mirrored = grid(dirt.copy(), stone.copy());
        assertTrue(RecipeCompat.shapedMatchesAt(r, mirrored, 0, 0, true));
        assertFalse(RecipeCompat.shapedMatchesAt(r, mirrored, 0, 0, false));
        // an item outside the pattern fails it
        TransientCraftingContainer extra = grid(stone.copy(), dirt.copy(), ItemStack.EMPTY, new ItemStack(Items.STICK));
        assertFalse(RecipeCompat.shapedMatchesAt(r, extra, 0, 0, false));
    }
}
