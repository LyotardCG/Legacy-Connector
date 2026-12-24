package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Pushthrough1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16's {@code Entity.push(Entity)} scaled both entities' pushes by {@code 1 - pushthrough} of the entity it ran on; 1.17 removed the field. A
 * value a 1.16.5 mod set ({@link Pushthrough1165}) scales them again; entities without one (all others) push as 1.21.1 does.
 */
@Mixin(Entity.class)
public abstract class EntityPushthrough1165Mixin {
    @WrapOperation(method = "push(Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;push(DDD)V"), require = 0)
    private void legacyconnector$pushthrough(Entity target, double x, double y, double z, Operation<Void> original) {
        double scale = Pushthrough1165.scale((Entity) (Object) this);
        if (scale != 1.0) {
            x *= scale;
            z *= scale;
        }
        original.call(target, x, y, z);
    }
}
