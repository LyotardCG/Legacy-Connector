package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyDyeableLeatherItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The dyeing recipe colours a legacy mod's item through the item's own {@code getColor} and {@code setColor}, as up to 1.20.1. */
@Mixin(DyedItemColor.class)
public abstract class DyedItemColorLegacy1201Mixin {
    @Inject(method = "applyDyes", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$ownColour(ItemStack stack, List<DyeItem> dyes, CallbackInfoReturnable<ItemStack> cir) {
        if (stack.getItem() instanceof LegacyDyeableLeatherItem) cir.setReturnValue(LegacyDyeableLeatherItem.dyeArmor(stack, dyes));
    }
}
