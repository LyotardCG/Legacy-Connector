package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSitesWorld.FIRE_PROTECTION}): 1.7.10 coremods changed the fire protection level that shortens burning (1.21: the
 * burning time attribute, scaled by the hooked level). A no-op without such hooks.
 */
@CoremodHook
@Mixin(net.minecraft.world.entity.Entity.class)
public abstract class BurningTimeHookMixin {
    // 1.20.1 has no burning-time attribute: fire protection shortens the ticks in ProtectionEnchantment.getFireAfterDampener
    @WrapOperation(method = "setSecondsOnFire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/ProtectionEnchantment;getFireAfterDampener(Lnet/minecraft/world/entity/LivingEntity;I)I"), require = 0)
    private int legacyconnector$coremodBurning(LivingEntity self, int ticks, Operation<Integer> original) {
        int dampened = original.call(self, ticks);
        if (!CoremodSitesWorld.FIRE_PROTECTION.listed()) return dampened;
        double factor = CoremodSitesWorld.burningFactor(self, 1.0);
        return factor == 1.0 ? dampened : (int) Math.floor(dampened * factor);
    }
}
