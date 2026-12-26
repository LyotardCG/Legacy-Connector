package testmod1710;

import java.awt.Rectangle;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.recipe.TemplateRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/** A mod's recipe handler with a transfer area on its machine's GUI. */
public class RecipeHandler1710 extends TemplateRecipeHandler {
    /** The machine's GUI. */
    public static class Gui extends GuiContainer {
        public Gui() {
            super(null);
        }

        @Override
        public void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        }
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(10, 20, 24, 18), "testmod.press"));
    }

    @Override
    public List<Class<? extends GuiContainer>> getRecipeTransferRectGuis() {
        return List.of(Gui.class);
    }

    /** One recipe for the kind "testmod.press", none for anything else. */
    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals("testmod.press")) arecipes.add(null);
    }

    @Override
    public String getGuiTexture() {
        return null;
    }

    @Override
    public String getRecipeName() {
        return "Press";
    }
}
