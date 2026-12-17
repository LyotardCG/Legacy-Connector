package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.SoftLink1201Runtime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A translated 1.20.1 mod's entity that reaches a member 1.21.1 lacks (a soft link that throws a {@code SoftLinkException}) while it ticks must not end the
 * server: vanilla turns every tick exception into a "Ticking entity" crash. The entity is removed instead and the mod and member are logged once;
 * every other exception is left to vanilla.
 */
@Mixin(Level.class)
public abstract class EntityTickSoftLinkGuardMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @WrapOperation(method = "guardEntityTick", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"), require = 0)
    private void legacyconnector$containSoftLink(Consumer consumer, Object entity, Operation<Void> original) {
        try {
            original.call(consumer, entity);
        } catch (RuntimeException e) {
            if (!(entity instanceof Entity) || !SoftLink1201Runtime.containEntityTick((Entity) entity, e)) throw e;
        }
    }
}
