package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod's entity that overrides 1.20.1's {@code LivingEntity.canSpawnSoulSpeedParticle()} (forward/1.20.1/mc-bridges.tsv): whether the
 * soul particles and sounds of its boots show this tick. In 1.21.1 those are the tick effects of the soul speed enchantment; {@link LegacySoulSpeed}
 * runs them only while the override says yes.
 */
public interface LegacySoulSpeedParticles {
    boolean canSpawnSoulSpeedParticle();
}
