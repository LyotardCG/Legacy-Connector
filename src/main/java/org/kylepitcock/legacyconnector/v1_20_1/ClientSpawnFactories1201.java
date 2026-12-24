package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import net.minecraft.world.entity.EntityType;

/**
 * Forge's {@code EntityType.Builder.setCustomClientFactory} (Forge 36 to 47, so 1.16.5 to 1.20.1 mods): the function that made the client's copy of an entity
 * spawned through Forge's spawn message, from that message (position, rotation, the mod's extra spawn data) and the client level. Mods that build their type
 * with {@code createNothing} (no factory of its own) relied on it to have the entity on the client at all. The builder call records the function here; the
 * built type takes it over ({@code EntityTypeBuilderClientFactory1201Mixin}), and the client spawns such types through it ({@code client.ClientSpawn1201}).
 */
public final class ClientSpawnFactories1201 {
    private static final Map<EntityType.Builder<?>, BiFunction<?, ?, ?>> BUILDERS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<EntityType<?>, BiFunction<?, ?, ?>> TYPES = new ConcurrentHashMap<>();

    private ClientSpawnFactories1201() {}

    /** {@code builder.setCustomClientFactory(factory)}. */
    public static void remember(EntityType.Builder<?> builder, BiFunction<?, ?, ?> factory) {
        if (builder != null && factory != null) BUILDERS.put(builder, factory);
    }

    /** The builder made {@code type}: a factory given to the builder belongs to the type from now on. */
    public static void built(EntityType.Builder<?> builder, EntityType<?> type) {
        if (type == null || BUILDERS.isEmpty()) return;
        BiFunction<?, ?, ?> factory = BUILDERS.get(builder);
        if (factory != null) TYPES.put(type, factory);
    }

    /** The custom client factory of {@code type}, or null when its mod gave none. */
    @SuppressWarnings("unchecked")
    public static BiFunction<Object, Object, Object> factory(EntityType<?> type) {
        return TYPES.isEmpty() || type == null ? null : (BiFunction<Object, Object, Object>) TYPES.get(type);
    }
}
