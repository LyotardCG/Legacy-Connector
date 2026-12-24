package org.kylepitcock.legacyconnector.mixin;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiddleCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge 1.18-1.20.1 dropped every ingredient's cached item list when tags were updated ({@code Ingredient.invalidateAll}, checked by
 * {@code getItems()} and {@code getStackingIds()}); NeoForge 1.21.1 binds tags before recipes load and keeps the first list for good. Legacy code relied
 * on the refresh: a script mod answers a tag value's items from its own tag view while recipes load, an empty tag there gives an empty list, and
 * without the refresh that empty list stayed: the recipe could never match, and its reader refused the empty ingredient the server sent (the client was
 * disconnected). The layer's tag-update count ({@link MiddleCompat#invalidateAll}) is checked here as Forge did.
 */
@Mixin(Ingredient.class)
public abstract class IngredientCacheGeneration1201Mixin {
    @Shadow
    public ItemStack[] itemStacks;
    @Shadow
    private IntList stackingIds;

    /** The tag-update count the caches were filled under. */
    @Unique
    private int legacyconnector$generation;

    @Inject(method = {"getItems", "getStackingIds"}, at = @At("HEAD"))
    private void legacyconnector$dropStaleCaches(CallbackInfoReturnable<?> cir) {
        int now = MiddleCompat.ingredientGeneration();
        if (legacyconnector$generation == now) return;
        legacyconnector$generation = now;
        itemStacks = null;
        stackingIds = null;
    }
}
