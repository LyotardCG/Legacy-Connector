package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Forge 1.20.1's {@code ProjectileImpactEvent.ImpactResult}, which NeoForge 1.21.1 dropped (its event is only cancelable). Mods that copied the
 * arrow tick (a thrown weapon's entity) switch over the result of {@link ImpactCompat#impactResultNullable}, so the constants and their order
 * (the {@code ordinal()} lookup table of the switch) are the original ones.
 */
public enum LegacyImpactResult {
    DEFAULT,
    SKIP_ENTITY,
    STOP_AT_CURRENT,
    STOP_AT_CURRENT_NO_DAMAGE
}
