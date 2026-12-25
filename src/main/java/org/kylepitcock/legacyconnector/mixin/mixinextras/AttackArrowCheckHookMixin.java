package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites.ARROW_TARGET}): 1.7.10 coremods changed which entities the server treats as arrows when a player attacks
 * (arrows are not attackable). A hook can only take an entity out of that class here (the game's check then goes on to cast it). A no-op without such a hook.
 */
@CoremodHook
@Mixin(targets = "net.minecraft.server.network.ServerGamePacketListenerImpl$1")
public abstract class AttackArrowCheckHookMixin {
    @WrapOperation(method = "onAttack", at = @At(value = "CONSTANT", args = "classValue=net/minecraft/world/entity/projectile/AbstractArrow"), require = 0)
    private boolean legacyconnector$coremodAttackArrow(Object entity, Operation<Boolean> original) {
        return original.call(entity) && !(CoremodSites.ARROW_TARGET.listed() && !CoremodSites.isArrowTarget((Entity) entity));
    }
}
