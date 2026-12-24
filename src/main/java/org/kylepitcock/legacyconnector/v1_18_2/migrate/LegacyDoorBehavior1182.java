package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** 1.18.2's {@code InteractWithDoor} object, put back on the 1.21.1 class (InteractWithDoorLegacy1182Mixin): its start conditions and its start. */
public interface LegacyDoorBehavior1182 {
    boolean legacyconnector$canStart(ServerLevel level, LivingEntity entity);

    void legacyconnector$start(ServerLevel level, LivingEntity entity, long time);
}
