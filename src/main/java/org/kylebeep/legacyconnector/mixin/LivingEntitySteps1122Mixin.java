package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.entity.LivingSteps1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where 1.12.2 ran {@code EntityLivingBase.frostWalk} and {@code checkTotemDeathProtection}: runs them when a mod's mixin hooks them (see {@link LivingSteps1122}). */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySteps1122Mixin {
    @Inject(method = "onChangedBlock", at = @At("TAIL"), require = 0)
    private void legacyconnector$frostWalk(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        if (LegacyMods.hasFamily("1.12.2") && LivingSteps1122.walkHooked()) LivingSteps1122.walk((LivingEntity) (Object) this, pos);
    }

    @WrapOperation(method = "hurt", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;checkTotemDeathProtection(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean legacyconnector$totem(LivingEntity self, DamageSource source, Operation<Boolean> original) {
        if (!LegacyMods.hasFamily("1.12.2") || !LivingSteps1122.totemHooked()) return original.call(self, source);
        return LivingSteps1122.savedFromDeath(self, source, () -> original.call(self, source));
    }
}
