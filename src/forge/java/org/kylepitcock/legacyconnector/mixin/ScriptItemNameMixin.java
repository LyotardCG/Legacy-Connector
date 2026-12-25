package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.core.scripts.ScriptItemProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The name a legacy script gave an item ({@code <item>.displayName = "..."}); 1.20.1 has no item_name component for it. */
@Mixin(Item.class)
public abstract class ScriptItemNameMixin {
    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$scriptName(ItemStack stack, CallbackInfoReturnable<Component> cir) {
        if (ScriptItemProperties.NAMES.isEmpty()) return;
        Component name = ScriptItemProperties.NAMES.get(stack.getItem());
        if (name != null) cir.setReturnValue(name.copy());
    }
}
