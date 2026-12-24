package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod mob class that overrides 1.20.1's {@code Mob.tickLeash()} (its own leash behaviour: a longer lead, sitting pets). 1.21.1 ticks
 * leashes in {@code Leashable.tickLeash(entity)} from {@code Entity.baseTick}; for such a mob the layer calls the mod's method there instead.
 */
public interface LegacyLeashTicker {
    void tickLeash();
}
