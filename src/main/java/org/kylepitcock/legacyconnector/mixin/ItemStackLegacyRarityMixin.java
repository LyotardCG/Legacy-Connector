package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.OverrideHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1 asked the item (stack-sensitive) for its rarity; 1.21.1 reads the rarity component and has no hook. A translated mod item that overrides
 * {@code Item.getRarity(ItemStack)} implements {@code LegacyRaritySource}; the override answers here (nothing happens for every other item). The override's
 * own {@code super.getRarity(stack)} reaches the component (re-entry guard in {@link OverrideHooks1201#legacyRarity}).
 */
@Mixin(ItemStack.class)
public abstract class ItemStackLegacyRarityMixin {
    @Inject(method = "getRarity", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyRarity(CallbackInfoReturnable<Rarity> cir) {
        Rarity rarity = OverrideHooks1201.legacyRarity((ItemStack) (Object) this);
        if (rarity != null) cir.setReturnValue(rarity);
    }
}
