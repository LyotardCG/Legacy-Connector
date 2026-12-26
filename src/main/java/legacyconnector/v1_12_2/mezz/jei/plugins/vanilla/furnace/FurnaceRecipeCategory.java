package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.furnace;

import legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawableAnimated;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawableStatic;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * JEI's base of the furnace categories, which mods extend for their own fuel and smelting categories. JEI 2 and 3 took the flame and the arrow
 * from the game's furnace screen and offered its place to subclasses; JEI 4 (1.12.2) had them on a sheet of its own. The layer answers the
 * furnace screen with those pieces at their old places, so both kinds of subclass find them here.
 */
public abstract class FurnaceRecipeCategory<T extends legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeWrapper> extends legacyconnector.v1_12_2.mezz.jei.api.recipe.BlankRecipeCategory<T> {
    protected static final int inputSlot = 0;
    protected static final int fuelSlot = 1;
    protected static final int outputSlot = 2;
    protected final ResourceLocation backgroundLocation = new ResourceLocation("minecraft", "textures/gui/container/furnace.png");
    protected final IDrawableStatic staticFlame;
    protected final IDrawableAnimated animatedFlame;
    /** JEI 2 to 4.5's name of the animated flame. */
    protected final IDrawableAnimated flame;
    protected final IDrawableAnimated arrow;

    /** The flame burns down in 300 ticks, the arrow fills in 200. */
    public FurnaceRecipeCategory(legacyconnector.v1_12_2.mezz.jei.api.IGuiHelper guiHelper) {
        this.staticFlame = guiHelper.createDrawable(legacyconnector.v1_12_2.mezz.jei.config.Constants.RECIPE_GUI_VANILLA, 82, 114, 14, 14);
        this.animatedFlame = guiHelper.createAnimatedDrawable(staticFlame, 300, IDrawableAnimated.StartDirection.TOP, true);
        this.flame = animatedFlame;
        this.arrow = guiHelper.createAnimatedDrawable(guiHelper.createDrawable(legacyconnector.v1_12_2.mezz.jei.config.Constants.RECIPE_GUI_VANILLA, 82, 128, 24, 17), 200,
                IDrawableAnimated.StartDirection.LEFT, false);
    }
}
