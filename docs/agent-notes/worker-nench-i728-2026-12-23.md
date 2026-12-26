# Worker nench, 2026-12-23: the Bio-Forge screen (#728)

Branch `b21-i728`. Nothing here ran in a game; the scenario `biomancy1201-bioforge` is written and pinned, not run.

## Cause

- The reported `NullPointerException` (`recipeBook` is null in `BioForgeScreen.renderFuelBar`) is the second failure. The first is 60 ms earlier in the log:
  `ClassCastException: RecipeHolder cannot be cast to Recipe` in `BioForgeScreenController.canCraftRecipe`, called from the screen's `init()`. NeoForge's
  handler of the open-screen packet catches it and disconnects, the screen is already set, and the next frame draws it half built.
- Defect class: the recipe book's `RecipeCollection` holds `RecipeHolder`s since 1.20.2 where it held recipes, under the same erased descriptors, so the
  offline link check sees nothing. No table row named the class.

## Fix

- `RecipeCollections1201` (client only) and rows in `forward/1.20.1/mc-calls.tsv`: `getRecipes`, `getDisplayRecipes` (new lists of recipes), `isCraftable`,
  the constructor, the four fields. `craftable`, `fitsDimensions` and `known` are live sets of recipes over the real sets of holders.
- An `@Accessor` or `@Shadow` of those fields goes to the same helpers (`Mixin1201.REKEYED_FIELDS`).
- `ClientRecipeBook.setupCollections`: a mod's call passes recipes, a mod's handler reads recipes (`mixin-targets.tsv`, `adapt`).
- Up to 1.19.3 the constructor and `setupCollections` took no registries: rows in `forward/1.19.2/`.
- Same silent change elsewhere, found by listing every 1.21.1 member that names `RecipeHolder`: `StonecutterMenu.getRecipes`,
  `CampfireBlockEntity.getCookableRecipe`, `ServerRecipeBook.addRecipes/removeRecipes`; and `RecipeBook.remove/willHighlight/addHighlight/removeHighlight`,
  whose descriptor changed.

## Left

- 1.14.4 and 1.15.2 built a collection with `new RecipeCollection()` and `add(recipe)`: no row, no mod seen using it.
- Members whose descriptor changed and that have no row: `RecipeBookPage.getLastClickedRecipe`, `OverlayRecipeComponent.getLastRecipeClicked`, `RecipeToast`.
  The offline probe shows a mod that needs them.
- Biomancy's other screens, menus and machine block entities were read, not run: no further failure found. The scenario opens the decomposer, digester,
  bio lab and storage sac too; the fleshkin chest is left out (it opens only for its owner, and a block placed by the scenario has none).
- Five of the mod's mixin injections are dropped at translation (log of the issue): among them the milk cure of `curePotionEffects`, `addEatEffect` and the
  honey bottle's `removeEffect`. They cost effects, not the game.
