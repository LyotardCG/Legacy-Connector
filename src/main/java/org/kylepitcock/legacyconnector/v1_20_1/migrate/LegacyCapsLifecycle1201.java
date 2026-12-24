package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * A vanilla block entity class on which the layer put back Forge 1.20.1's {@code invalidateCaps()} / {@code reviveCaps()} (so that 1.20.1 mods'
 * injections into them have a target): Forge called them from {@code setRemoved()} and {@code clearRemoved()}, and the layer's block entity mixin does
 * the same through this interface.
 */
public interface LegacyCapsLifecycle1201 {
    void legacyconnector$invalidateCaps();

    void legacyconnector$reviveCaps();
}
