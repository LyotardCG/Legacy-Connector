package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.Pose;

/** Entities answer 1.20.1's {@code canEnterPose(Pose)} through this (the method the layer puts back on {@code Entity}, {@code EntityPose1201Mixin}). */
public interface PoseCheck1201 {
    boolean lc$canEnterPose(Pose pose);
}
