package org.kylebeep.legacyconnector.core.pack;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * What a legacy furnace list holds, by content. A mod may replace the list by one that hands out copies (new input and result stacks on
 * every call): the stacks' identity then says "changed" on every check, which reloaded the data packs without end, and "removed" for
 * every recipe, which took the mods' smelting out of the furnace.
 */
public final class SmeltingContent {
    private SmeltingContent() {}

    /** One side of a recipe: the item (one object per item), its damage, count and tag. An input's count means nothing to a furnace: 1. */
    public record Side(Object item, int damage, int count, Object tag) {}

    public record Entry(Side input, Side result) {}

    /** A digest that depends on the entries only, not on their order. */
    public static long digest(Collection<Entry> entries) {
        long sum = entries.size();
        for (Entry e : entries) sum += mix(mix(e.input().hashCode()) + e.result().hashCode());
        return sum;
    }

    public static Set<Entry> set(Collection<Entry> entries) {
        return new HashSet<>(entries);
    }

    private static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
