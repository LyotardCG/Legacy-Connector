package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.DeathLooting1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Brackets a death's drops for {@link DeathLooting1201}: the looting level 1.16-1.20 passed to {@code dropCustomDeathLoot}, which legacy mixins of
 * that method read and replace, belongs to the death being handled.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathLooting1201Mixin {
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), require = 0)
    private void legacyconnector$beginDeathLooting(ServerLevel level, DamageSource source, CallbackInfo ci) {
        DeathLooting1201.begin((LivingEntity) (Object) this, source);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"), require = 0)
    private void legacyconnector$endDeathLooting(ServerLevel level, DamageSource source, CallbackInfo ci) {
        DeathLooting1201.end();
    }
}
