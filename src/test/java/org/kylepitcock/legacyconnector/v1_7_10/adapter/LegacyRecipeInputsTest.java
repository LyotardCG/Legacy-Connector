package org.kylepitcock.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.ShapedRecipes;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.ShapelessRecipes;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The inputs a custom legacy crafting recipe lists for readers of {@code getIngredients()} (KubeJS's input filters, recipe viewers). */
class LegacyRecipeInputsTest {
    @BeforeAll
    static void boot() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylepitcock.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static boolean takes(List<Ingredient> inputs, net.minecraft.world.item.Item item) {
        return inputs.stream().anyMatch(i -> i.test(new net.minecraft.world.item.ItemStack(item)));
    }

    @Test
    void shapedOreRecipeListsItsFilledSlots() {
        var recipe = new ShapedOreRecipe(new ItemStack(Items.diamond), " I", " S", 'I', new ItemStack(Items.coal), 'S', new ItemStack(Items.stick));
        var inputs = LegacyRecipeInputs.of(recipe);
        assertEquals(2, inputs.size(), "the two empty slots are not inputs");
        assertTrue(takes(inputs, net.minecraft.world.item.Items.COAL));
        assertTrue(takes(inputs, net.minecraft.world.item.Items.STICK));
    }

    @Test
    void vanillaShapedAndShapelessRecipes() {
        var shaped = new ShapedRecipes(1, 2, new ItemStack[] {new ItemStack(Items.coal), new ItemStack(Items.stick)}, new ItemStack(Items.diamond));
        assertEquals(2, LegacyRecipeInputs.of(shaped).size());
        var shapeless = new ShapelessRecipes(new ItemStack(Items.diamond), new java.util.ArrayList<>(List.of(new ItemStack(Items.coal))));
        var inputs = LegacyRecipeInputs.of(shapeless);
        assertEquals(1, inputs.size());
        assertTrue(takes(inputs, net.minecraft.world.item.Items.COAL));
    }

    /** A mod's own recipe class: its input array is listed, its output field and static tables are not. */
    static final class ModRecipe implements IRecipe {
        static final Object[] TABLE = {new ItemStack(Items.apple)};
        private final Object[] input = {new ItemStack(Items.coal), null, new ItemStack(Items.stick)};
        private final ItemStack[] outputs = {new ItemStack(Items.diamond)};

        @Override public boolean matches(InventoryCrafting inv, World world) { return false; }
        @Override public ItemStack getCraftingResult(InventoryCrafting inv) { return outputs[0].copy(); }
        @Override public int getRecipeSize() { return 3; }
        @Override public ItemStack getRecipeOutput() { return outputs[0]; }
    }

    @Test
    void modRecipeClassListsItsInputFieldsOnly() {
        var inputs = LegacyRecipeInputs.of(new ModRecipe());
        assertEquals(2, inputs.size());
        assertTrue(takes(inputs, net.minecraft.world.item.Items.COAL));
        assertTrue(takes(inputs, net.minecraft.world.item.Items.STICK));
        assertTrue(!takes(inputs, net.minecraft.world.item.Items.DIAMOND), "output fields are not inputs");
        assertTrue(!takes(inputs, net.minecraft.world.item.Items.APPLE), "static tables are not inputs");
    }

    @Test
    void nullRecipeHasNoInputs() {
        assertEquals(0, LegacyRecipeInputs.of(null).size());
    }
}
