package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Minecraft 1.17's {@code net.minecraft.tags.Tag}: a set of registry values. 1.18 replaced it by {@code TagKey} (a name the registry resolves), so
 * forward stage A2 renames the interface here ({@code forward/1.17.1/mc-classes.tsv}). The tags a mod gets from the game are {@link NamedTag1171}s,
 * read from the host registry's tag of the same name; a mod's own implementation (a fixed set, {@link #fromSet}) works as before.
 */
public interface Tag1171<T> {
    boolean contains(T value);

    List<T> getValues();

    default T getRandomElement(Random random) {
        List<T> values = getValues();
        return values.get(random.nextInt(values.size()));
    }

    /** 1.17's {@code Tag.fromSet}: a tag of exactly these values. */
    static <T> Tag1171<T> fromSet(Set<T> values) {
        List<T> list = List.copyOf(values);
        return new Tag1171<>() {
            @Override
            public boolean contains(T value) {
                return values.contains(value);
            }

            @Override
            public List<T> getValues() {
                return list;
            }
        };
    }

    /** 1.17's {@code Tag.Named} (and Forge 37's {@code Tags.IOptionalNamedTag}): a tag with its name. */
    interface Named<T> extends Tag1171<T> {
        ResourceLocation getName();
    }
}
