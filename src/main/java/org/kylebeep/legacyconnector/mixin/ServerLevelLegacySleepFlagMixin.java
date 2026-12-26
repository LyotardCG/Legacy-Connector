package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import org.kylebeep.legacyconnector.v1_16_5.migrate.SleepFlag1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The night is skipped as the 1.16 field {@code ServerLevel.allPlayersSleeping} says, where a 1.16 mod's hook wrote it ({@link SleepFlag1165}). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelLegacySleepFlagMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"), require = 0)
    private boolean legacyconnector$legacySleepFlag(boolean enough) {
        return SleepFlag1165.apply((ServerLevel) (Object) this, enough);
    }
}
