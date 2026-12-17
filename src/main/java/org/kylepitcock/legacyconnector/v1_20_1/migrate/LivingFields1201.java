package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;

/** {@code LivingEntity} fields 1.21.1 renamed (rows {@code $get$}/{@code $set$} in {@code mc-calls.tsv}); the field is opened by the access transformer. */
public final class LivingFields1201 {
    private LivingFields1201() {}

    /** 1.20.1 {@code lyHeadRot}, 1.21.1 {@code lerpYHeadRot}: the head yaw the entity interpolates to. */
    public static double getLyHeadRot(LivingEntity entity) {
        return entity.lerpYHeadRot;
    }

    public static void setLyHeadRot(LivingEntity entity, double value) {
        entity.lerpYHeadRot = value;
    }
}
