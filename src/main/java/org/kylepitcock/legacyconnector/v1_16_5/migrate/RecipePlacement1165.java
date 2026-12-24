package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.AbstractGaps1201;

/**
 * 1.16's recipe book placement (forward stage A1). 1.16's furnace menus placed recipes with {@code ServerPlaceSmeltingRecipe}, a subclass that put
 * the one ingredient into the input slot; 1.21.1's furnaces place with the plain {@link ServerPlaceRecipe} (mc-classes.tsv renames the subclass to
 * it). {@code recipeClicked} took the recipe; 1.20.2 takes its holder.
 */
public final class RecipePlacement1165 {
    private RecipePlacement1165() {
    }

    /** {@code placer.recipeClicked(player, recipe, placeAll)}: the recipe as the holder the recipe manager knows it by. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void recipeClicked(ServerPlaceRecipe placer, ServerPlayer player, Recipe recipe, boolean placeAll) {
        RecipeHolder holder = AbstractGaps1201.recipeHolder(recipe);
        placer.recipeClicked(player, holder, placeAll);
    }
}
