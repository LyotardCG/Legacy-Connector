package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacySoulSpeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's block change (and landing) asked the entity's soul speed methods after the other movement effects; for an entity whose class overrides them
 * ({@link LegacySoulSpeed}) 1.21.1's block change does the same once the enchantments' location effects ran.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLegacySoulSpeed1201Mixin {
    @Inject(method = "onChangedBlock", at = @At("TAIL"))
    private void legacyconnector$legacySoulSpeed(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        LegacySoulSpeed.changedBlock((LivingEntity) (Object) this);
    }
}
