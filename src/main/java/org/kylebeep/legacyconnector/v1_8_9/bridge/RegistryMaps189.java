package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced;

/** The name maps 1.8 kept beside its numbered arrays (enchantments, potions), now read from the registry. */
public final class RegistryMaps189 {
    private RegistryMaps189() {}

    /** A live, read-only map of a registry. 1.8 filled its map from the constructors; an entry a mod put itself would have no number, so none is taken. */
    public static <V> Map<ResourceLocation, V> byName(RegistryNamespaced<ResourceLocation, V> registry) {
        return new AbstractMap<>() {
            @Override
            public Set<Entry<ResourceLocation, V>> entrySet() {
                Map<ResourceLocation, V> now = new LinkedHashMap<>();
                for (ResourceLocation key : registry.getKeys()) now.put(key, registry.getObject(key));
                return java.util.Collections.unmodifiableMap(now).entrySet();
            }

            @Override
            public V get(Object key) {
                return containsKey(key) ? registry.getObject((ResourceLocation) key) : null;
            }

            @Override
            public boolean containsKey(Object key) {
                return key instanceof ResourceLocation name && registry.containsKey(name);
            }
        };
    }
}
