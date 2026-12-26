package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The menu's trader, for the 1.12.2 view of the menu. */
@Mixin(MerchantMenu.class)
public interface MerchantMenuAccess1122 {
    @Accessor("trader")
    Merchant legacyconnector$trader();
}
