package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyBrain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The two places Forge 1.20.1 posted {@code LivingMakeBrainEvent} from: the entity's constructor and the reading of its saved brain. */
@Mixin(LivingEntity.class)
public abstract class LivingMakeBrainLegacy1201Mixin {
    @WrapOperation(method = {"<init>", "readAdditionalSaveData"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;makeBrain(Lcom/mojang/serialization/Dynamic;)Lnet/minecraft/world/entity/ai/Brain;"))
    private Brain<?> legacyconnector$makeBrain(LivingEntity self, Dynamic<?> data, Operation<Brain<?>> make) {
        return LegacyBrain.onMakeBrain(self, make.call(self, data), data);
    }
}
