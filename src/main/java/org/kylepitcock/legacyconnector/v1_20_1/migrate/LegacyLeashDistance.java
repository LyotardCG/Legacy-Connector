package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod mob class that overrides 1.20.1's {@code Mob.onLeashDistance(float)}, which 1.20.1's {@code PathfinderMob.tickLeash} called with
 * the distance to the leash holder. 1.21.1 has no such hook; the layer calls the mod's method from {@code PathfinderMob.handleLeashAtDistance}.
 */
public interface LegacyLeashDistance {
    void onLeashDistance(float distance);
}
