package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.CitadelDisplay1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * LIBRARY COMPAT (Citadel for 1.21.1, checked against 2.7.1 and 2.7.6): its display items show what a 1.20.1 mod's data names in the stack's tag, which that
 * build no longer reads ({@link CitadelDisplay1201}). Does nothing without Citadel or for a stack without the old tag.
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.citadel.client.CitadelItemstackRenderer", remap = false)
public abstract class CitadelDisplayItemMixin {
    @ModifyVariable(method = "renderByItem", at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private ItemStack legacyconnector$oldTagAsComponents(ItemStack stack) {
        return CitadelDisplay1201.shown(stack);
    }

    @ModifyExpressionValue(method = "renderByItem", at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"), remap = false, require = 0)
    private Object legacyconnector$namedEffect(Object turn, @Local(argsOnly = true) ItemStack stack) {
        return CitadelDisplay1201.effect(stack, turn);
    }
}
