package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ForgeStepHeight1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A mob jumps only at what it cannot climb ({@link ForgeStepHeight1201}, Forge's patch of {@code MoveControl.tick}). */
@Mixin(MoveControl.class)
public abstract class MoveControlStepHeight1201Mixin {
    @Shadow
    @Final
    protected Mob mob;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;maxUpStep()F"))
    private float legacyconnector$climbed(float step) {
        return ForgeStepHeight1201.climbed(mob, step);
    }
}
