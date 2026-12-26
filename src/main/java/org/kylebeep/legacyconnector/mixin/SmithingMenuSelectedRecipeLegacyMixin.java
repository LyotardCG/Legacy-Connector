package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipe;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MenuFields1201;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.19.2 {@code SmithingMenu.createResult} put the first matching recipe in {@code selectedRecipe} and made the result from the field, so a mod
 * writing the field in between chose the recipe. 1.21.1 works on a local and writes the field last. The field is set first again, and what a mod puts
 * there is assembled, kept and recorded as used. Without such a write every value is 1.21.1's.
 */
@Mixin(value = SmithingMenu.class, priority = 900)
public abstract class SmithingMenuSelectedRecipeLegacyMixin {
    @Shadow
    private RecipeHolder<SmithingRecipe> selectedRecipe;

    @SuppressWarnings("unchecked")
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"), require = 0)
    private Object legacyconnector$fieldFirst(Object first, @Share("first") LocalRef<Object> firstRef, @Share("before") LocalRef<Object> before) {
        before.set(selectedRecipe);
        firstRef.set(first);
        selectedRecipe = (RecipeHolder<SmithingRecipe>) first;
        return first;
    }

    /** Asked at the assembling, the last use of the recipe before the field is written: the old hooks stand between the list and it. */
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/SmithingRecipe;assemble(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0)
    private ItemStack legacyconnector$assembleChosen(SmithingRecipe local, RecipeInput input, HolderLookup.Provider registries, Operation<ItemStack> original,
            @Share("first") LocalRef<Object> first) {
        RecipeHolder<SmithingRecipe> chosen = MenuFields1201.chosen(null, selectedRecipe, first.get());
        return original.call(chosen != null ? chosen.value() : local, input, registries);
    }

    /** A result the world's features forbid leaves the field as it was, as 1.21.1 does. */
    @SuppressWarnings("unchecked")
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isItemEnabled(Lnet/minecraft/world/flag/FeatureFlagSet;)Z"), require = 0)
    private boolean legacyconnector$forbidden(ItemStack result, FeatureFlagSet features, Operation<Boolean> original,
            @Share("first") LocalRef<Object> first, @Share("before") LocalRef<Object> before) {
        boolean enabled = original.call(result, features);
        if (!enabled && first.get() != null) selectedRecipe = (RecipeHolder<SmithingRecipe>) before.get();
        return enabled;
    }

    @WrapOperation(method = "createResult", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/inventory/SmithingMenu;selectedRecipe:Lnet/minecraft/world/item/crafting/RecipeHolder;"), require = 0)
    private void legacyconnector$keepChosen(SmithingMenu menu, RecipeHolder<SmithingRecipe> local, Operation<Void> original, @Share("first") LocalRef<Object> first) {
        original.call(menu, MenuFields1201.chosen(local, selectedRecipe, first.get()));
    }

    /** Runs after the field write above, so the field is the recipe in use. */
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ResultContainer;setRecipeUsed(Lnet/minecraft/world/item/crafting/RecipeHolder;)V"), require = 0)
    private void legacyconnector$chosenUsed(ResultContainer slots, RecipeHolder<?> local, Operation<Void> original,
            @Share("first") LocalRef<Object> first) {
        original.call(slots, first.get() != null ? selectedRecipe : local);
    }
}
