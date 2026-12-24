package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/** Implemented by a mod item class that overrides 1.20.1's {@code Item.isEdible()} ({@link OverrideBridges1201#foodProperties}). */
public interface LegacyEdible {
    boolean isEdible();
}
