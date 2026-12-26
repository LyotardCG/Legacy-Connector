package org.kylebeep.legacyconnector.v1_19_2.migrate;

/** The {@code clearGrid(boolean)} flag of 1.18.2 and 1.19.2, kept on 1.21.1's {@code ServerPlaceRecipe}. */
public interface LegacyGridClear {
    /** Whether the grid is cleared because the items are missing (true in the old {@code recipeClicked}) and not to place the recipe (false in {@code handleRecipeClicked}). */
    boolean legacyconnector$clearedForGhost();
}
