package org.kylebeep.legacyconnector.compat.jei;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The recipe categories the running JEI shows, as the machine audit reads them: the machines (catalysts) of each and its first recipes with
 * their slots. 1.12.2 mods register their machines with JEI itself, not with NEI handlers.
 */
public final class JeiMachines {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/MachineAudit");
    /** Recipes read per category: enough to find some the machine takes. */
    private static final int RECIPES = 200;

    public record Shown(String uid, String title, List<ItemStack> machines, List<NeiBridge.Recipe> recipes) {}

    private JeiMachines() {}

    /** Every category that has recipes and at least one machine {@code wanted} accepts. */
    public static List<Shown> categories(java.util.function.Predicate<ItemStack> wanted) {
        IJeiRuntime runtime = Jei1122Bridge.Helpers.runtime;
        List<Shown> out = new ArrayList<>();
        if (runtime == null) return out;
        List<IRecipeCategory<?>> categories;
        try (var all = runtime.getRecipeManager().createRecipeCategoryLookup().get()) {
            categories = all.toList();
        }
        for (var category : categories) {
            // crafting tables are worked by a player
            if (category.getRecipeType().getUid().toString().equals("minecraft:crafting")) continue;
            try {
                List<ItemStack> machines;
                try (var c = runtime.getRecipeManager().createRecipeCatalystLookup(category.getRecipeType()).getItemStack()) {
                    machines = c.filter(wanted).toList();
                }
                if (machines.isEmpty()) continue;
                List<NeiBridge.Recipe> recipes = recipes(runtime, category);
                String uid = category.getRecipeType().getUid().toString();
                if (recipes.isEmpty()) LOG.info("MACHINE TEST: category {} [{}] skipped: no recipes", uid, category.getTitle().getString());
                else out.add(new Shown(uid, category.getTitle().getString(), machines, recipes));
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("MACHINE TEST: category {} could not be read", category.getRecipeType().getUid(), e);
            }
        }
        return out;
    }

    private static <T> List<NeiBridge.Recipe> recipes(IJeiRuntime runtime, IRecipeCategory<T> category) {
        List<NeiBridge.Recipe> out = new ArrayList<>();
        var none = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        List<T> found;
        try (var recipes = runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).get()) {
            found = recipes.limit(RECIPES).toList();
        }
        for (T recipe : found) {
            var layout = runtime.getRecipeManager().createRecipeLayoutDrawable(category, recipe, none).orElse(null);
            if (layout == null) continue;
            List<NeiBridge.Slot> inputs = new ArrayList<>(), outputs = new ArrayList<>(), others = new ArrayList<>();
            for (IRecipeSlotView view : layout.getRecipeSlotsView().getSlotViews()) {
                List<ItemStack> stacks = view.getItemStacks().filter(s -> !s.isEmpty()).map(ItemStack::copy).toList();
                var fluids = view.getIngredients(NeoForgeTypes.FLUID_STACK).map(net.neoforged.neoforge.fluids.FluidStack::copy).toList();
                if (stacks.isEmpty() && fluids.isEmpty()) continue;
                int x = 0, y = 0;
                if (view instanceof IRecipeSlotDrawable drawn) {
                    x = drawn.getRect().getX();
                    y = drawn.getRect().getY();
                }
                var slot = new NeiBridge.Slot(x, y, stacks, fluids);
                if (view.getRole() == RecipeIngredientRole.INPUT) inputs.add(slot);
                else if (view.getRole() == RecipeIngredientRole.OUTPUT) outputs.add(slot);
                else others.add(slot);
            }
            out.add(new NeiBridge.Recipe(inputs, outputs, others, null, 0, null));
        }
        return out;
    }
}
