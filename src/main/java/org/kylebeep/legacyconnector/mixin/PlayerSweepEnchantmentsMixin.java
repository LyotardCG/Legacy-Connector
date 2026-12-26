package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.core.EnchantmentCalls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.21.1 runs the after-hit effects for swept entities too; up to 1.20.1 only the entity that was hit had them (see {@link EnchantmentCalls#swept}). */
@Mixin(Player.class)
public abstract class PlayerSweepEnchantmentsMixin {
    @WrapOperation(method = "attack", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void legacyconnector$sweptEntity(ServerLevel level, Entity entity, DamageSource source, Operation<Void> original, @Local(argsOnly = true) Entity target) {
        if (entity == target) original.call(level, entity, source);
        else EnchantmentCalls.swept(entity, () -> original.call(level, entity, source));
    }
}
