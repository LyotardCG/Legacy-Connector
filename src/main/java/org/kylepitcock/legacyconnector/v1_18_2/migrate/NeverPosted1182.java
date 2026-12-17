package org.kylepitcock.legacyconnector.v1_18_2.migrate;

/**
 * An event of an old Forge that 1.21.1 never posts and that mods listened to on either bus (Forge 40's {@code RegistryEvent.MissingMappings}): its
 * listeners are accepted on the mod bus and on the game bus, and dropped (NeoForge's game bus refuses mod-bus events, its mod buses refuse the others).
 */
public interface NeverPosted1182 {
}
