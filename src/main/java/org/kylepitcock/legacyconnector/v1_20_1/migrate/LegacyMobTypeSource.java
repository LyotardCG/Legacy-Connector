package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/** Implemented by a mod entity class that overrides 1.20.1's {@code LivingEntity.getMobType()} ({@code MobType} became entity type tags in 1.21.1). */
public interface LegacyMobTypeSource {
    LegacyMobType getMobType();
}
