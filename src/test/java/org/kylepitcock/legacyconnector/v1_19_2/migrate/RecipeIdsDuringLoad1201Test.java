package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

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
import net.minecraft.world.item.crafting.RecipeHolder;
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

    /**
     * A 1.16.5 mod (Immersive Engineering) reads the manager's recipes during the first data load and keys a map by each one's getId(): the recipes the
     * layer lists keep their ids, also with no server current (the server answered null, the client a shared placeholder twice: a duplicate key).
     */
    @Test
    void recipesReadFromAManagerKeepTheirIdsWithoutAServer() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        manager.replaceRecipes(java.util.List.of(new RecipeHolder<>(ResourceLocation.parse("mod:first"), recipe()),
                new RecipeHolder<>(ResourceLocation.parse("mod:second"), recipe())));
        java.util.Set<ResourceLocation> ids = new java.util.HashSet<>();
        for (Recipe<?> r : RecipeCompat.getRecipes(manager)) ids.add(RecipeCompat.getId(r));
        assertEquals(java.util.Set.of(ResourceLocation.parse("mod:first"), ResourceLocation.parse("mod:second")), ids);
        for (Object r : RecipeCompat.getAllRecipesFor(manager, RecipeType.SMELTING)) {
            assertNotEquals(null, RecipeCompat.getId((Recipe<?>) r));
        }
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
