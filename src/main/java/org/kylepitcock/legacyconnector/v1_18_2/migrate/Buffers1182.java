package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import net.minecraft.network.FriendlyByteBuf;

/**
 * {@code FriendlyByteBuf}'s collection helpers as 1.17/1.18 typed them: the element writers were {@code BiConsumer<FriendlyByteBuf, T>} and
 * the readers {@code Function<FriendlyByteBuf, T>}; 1.19 gave them their own {@code Writer}/{@code Reader} interfaces and 1.20.5 the
 * codec ones. The wire format is the same (a var-int count, then the elements), so each call delegates with the mod's lambda adapted.
 * Rows: {@code forward/1.18.2/mc-calls.tsv}.
 */
public final class Buffers1182 {
    private Buffers1182() {}

    public static <T> void writeCollection(FriendlyByteBuf buf, Collection<T> values, BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeCollection(values, writer::accept);
    }

    public static <T, C extends Collection<T>> C readCollection(FriendlyByteBuf buf, IntFunction<C> factory, Function<FriendlyByteBuf, T> reader) {
        return buf.readCollection(factory, reader::apply);
    }

    public static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
        return buf.readList(reader::apply);
    }

    public static <K, V> void writeMap(FriendlyByteBuf buf, Map<K, V> map, BiConsumer<FriendlyByteBuf, K> keys, BiConsumer<FriendlyByteBuf, V> values) {
        buf.writeMap(map, keys::accept, values::accept);
    }

    public static <K, V> Map<K, V> readMap(FriendlyByteBuf buf, Function<FriendlyByteBuf, K> keys, Function<FriendlyByteBuf, V> values) {
        return buf.readMap(keys::apply, values::apply);
    }

    public static <K, V, M extends Map<K, V>> M readMap(FriendlyByteBuf buf, IntFunction<M> factory, Function<FriendlyByteBuf, K> keys,
            Function<FriendlyByteBuf, V> values) {
        return buf.readMap(factory, keys::apply, values::apply);
    }

    public static <T> void writeOptional(FriendlyByteBuf buf, Optional<T> value, BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeOptional(value, writer::accept);
    }

    public static <T> Optional<T> readOptional(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
        return buf.readOptional(reader::apply);
    }
}
