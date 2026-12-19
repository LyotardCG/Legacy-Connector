package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesMore1122;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Coremod hook sites (generic, {@code CoremodSitesMore1122.ITEM_GRAVITY_APPLIED}, {@code ITEM_ENTITY_HURT}): 1.12.2 coremods apply an item entity's gravity themselves in place of {@code motionY -= 0.04}, and cancel damage to item entities first thing. A no-op without such a hook.
 */
@CoremodHook
@Mixin(ItemEntity.class)
public abstract class ItemEntityHook1122Mixin {
    // 1.20.1 applies the item gravity inline behind isNoGravity(): a hook that handled it makes the item weightless for this tick
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;isNoGravity()Z"), require = 0)
    private boolean legacyconnector$coremodItemGravityApplied(ItemEntity self, Operation<Boolean> original) {
        if (original.call(self)) return true;
        return CoremodSitesMore1122.ITEM_GRAVITY_APPLIED.listed() && CoremodSitesMore1122.itemGravityApplied(self);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodItemEntityHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (CoremodSitesMore1122.ITEM_ENTITY_HURT.listed() && CoremodSitesMore1122.itemEntityHurtCancelled((ItemEntity) (Object) this, source, amount)) {
            cir.setReturnValue(false);
        }
    }
}
