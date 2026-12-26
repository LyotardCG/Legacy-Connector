package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.CraftingWindow;
import org.spongepowered.asm.mixin.Mixin;

/** Legacy recipes know the window they are looked up for ({@link CraftingWindow}); the player's own 2x2 grid uses the crafting table's lookup too. */
@Mixin(CraftingMenu.class)
public abstract class CraftingWindowMixin {
    @WrapMethod(method = "slotChangedCraftingGrid")
    private static void legacyconnector$lookup(AbstractContainerMenu menu, Level level, Player player, CraftingContainer grid, ResultContainer result,
            RecipeHolder<CraftingRecipe> recipe, Operation<Void> original) {
        var before = CraftingWindow.begin(menu);
        try {
            original.call(menu, level, player, grid, result, recipe);
        } finally {
            CraftingWindow.end(before);
        }
    }

    @WrapMethod(method = "recipeMatches")
    private boolean legacyconnector$matches(RecipeHolder<CraftingRecipe> recipe, Operation<Boolean> original) {
        var before = CraftingWindow.begin((AbstractContainerMenu) (Object) this);
        try {
            return original.call(recipe);
        } finally {
            CraftingWindow.end(before);
        }
    }
}
