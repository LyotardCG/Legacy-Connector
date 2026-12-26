package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The walked distance of the entity's next step ({@code nextStepDistance} up to 1.12.2), compared with {@code moveDist}. */
@Mixin(Entity.class)
public interface EntityNextStepAccess {
    @Accessor("nextStep")
    float legacyconnector$nextStep();

    @Accessor("nextStep")
    void legacyconnector$nextStep(float distance);
}
