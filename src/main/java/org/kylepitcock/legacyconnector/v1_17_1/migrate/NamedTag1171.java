package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

/**
 * A 1.17 named tag over the host's {@link TagKey}: membership and values come from the registry's tag of that name on every call. Tags reload with
 * data packs, and 1.17 swapped a tag's contents in place, so a tag a mod keeps in a static field followed reloads too. Before tags are bound, or for a
 * registry that is not a built-in one, the tag is empty, as an unbound 1.17 tag was.
 */
public final class NamedTag1171<T> implements Tag1171.Named<T> {
    private final TagKey<T> key;

    public NamedTag1171(TagKey<T> key) {
        this.key = Objects.requireNonNull(key);
    }

    public static <T> NamedTag1171<T> of(ResourceKey<? extends Registry<T>> registry, ResourceLocation name) {
        return new NamedTag1171<>(TagKey.create(registry, name));
    }

    public TagKey<T> key() {
        return key;
    }

    @Override
    public ResourceLocation getName() {
        return key.location();
    }

    @SuppressWarnings("unchecked")
    Registry<T> registry() {
        return (Registry<T>) BuiltInRegistries.REGISTRY.get(key.registry().location());
    }

    @Override
    public boolean contains(T value) {
        Registry<T> r = registry();
        if (r == null || value == null) return false;
        try {
            return r.wrapAsHolder(value).is(key);
        } catch (RuntimeException e) {
            return false; // a value the registry does not hold
        }
    }

    @Override
    public List<T> getValues() {
        Registry<T> r = registry();
        if (r == null) return List.of();
        return r.getTag(key).map(set -> set.stream().map(Holder::value).toList()).orElse(List.of());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof NamedTag1171<?> t && t.key.equals(key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    public String toString() {
        return "NamedTag[" + key.registry().location() + " / " + key.location() + "]";
    }
}
