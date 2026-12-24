package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Implemented by a mod entity class that overrides 1.20.1's {@code Entity.findDimensionEntryPoint(destination)} (forward/1.20.1/mc-bridges.tsv). 1.20.1's
 * {@code changeDimension} asked it for the arrival point and stayed put when it answered null (an entity that must never leave its dimension, such as
 * a thrown hammer). 1.21.1 takes the destination from the portal; EntityLegacyEntryPoint1201Mixin asks the override first.
 */
public interface LegacyEntryPointSource {
    LegacyPortalInfo findDimensionEntryPoint(ServerLevel destination);

    /** The entity whose override is being asked: its super call answers {@link #DEFAULT}, the 1.21.1 portal decides the actual arrival. */
    ThreadLocal<Entity> ASKING = new ThreadLocal<>();

    LegacyPortalInfo DEFAULT = new LegacyPortalInfo(Vec3.ZERO, Vec3.ZERO, 0.0F, 0.0F);

    /** Whether the entity's override lets it change to {@code destination} (an override answering null keeps it where it is). */
    static boolean allows(Object entity, ServerLevel destination) {
        if (!(entity instanceof LegacyEntryPointSource source)) return true;
        Entity before = ASKING.get();
        ASKING.set((Entity) entity);
        try {
            return source.findDimensionEntryPoint(destination) != null;
        } finally {
            ASKING.set(before);
        }
    }
}
