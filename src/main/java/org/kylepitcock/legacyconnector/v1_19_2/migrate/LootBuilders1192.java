package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.google.common.collect.ImmutableList;
import java.lang.reflect.Field;
import java.util.AbstractList;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootPool;

/**
 * Loot builders of 1.18.2 / 1.19.2 jars (forward stage C). {@code LootPool.Builder} kept its entries, conditions and functions in plain lists, which a
 * subclass added to directly (a library's pool builder filling {@code entries}); since 1.20 they are {@code ImmutableList.Builder}s. A read of such a
 * field gives a list whose {@code add} goes to the builder and whose reads see what the builder holds so far.
 */
public final class LootBuilders1192 {
    private LootBuilders1192() {}

    /** {@code LootPool.Builder.entries} read as a list. */
    public static List<Object> entries(LootPool.Builder builder) {
        return view(builder, "entries");
    }

    /** {@code LootPool.Builder.conditions} read as a list. */
    public static List<Object> conditions(LootPool.Builder builder) {
        return view(builder, "conditions");
    }

    /** {@code LootPool.Builder.functions} read as a list. */
    public static List<Object> functions(LootPool.Builder builder) {
        return view(builder, "functions");
    }

    @SuppressWarnings("unchecked")
    private static List<Object> view(LootPool.Builder builder, String name) {
        ImmutableList.Builder<Object> target;
        try {
            Field f = LootPool.Builder.class.getDeclaredField(name);
            f.setAccessible(true);
            target = (ImmutableList.Builder<Object>) f.get(builder);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("LootPool.Builder." + name, e);
        }
        return new AbstractList<>() {
            @Override
            public boolean add(Object o) {
                target.add(o);
                return true;
            }

            @Override
            public Object get(int index) {
                return target.build().get(index);
            }

            @Override
            public int size() {
                return target.build().size();
            }
        };
    }
}
