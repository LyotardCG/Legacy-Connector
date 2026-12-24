package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.EyeHeight1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player's dimensions carry the eye height a 1.19.2 mod's injection into the put-back {@code Player.getStandingEyeHeight} answers
 * ({@code PlayerStandingEyeHeightLegacy1192Mixin}, {@code EyeHeight1192}); without such an injection nothing changes.
 */
@Mixin(value = LivingEntity.class, priority = 100)
public abstract class LivingEntityEyeHeightLegacy1192Mixin {
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$standingEyeHeight(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (!((Object) this instanceof Player player)) return;
        EntityDimensions changed = EyeHeight1192.withLegacyEyeHeight(player, pose, cir.getReturnValue());
        if (changed != null) cir.setReturnValue(changed);
    }
}
