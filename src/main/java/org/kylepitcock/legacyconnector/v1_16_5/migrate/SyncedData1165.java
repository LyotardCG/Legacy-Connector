package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MigrateContext;

/**
 * 1.16's list form of entity data ({@code SynchedEntityData.getAll / pack / unpack}, {@code DataItem.copy}, {@code clearDirty}): 1.19.3 sends
 * {@code DataValue}s instead of {@code DataItem}s. The lists hold 1.21.1 {@code DataItem}s (their accessor and value read as in 1.16), a mod's
 * {@code assignValues(list)} turns them into the values 1.21.1 assigns, and the wire format is 1.16's (id byte, serializer id, value, 255 at the end),
 * which is also 1.21.1's {@code DataValue} layout. Stage A1 rows in {@code forward/1.16.5/mc-calls.tsv}, "entity data lists (round 10, fork B)".
 */
public final class SyncedData1165 {
    private SyncedData1165() {}

    private static final int EOF_MARKER = 255;

    /** {@code getAll()}: a copy of every item, null when the data has none (as 1.16). */
    public static List<SynchedEntityData.DataItem<?>> getAll(SynchedEntityData data) {
        if (data.itemsById.length == 0) return null;
        List<SynchedEntityData.DataItem<?>> out = new ArrayList<>(data.itemsById.length);
        for (SynchedEntityData.DataItem<?> item : data.itemsById) out.add(copy(item));
        return out;
    }

    /** {@code DataItem.copy()}: the same accessor with a copy of the value (the serializer's copy, as 1.16). */
    public static <T> SynchedEntityData.DataItem<T> copy(SynchedEntityData.DataItem<T> item) {
        EntityDataAccessor<T> accessor = item.getAccessor();
        return new SynchedEntityData.DataItem<>(accessor, accessor.serializer().copy(item.getValue()));
    }

    /** {@code clearDirty()}: every item marked clean (1.21.1 clears the flags as it packs them). */
    public static void clearDirty(SynchedEntityData data) {
        data.packDirty();
    }

    /** {@code pack(items, buffer)}: each item's value, then the end marker; a null list writes only the marker. */
    public static void pack(List<?> items, FriendlyByteBuf buffer) {
        if (items != null) {
            RegistryFriendlyByteBuf out = registryBuffer(buffer);
            for (Object o : items) value(o).write(out);
        }
        buffer.writeByte(EOF_MARKER);
    }

    /** {@code unpack(buffer)}: the items up to the end marker, null when there are none (as 1.16). */
    public static List<SynchedEntityData.DataItem<?>> unpack(FriendlyByteBuf buffer) {
        RegistryFriendlyByteBuf in = registryBuffer(buffer);
        List<SynchedEntityData.DataItem<?>> out = null;
        int id;
        while ((id = buffer.readUnsignedByte()) != EOF_MARKER) {
            if (out == null) out = new ArrayList<>();
            out.add(item(SynchedEntityData.DataValue.read(in, id)));
        }
        return out;
    }

    /** {@code assignValues(items)} called by a 1.16 mod: its items (or values) as the values 1.21.1 assigns. */
    public static void assignValues(SynchedEntityData data, List<?> items) {
        if (items == null) return;
        List<SynchedEntityData.DataValue<?>> values = new ArrayList<>(items.size());
        for (Object o : items) values.add(value(o));
        data.assignValues(values);
    }

    private static SynchedEntityData.DataValue<?> value(Object o) {
        if (o instanceof SynchedEntityData.DataValue<?> v) return v;
        if (o instanceof SynchedEntityData.DataItem<?> item) return item.value();
        throw new IllegalArgumentException("Not an entity data item: " + o);
    }

    private static <T> SynchedEntityData.DataItem<T> item(SynchedEntityData.DataValue<T> value) {
        return new SynchedEntityData.DataItem<>(value.serializer().createAccessor(value.id()), value.value());
    }

    private static RegistryFriendlyByteBuf registryBuffer(FriendlyByteBuf buffer) {
        return buffer instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buffer, MigrateContext.registries());
    }
}
