package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game plays the trade sound at the trader and takes every trader on the server for an entity. A legacy mod's merchant is traded with through an adapter:
 * a shift-click on its result threw after the item was moved and before it was paid for. The legacy merchant makes its own sound in {@code useRecipe}.
 */
@Mixin(MerchantMenu.class)
public abstract class MerchantMenuOtherTraderMixin {
    @Shadow @Final private Merchant trader;

    @Inject(method = "playTradeSound", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$traderIsNoEntity(CallbackInfo ci) {
        if (!(trader instanceof Entity)) ci.cancel();
    }
}
