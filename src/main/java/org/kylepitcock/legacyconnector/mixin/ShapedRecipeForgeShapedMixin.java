package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Forge 36 to 47 made vanilla's {@code ShapedRecipe} an {@code IShapedRecipe}: a legacy mod's recipe wrapping a shaped one casts the recipe its parent
 * serializer returned to it (Immersive Engineering 1.16's no-container-item recipes) and recipe viewers read its size through it. NeoForge 1.21.1 dropped
 * the interface; the stand-in is put back on the vanilla class, answering its own width and height.
 */
@Mixin(ShapedRecipe.class)
public abstract class ShapedRecipeForgeShapedMixin implements IShapedRecipe<CraftingInput> {
    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract int getHeight();

    @Override
    public int getRecipeWidth() {
        return getWidth();
    }

    @Override
    public int getRecipeHeight() {
        return getHeight();
    }
}
