package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.projectile.Projectile;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HitRules1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A click finds a legacy mod's fireball, as up to 1.20.1 ({@link HitRules1201#pickable}). */
@Mixin(Projectile.class)
public abstract class ProjectilePickable1201Mixin {
    @ModifyReturnValue(method = "isPickable", at = @At("RETURN"))
    private boolean legacyconnector$oldPickable(boolean pickable) {
        return pickable || HitRules1201.pickable((Projectile) (Object) this);
    }
}
