package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.resource.ContextAwareReloadListener;
import org.kylepitcock.legacyconnector.core.event.GuardedReloadListeners;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The condition context of each data reload, taken from the recipe manager (every reload hands it one), so it is known even when no legacy mod adds a
 * reload listener of its own: legacy tag lookups made while recipes parse read the tags this reload loaded through it ({@code PendingTags1171}).
 */
@Mixin(ContextAwareReloadListener.class)
public abstract class RecipeManagerReloadContextMixin {
    @Inject(method = "injectContext", at = @At("HEAD"), require = 0)
    private void legacyconnector$rememberReloadContext(ICondition.IContext context, HolderLookup.Provider registryLookup, CallbackInfo ci) {
        if ((Object) this instanceof RecipeManager) GuardedReloadListeners.rememberContext(context);
    }
}
