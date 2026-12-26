package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawable;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IRecipeLayout;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.BlankRecipeCategory;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.BlankRecipeWrapper;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeHandler;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeWrapper;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Plugins written for JEI 2 and 3 (Minecraft 1.8.9 to 1.11.2), without the methods JEI 4 added. */
class Jei2PluginsTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** As a 1.8.9 mod has it: the four lists, no {@code getIngredients}. */
    private static final class Wrapper extends BlankRecipeWrapper {
        @Override
        public List getInputs() {
            return Arrays.asList(new ItemStack(Items.APPLE), null, List.of(new ItemStack(Items.STICK), new ItemStack(Items.BONE)));
        }

        @Override
        public List getOutputs() {
            return List.of(new ItemStack(Items.DIAMOND));
        }
    }

    private static final class Category extends BlankRecipeCategory<IRecipeWrapper> {
        final List<IRecipeWrapper> laidOut = new ArrayList<>();

        @Override
        public String getUid() {
            return "test.old";
        }

        @Override
        public String getTitle() {
            return "Old";
        }

        @Override
        public IDrawable getBackground() {
            return null;
        }

        @Override
        public void setRecipe(IRecipeLayout layout, IRecipeWrapper wrapper) {
            laidOut.add(wrapper);
            layout.getItemStacks().init(0, true, 0, 0);
            layout.getItemStacks().init(1, true, 18, 0);
            layout.getItemStacks().setFromRecipe(0, wrapper.getInputs().get(2));
            layout.getItemStacks().setFromRecipe(1, wrapper.getInputs().get(1));
        }
    }

    @Test
    void anOldWrapperTellsItsIngredients() {
        var ingredients = new Jei1122Bridge.Ingredients();
        new Wrapper().getIngredients(ingredients);
        var in = ingredients.getInputs(ItemStack.class);
        assertEquals(3, in.size());
        assertEquals(1, in.get(0).size());
        assertTrue(in.get(1).isEmpty(), "an empty slot keeps its place");
        assertEquals(2, in.get(2).size());
        assertEquals(Items.DIAMOND, ingredients.getOutputs(ItemStack.class).get(0).get(0).getItem());
    }

    @Test
    void anOldCategoryLaysItsRecipesOut() {
        var category = new Category();
        assertEquals("", category.getModName());
        var layout = new Jei1122Bridge.Layout(category);
        var wrapper = new Wrapper();
        category.setRecipe(layout, wrapper, new Jei1122Bridge.Ingredients());
        assertEquals(List.of(wrapper), category.laidOut);
    }

    @Test
    void anOldHandlerNamesOneCategoryForAllItsRecipes() {
        IRecipeHandler<String> handler = new IRecipeHandler<>() {
            @Override
            public Class<String> getRecipeClass() {
                return String.class;
            }

            @Override
            public String getRecipeCategoryUid() {
                return "test.old";
            }

            @Override
            public IRecipeWrapper getRecipeWrapper(String recipe) {
                return new Wrapper();
            }

            @Override
            public boolean isRecipeValid(String recipe) {
                return true;
            }
        };
        assertEquals("test.old", handler.getRecipeCategoryUid("a recipe"));
    }

    @Test
    void theOldHelpersAreThere() {
        var helpers = Jei1122Bridge.Helpers.INSTANCE;
        helpers.getNbtIgnoreList().ignoreNbtTagNames(Items.APPLE, "Charge");
        assertNotNull(helpers.getNbtRegistry());
        assertNotNull(helpers.getSubtypeRegistry());
    }
}
