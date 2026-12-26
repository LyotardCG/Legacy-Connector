package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ForgeStepHeight1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An entity climbs what Forge's {@code getStepHeight()} answered ({@link ForgeStepHeight1201}), as Forge patched {@code Entity.collide}. */
@Mixin(Entity.class)
public abstract class StepHeight1201Mixin implements ForgeStepHeight1201 {
    @ModifyExpressionValue(method = "collide", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;maxUpStep()F"))
    private float legacyconnector$climbed(float step) {
        return ForgeStepHeight1201.climbed((Entity) (Object) this, step);
    }
}
