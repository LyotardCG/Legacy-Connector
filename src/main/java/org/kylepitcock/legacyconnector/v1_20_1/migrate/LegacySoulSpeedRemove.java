package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod's entity that overrides 1.20.1's {@code LivingEntity.removeSoulSpeed()} (forward/1.20.1/mc-bridges.tsv): taking the soul speed
 * boost off when the entity leaves the ground or flies. See {@link LegacySoulSpeed}.
 */
public interface LegacySoulSpeedRemove {
    void removeSoulSpeed();
}
