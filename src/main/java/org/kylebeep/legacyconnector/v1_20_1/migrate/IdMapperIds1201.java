package org.kylebeep.legacyconnector.v1_20_1.migrate;

import it.unimi.dsi.fastutil.objects.AbstractObject2IntMap;
import it.unimi.dsi.fastutil.objects.AbstractObjectSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterators;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import net.minecraft.core.IdMapper;

/** {@code IdMapper.tToId} as the {@code Object2IntMap} it was to 1.20.1: a live view of 1.21.1's map, which finds a value by reference. */
public final class IdMapperIds1201 extends AbstractObject2IntMap<Object> {
    private final transient Reference2IntMap<Object> ids;

    private IdMapperIds1201(Reference2IntMap<Object> ids) {
        this.ids = ids;
        defRetValue = ids.defaultReturnValue();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object2IntMap of(IdMapper mapper) {
        return new IdMapperIds1201(mapper.tToId);
    }

    @Override
    public int size() {
        return ids.size();
    }

    @Override
    public boolean containsKey(Object value) {
        return ids.containsKey(value);
    }

    @Override
    public int getInt(Object value) {
        return ids.getInt(value);
    }

    @Override
    public int put(Object value, int id) {
        return ids.put(value, id);
    }

    @Override
    public int removeInt(Object value) {
        return ids.removeInt(value);
    }

    @Override
    public void clear() {
        ids.clear();
    }

    @Override
    public void defaultReturnValue(int value) {
        super.defaultReturnValue(value);
        ids.defaultReturnValue(value);
    }

    @Override
    public ObjectSet<Object2IntMap.Entry<Object>> object2IntEntrySet() {
        return new AbstractObjectSet<>() {
            @Override
            public ObjectIterator<Object2IntMap.Entry<Object>> iterator() {
                var it = ids.reference2IntEntrySet().iterator();
                return ObjectIterators.asObjectIterator(new java.util.Iterator<Object2IntMap.Entry<Object>>() {
                    @Override
                    public boolean hasNext() {
                        return it.hasNext();
                    }

                    @Override
                    public Object2IntMap.Entry<Object> next() {
                        var e = it.next();
                        return new BasicEntry<>(e.getKey(), e.getIntValue());
                    }

                    @Override
                    public void remove() {
                        it.remove();
                    }
                });
            }

            @Override
            public int size() {
                return ids.size();
            }
        };
    }
}
