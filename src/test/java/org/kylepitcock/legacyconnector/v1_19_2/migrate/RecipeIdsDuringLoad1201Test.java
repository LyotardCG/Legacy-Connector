package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.RecipeCompat;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.Round6Compat;

/** ATM7 run 77: KubeJS rebuilt the manager's map during the first data load with getId(), which found no id (no server yet), and the null key stopped the load. */
class RecipeIdsDuringLoad1201Test {
    @BeforeAll
    static void boot() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    private static SmeltingRecipe recipe() {
        return new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(Items.STONE), new ItemStack(Items.DIRT), 0f, 200);
    }

    @Test
    void aRecipeHandedOutUnderAnIdAnswersItWithoutAServer() {
        SmeltingRecipe r = recipe();
        RecipeCompat.rememberId(r, ResourceLocation.parse("kubejs:smelt"));
        assertEquals(ResourceLocation.parse("kubejs:smelt"), RecipeCompat.getId(r));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void aRecipeWithoutAnIdIsLeftOutAndTheRestLoad() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        Map<ResourceLocation, Recipe<?>> byId = new LinkedHashMap<>();
        byId.put(ResourceLocation.parse("kubejs:kept"), recipe());
        byId.put(null, recipe());
        Map map = new HashMap<>();
        map.put(RecipeType.SMELTING, byId);
        Round6Compat.setRecipes(manager, map);
        assertEquals(1, manager.getRecipes().size());
        assertEquals(ResourceLocation.parse("kubejs:kept"), manager.getRecipes().iterator().next().id());
    }
}
