package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Function;

/**
 * A live view of a game set whose element type changed: legacy code adds, removes, asks for and iterates the old elements ({@code O}), the game's set
 * keeps the new ones ({@code N}). {@code toNew} takes whatever the caller passes and answers null for a value that has no counterpart: such a value is
 * never in the set and is not added (the game would meet a null).
 */
final class ConvertedSet1165<O, N> extends AbstractSet<O> {
    private final Set<N> real;
    private final Function<Object, N> toNew;
    private final Function<N, O> toOld;

    ConvertedSet1165(Set<N> real, Function<Object, N> toNew, Function<N, O> toOld) {
        this.real = real;
        this.toNew = toNew;
        this.toOld = toOld;
    }

    /** Puts {@code values} (old or new elements, or a view of the same set) in place of what the game's set holds. */
    static <N> void replace(Set<N> real, Iterable<?> values, Function<Object, N> toNew) {
        java.util.List<N> converted = new java.util.ArrayList<>();
        if (values != null) for (Object value : values) {
            N n = toNew.apply(value);
            if (n != null) converted.add(n);
        }
        real.clear();
        real.addAll(converted);
    }

    @Override
    public boolean add(O value) {
        N n = toNew.apply(value);
        return n != null && real.add(n);
    }

    @Override
    public boolean remove(Object value) {
        N n = toNew.apply(value);
        return n != null && real.remove(n);
    }

    @Override
    public boolean contains(Object value) {
        N n = toNew.apply(value);
        return n != null && real.contains(n);
    }

    @Override
    public Iterator<O> iterator() {
        Iterator<N> it = real.iterator();
        return new Iterator<>() {
            @Override
            public boolean hasNext() {
                return it.hasNext();
            }

            @Override
            public O next() {
                return toOld.apply(it.next());
            }

            @Override
            public void remove() {
                it.remove();
            }
        };
    }

    @Override
    public int size() {
        return real.size();
    }

    @Override
    public void clear() {
        real.clear();
    }
}
