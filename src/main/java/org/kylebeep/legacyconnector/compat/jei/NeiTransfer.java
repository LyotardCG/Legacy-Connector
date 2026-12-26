package org.kylebeep.legacyconnector.compat.jei;

import java.util.List;
import java.util.Optional;
import legacyconnector.v1_7_10.codechicken.nei.api.IOverlayHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.IRecipeHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.RecipeInfo;
import legacyconnector.v1_7_10.codechicken.nei.recipe.ShapedRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.kylebeep.legacyconnector.v1_7_10.gui.LegacyMenu;

/**
 * JEI's transfer button in legacy GUIs: runs the overlay handler a mod registered with NEI ({@code API.registerGuiOverlayHandler}) for the open
 * GUI and the recipe's overlay id, or shows the recipe as ghost items where the mod only said where its slots are ({@code API.registerGuiOverlay}). The
 * button is hidden where neither is registered, as NEI's was.
 */
final class NeiTransfer {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/NEI");
    /** NEI's slot order of a recipe without a shape. */
    private static final int[][] SHAPELESS = {{0, 0}, {1, 0}, {0, 1}, {1, 1}, {0, 2}, {1, 2}, {2, 0}, {2, 1}, {2, 2}};

    private NeiTransfer() {}

    /** A legacy recipe page: the handler that shows the recipe and its index there. */
    record Page(IRecipeHandler handler, int index) {}

    static void register(IRecipeTransferRegistration registration, List<RecipeType<NeiBridge.Recipe>> types) {
        IRecipeTransferHandlerHelper helper = registration.getTransferHelper();
        for (RecipeType<NeiBridge.Recipe> type : types) add(registration, helper, type, (gui, recipe, slots) -> new Page(recipe.handler(), recipe.index()));
        add(registration, helper, mezz.jei.api.constants.RecipeTypes.CRAFTING, NeiTransfer::crafting);
    }

    private interface Pages<R> {
        Page of(GuiContainer gui, R recipe, IRecipeSlotsView slots);
    }

    private static <R> void add(IRecipeTransferRegistration registration, IRecipeTransferHandlerHelper helper, RecipeType<R> type, Pages<R> pages) {
        try {
            registration.addRecipeTransferHandler(new Handler<>(helper, type, pages), type);
        } catch (RuntimeException e) {
            LOG.debug("JEI refused the NEI overlay handlers of {}: {}", type.getUid(), e.toString());
        }
    }

    private record Handler<R>(IRecipeTransferHandlerHelper helper, RecipeType<R> type, Pages<R> pages) implements IRecipeTransferHandler<LegacyMenu, R> {
        @Override
        public Class<? extends LegacyMenu> getContainerClass() {
            return LegacyMenu.class;
        }

        @Override
        public Optional<MenuType<LegacyMenu>> getMenuType() {
            return Optional.empty();
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return type;
        }

        @Override
        public IRecipeTransferError transferRecipe(LegacyMenu menu, R recipe, IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
            if (!(menu.clientGui() instanceof GuiContainer gui)) return helper.createInternalError();
            try {
                Page page = pages.of(gui, recipe, slots);
                IOverlayHandler overlay = page == null ? null : page.handler().getOverlayHandler(gui, page.index());
                if (overlay == null) {
                    if (page == null || !(page.handler().getOverlayRenderer(gui, page.index())
                            instanceof legacyconnector.v1_7_10.codechicken.nei.api.DefaultOverlayRenderer ghosts)) return helper.createInternalError();
                    if (doTransfer) org.kylebeep.legacyconnector.compat.nei.GhostRecipes.show(gui, ghosts);
                    return null;
                }
                if (!menu.getCarried().isEmpty()) return helper.createUserErrorWithTooltip(Component.literal("Put down the held items first"));
                if (doTransfer) overlay.overlayRecipe(gui, page.handler(), page.index(), maxTransfer);
                return null;
            } catch (RuntimeException | LinkageError e) {
                LOG.debug("NEI overlay handler for {} failed: {}", gui.getClass().getName(), e.toString());
                return helper.createInternalError();
            }
        }
    }

    /** A crafting table recipe as NEI's own crafting page showed it (overlay id {@code crafting}). */
    private static Page crafting(GuiContainer gui, RecipeHolder<CraftingRecipe> holder, IRecipeSlotsView slots) {
        if (!RecipeInfo.hasOverlayHandler(gui, "crafting") && !RecipeInfo.hasDefaultOverlay(gui, "crafting")) return null;
        CraftingRecipe recipe = holder.value();
        List<ItemStack[]> ingredients = new java.util.ArrayList<>();
        for (var ingredient : recipe.getIngredients()) ingredients.add(legacy(List.of(ingredient.getItems())));
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 0;
        if (ingredients.isEmpty()) {
            // a recipe that lists no ingredients (a special one): what JEI's page shows, which has the nine slots of the grid
            for (var slot : slots.getSlotViews(RecipeIngredientRole.INPUT)) ingredients.add(legacy(slot.getItemStacks().toList()));
            width = 3;
        }
        Object[] grid = grid(ingredients, width);
        if (grid == null) return null;
        ShapedRecipeHandler handler = new ShapedRecipeHandler();
        var result = recipe.getResultItem(net.minecraft.client.Minecraft.getInstance().level.registryAccess());
        ItemStack out = result.isEmpty() ? new ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Blocks.crafting_table) : ItemStack.mcc$wrap(result.copy());
        handler.arecipes.add(handler.new CachedShapedRecipe(3, 3, grid, out));
        return new Page(handler, 0);
    }

    private static ItemStack[] legacy(List<net.minecraft.world.item.ItemStack> stacks) {
        return stacks.stream().filter(s -> !s.isEmpty()).map(s -> ItemStack.mcc$wrap(s.copy())).toArray(ItemStack[]::new);
    }

    /** The nine cells of the grid; {@code width} 0: a recipe without a shape. Null when the recipe is larger than the grid. */
    static <T> Object[] grid(List<T[]> ingredients, int width) {
        Object[] grid = new Object[9];
        for (int i = 0; i < ingredients.size(); i++) {
            if (ingredients.get(i).length == 0) continue;
            int x = width == 0 ? i < 9 ? SHAPELESS[i][0] : 3 : i % width;
            int y = width == 0 ? i < 9 ? SHAPELESS[i][1] : 3 : i / width;
            if (x > 2 || y > 2) return null;
            grid[y * 3 + x] = ingredients.get(i);
        }
        return grid;
    }
}
