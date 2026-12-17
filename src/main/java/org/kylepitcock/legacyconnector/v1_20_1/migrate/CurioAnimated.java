package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;

/** An {@code ICurio} with Curios 5's {@code curioAnimate}, which Curios 9 no longer calls. */
public interface CurioAnimated {
    void curioAnimate(String identifier, int index, LivingEntity entity);
}
