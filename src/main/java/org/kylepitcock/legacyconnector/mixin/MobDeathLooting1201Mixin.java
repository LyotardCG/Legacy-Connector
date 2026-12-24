package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.DeathLooting1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16-1.20 {@code Mob.dropCustomDeathLoot} dropped a piece of equipment when {@code max(random - looting * 0.01, 0) < chance}; 1.21.1 adds the
 * looting enchantment to the chance instead. When a legacy mixin replaced the looting level ({@link DeathLooting1201}), the roll moves by the
 * difference, so the drop happens as the replaced level made it happen in 1.16.
 */
@Mixin(Mob.class)
public abstract class MobDeathLooting1201Mixin {
    @ModifyExpressionValue(method = "dropCustomDeathLoot", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F"), require = 0)
    private float legacyconnector$replacedLooting(float roll) {
        int delta = DeathLooting1201.delta();
        return delta == 0 ? roll : roll - delta * 0.01F;
    }
}
