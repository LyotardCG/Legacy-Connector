package org.kylebeep.legacyconnector.v1_20_1.compat.cataclysm;

import legacyconnector.v1_20_1.net.minecraftforge.common.util.Lazy;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_20_1.net.minecraftforge.registries.tags.ITag;
import legacyconnector.v1_20_1.net.minecraftforge.registries.tags.ITagManager;
import net.minecraft.tags.TagKey;

/**
 * Stands in for {@code LazyTagLookup} of L_Ender's Cataclysm 3.31 for 1.20.1, which its 1.21.1 build dropped and add-ons keep their tags in: a tag of a Forge
 * registry, looked up on first use, with the same members.
 */
public record LazyTagLookup<T>(TagKey<T> key, Lazy<ITag<T>> lazyTag) {
    public static <T> LazyTagLookup<T> create(IForgeRegistry<T> registry, TagKey<T> key) {
        return new LazyTagLookup<>(key, Lazy.of(() -> manager(registry).getTag(key)));
    }

    public ITag<T> tag() {
        return lazyTag.get();
    }

    public boolean contains(T value) {
        return tag().contains(value);
    }

    public boolean isEmpty() {
        return tag().isEmpty();
    }

    public static <T> ITagManager<T> manager(IForgeRegistry<T> registry) {
        ITagManager<T> tags = registry.tags();
        if (tags == null) throw new IllegalStateException("Expected " + registry.getRegistryName() + " to have tags.");
        return tags;
    }
}
