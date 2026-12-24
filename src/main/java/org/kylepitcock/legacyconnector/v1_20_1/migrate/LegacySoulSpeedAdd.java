package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod's entity that overrides 1.20.1's {@code LivingEntity.tryAddSoulSpeed()} (forward/1.20.1/mc-bridges.tsv): the soul speed boost of
 * the entity's boots when it reaches a soul speed block. 1.21.1 has no such method: the boost (and the boots' wear) are the location effects of the
 * soul speed enchantment, which {@link LegacySoulSpeed} hands to the override for such an entity.
 */
public interface LegacySoulSpeedAdd {
    void tryAddSoulSpeed();
}
