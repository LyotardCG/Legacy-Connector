package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import it.unimi.dsi.fastutil.objects.AbstractObject2IntMap;
import it.unimi.dsi.fastutil.objects.AbstractObjectSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.MappedRegistry;
import org.kylepitcock.legacyconnector.mixin.MappedRegistryToIdAccess1201;

/**
 * 1.20.1's {@code MappedRegistry} internals that a mod reads or edits directly (after widening them with an access transformer), in their 1.21.1 shape:
 * a library that takes a data-driven entry out of a registry again removes it from each of the registry's maps itself.
 */
public final class RegistryInternals1201 {
    private RegistryInternals1201() {}

    /**
     * 1.20.1's {@code holdersInOrder}: a cached, id-ordered copy of the holders, null until first asked for (code that removes an entry rebuilds or skips
     * it). 1.21.1 keeps no such copy, the holders stream from {@code byId}: there is nothing to keep in step, so the cache reads as not built.
     */
    public static List<?> holdersInOrder(MappedRegistry<?> registry) {
        return null;
    }

    /** A write of {@code holdersInOrder}: 1.21.1 has no such cache, so there is nothing to store. */
    public static void setHoldersInOrder(MappedRegistry<?> registry, List<?> holders) {}

    /**
     * 1.20.1's {@code toId}, an {@code Object2IntMap} with identity keys; 1.21.1's is a {@code Reference2IntMap} (identity keys too) of the same contents.
     * A live view: reads and edits go to the registry's own map.
     */
    @SuppressWarnings("unchecked")
    public static <T> Object2IntMap<T> toId(MappedRegistry<T> registry) {
        return new View<>((Reference2IntMap<T>) (Reference2IntMap<?>) ((MappedRegistryToIdAccess1201) registry).legacyconnector$toId());
    }

    /** An {@code Object2IntMap} over a {@code Reference2IntMap}. */
    static final class View<T> extends AbstractObject2IntMap<T> {
        private final Reference2IntMap<T> d;

        View(Reference2IntMap<T> d) {
            this.d = d;
        }

        @Override public int size() { return d.size(); }
        @Override public int getInt(Object key) { return d.getInt(key); }
        @Override public boolean containsKey(Object key) { return d.containsKey(key); }
        @Override public int put(T key, int value) { return d.put(key, value); }
        @Override public int removeInt(Object key) { return d.removeInt(key); }
        @Override public void clear() { d.clear(); }
        @Override public int defaultReturnValue() { return d.defaultReturnValue(); }
        @Override public void defaultReturnValue(int rv) { d.defaultReturnValue(rv); }

        @Override
        public ObjectSet<Object2IntMap.Entry<T>> object2IntEntrySet() {
            return new AbstractObjectSet<>() {
                @Override public int size() { return d.size(); }

                @Override
                public ObjectIterator<Object2IntMap.Entry<T>> iterator() {
                    Iterator<Reference2IntMap.Entry<T>> it = d.reference2IntEntrySet().iterator();
                    return new ObjectIterator<>() {
                        @Override public boolean hasNext() { return it.hasNext(); }
                        @Override public void remove() { it.remove(); }

                        @Override
                        public Object2IntMap.Entry<T> next() {
                            Reference2IntMap.Entry<T> e = it.next();
                            return new Object2IntMap.Entry<>() {
                                @Override public T getKey() { return e.getKey(); }
                                @Override public int getIntValue() { return e.getIntValue(); }
                                @Override public int setValue(int value) { return e.setValue(value); }
                            };
                        }
                    };
                }
            };
        }
    }
}
