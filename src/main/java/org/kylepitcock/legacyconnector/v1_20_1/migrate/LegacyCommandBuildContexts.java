package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** The 1.21.1 methods of a mod's own {@code CommandBuildContext}, see {@link LegacyCommandBuildContext}. */
public final class LegacyCommandBuildContexts {
    private LegacyCommandBuildContexts() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional<HolderLookup.RegistryLookup<?>> lookup(Object self, ResourceKey key) {
        HolderLookup<?> lookup = ((LegacyCommandBuildContext) self).holderLookup(key);
        if (lookup == null) return Optional.empty();
        if (lookup instanceof HolderLookup.RegistryLookup<?> registry) return Optional.of(registry);
        HolderLookup.RegistryLookup<?> wrapped = new HolderLookup.RegistryLookup() {
            @Override public ResourceKey key() { return key; }
            @Override public com.mojang.serialization.Lifecycle registryLifecycle() { return com.mojang.serialization.Lifecycle.stable(); }
            @Override public Stream listElements() { return lookup.listElements(); }
            @Override public Stream listTags() { return lookup.listTags(); }
            @Override public Optional get(ResourceKey id) { return lookup.get(id); }
            @Override public Optional get(net.minecraft.tags.TagKey tag) { return lookup.get(tag); }
        };
        return Optional.of(wrapped);
    }

    public static Stream<ResourceKey<? extends Registry<?>>> listRegistries(Object self) {
        HolderLookup.Provider inner = wrapped(self);
        if (inner != null) return inner.listRegistries();
        return net.minecraft.core.registries.BuiltInRegistries.REGISTRY.registryKeySet().stream().map(k -> (ResourceKey<? extends Registry<?>>) (ResourceKey) k);
    }

    /** The provider a wrapper class holds (an anonymous class's captured {@code val$...} field, a delegate field), or null. */
    private static HolderLookup.Provider wrapped(Object self) {
        for (Class<?> c = self.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !HolderLookup.Provider.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(self);
                    if (v != null && v != self) return (HolderLookup.Provider) v;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                }
            }
        }
        return null;
    }
}
