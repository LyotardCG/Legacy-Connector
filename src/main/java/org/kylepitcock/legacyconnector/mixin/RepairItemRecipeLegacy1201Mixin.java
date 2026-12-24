package org.kylepitcock.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.RoundCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Puts back the 1.20.1 pair check of {@code RepairItemRecipe.matches(container, level)} (mixin-targets.tsv S row): 1.20.1 compared the second stack
 * with the first ({@code itemstack.is(itemstack1.getItem())}, both stacks locals) inside {@code matches}; 1.21.1 does it in the static
 * {@code canCombine} that {@code getItemsToCombine} calls. Legacy injections at that comparison run in {@code lc$legacyMatches}, which has the two
 * stacks as its locals in the old order, and a recipe a handler answers false for does not match, as before.
 */
@Mixin(value = RepairItemRecipe.class, priority = 100)
public abstract class RepairItemRecipeLegacy1201Mixin {
    /** The pair {@code lc$legacyMatches} compares (the recipe object is shared by every thread that matches recipes). */
    @Unique
    private static final ThreadLocal<Pair<ItemStack, ItemStack>> LC$PAIR = new ThreadLocal<>();

    @Shadow
    @Nullable
    private Pair<ItemStack, ItemStack> getItemsToCombine(CraftingInput input) {
        throw new AssertionError();
    }

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void lc$legacyPairPoint(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        Pair<ItemStack, ItemStack> pair = getItemsToCombine(input);
        if (pair == null) return;
        LC$PAIR.set(pair);
        try {
            if (!lc$legacyMatches(RoundCompat.craftingContainer(input), level)) cir.setReturnValue(false);
        } finally {
            LC$PAIR.remove();
        }
    }

    /** The old method's state at the comparison: the parameters, then the later stack and the first one (1.20.1's locals, in that order). */
    private boolean lc$legacyMatches(CraftingContainer container, Level level) {
        Pair<ItemStack, ItemStack> pair = LC$PAIR.get();
        ItemStack itemstack = pair.getSecond();
        ItemStack itemstack1 = pair.getFirst();
        return itemstack.is(itemstack1.getItem());
    }
}
