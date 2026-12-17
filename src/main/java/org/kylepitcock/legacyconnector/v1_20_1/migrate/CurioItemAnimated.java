package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** An {@code ICurioItem} with Curios 5's {@code curioAnimate}, which Curios 9 no longer calls. */
public interface CurioItemAnimated {
    void curioAnimate(String identifier, int index, LivingEntity entity, ItemStack stack);
}
