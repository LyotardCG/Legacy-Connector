package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;

/** Implemented by a mod entity class that overrides 1.20.1's {@code Entity.getEyeHeight(pose, dimensions)} (final in {@code LivingEntity}: a projectile, a vehicle). */
public interface LegacyEyeHeightSource {
    float getEyeHeight(Pose pose, EntityDimensions dimensions);
}
