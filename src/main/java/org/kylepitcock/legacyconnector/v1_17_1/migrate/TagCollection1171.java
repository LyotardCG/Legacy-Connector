package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Minecraft 1.17's {@code TagCollection}: the tags of one registry by name. 1.18 dropped it (a registry holds its own tags); the stand-in answers from
 * the host registry ({@link #of(ResourceKey)}) or from a fixed map ({@link #of(Map)}, the 1.17 factory).
 */
public interface TagCollection1171<T> {
    Map<ResourceLocation, Tag1171<T>> getAllTags();

    default Tag1171<T> getTag(ResourceLocation name) {
        return getAllTags().get(name);
    }

    default Tag1171<T> getTagOrEmpty(ResourceLocation name) {
        Tag1171<T> t = getTag(name);
        return t != null ? t : Tag1171.fromSet(java.util.Set.of());
    }

    default boolean hasTag(ResourceLocation name) {
        return getAllTags().containsKey(name);
    }

    default ResourceLocation getId(Tag1171<T> tag) {
        if (tag instanceof Tag1171.Named<T> n) return n.getName();
        for (var e : getAllTags().entrySet()) if (e.getValue().equals(tag)) return e.getKey();
        return null;
    }

    default ResourceLocation getId(Tag1171.Named<T> tag) {
        return tag.getName();
    }

    default Collection<ResourceLocation> getAvailableTags() {
        return getAllTags().keySet();
    }

    default Collection<ResourceLocation> getMatchingTags(T value) {
        List<ResourceLocation> out = new java.util.ArrayList<>();
        for (var e : getAllTags().entrySet()) if (e.getValue().contains(value)) out.add(e.getKey());
        return out;
    }

    static <T> TagCollection1171<T> empty() {
        return of(Map.of());
    }

    static <T> TagCollection1171<T> of(Map<ResourceLocation, Tag1171<T>> tags) {
        Map<ResourceLocation, Tag1171<T>> copy = Map.copyOf(tags);
        return () -> copy;
    }

    /** The tags of a host registry (read each time: they reload with data packs). */
    static <T> TagCollection1171<T> of(ResourceKey<? extends Registry<T>> registry) {
        return () -> {
            Map<ResourceLocation, Tag1171<T>> out = new LinkedHashMap<>();
            @SuppressWarnings("unchecked")
            Registry<T> r = (Registry<T>) net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(registry.location());
            if (r != null) r.getTagNames().forEach(k -> out.put(k.location(), new NamedTag1171<>(k)));
            return out;
        };
    }
}
