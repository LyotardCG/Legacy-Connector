package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;

/**
 * Entries a 1.20.1 mod registered with a {@code DeferredRegister} into a registry that is data-driven in 1.21.1 (banner patterns...). Those registries
 * had built-in entries in 1.20.1, so a mod read its holder while it loaded and wrapped the value in {@code Holder.direct(...)}; 1.21.1 has no registry to
 * bind to then, and a direct holder has no key. The mod's own value stands in until a world exists, and it is remembered here with its key, so code
 * that needs the id of such a direct holder (a banner pattern written into NBT) still finds it.
 */
public final class DataEntryKeys1201 {
    private static final Map<Object, ResourceKey<?>> KEYS = Collections.synchronizedMap(new IdentityHashMap<>());

    private DataEntryKeys1201() {}

    public static void remember(Object value, ResourceKey<?> key) {
        if (value != null && key != null) KEYS.putIfAbsent(value, key);
    }

    @SuppressWarnings("unchecked")
    public static <T> Optional<ResourceKey<T>> keyOf(Object value) {
        return Optional.ofNullable((ResourceKey<T>) KEYS.get(value));
    }
}
