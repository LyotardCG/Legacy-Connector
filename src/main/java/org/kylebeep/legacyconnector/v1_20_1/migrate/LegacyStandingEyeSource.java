package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;

/** Implemented by a mod entity class that overrides 1.20.1's {@code getStandingEyeHeight(pose, dimensions)} (or that of 1.14 to 1.19.2, the same method). */
public interface LegacyStandingEyeSource {
    float getStandingEyeHeight(Pose pose, EntityDimensions dimensions);
}
