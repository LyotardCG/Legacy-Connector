package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.RoundCompat;

/**
 * 1.16's {@code WorldSavedData}: built with its file name, filled by its own {@code load(CompoundTag)} after the storage made it from a supplier
 * ({@code computeIfAbsent(Supplier, String)}, {@code get(Supplier, String)}), and stored under its own name ({@code set(data)}). 1.17 builds it without a
 * name, from a loader function. The loader drops the name from the constructor and keeps it here (post hook {@link #named}); the storage calls make a
 * loader that calls the mod's {@code load}, and go through the 1.20.1 layer's helpers to 1.21.1's {@code SavedData.Factory}.
 */
public final class Saved1165 {
    private Saved1165() {}

    private static final Map<Object, String> NAMES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, Method> LOADS = new ConcurrentHashMap<>();

    /** After {@code super(name)}: the name the 1.16 data was built with. */
    public static void named(Object data, Object name) {
        if (name instanceof String s) NAMES.put(data, s);
    }

    public static <T extends SavedData> T computeIfAbsent(DimensionDataStorage storage, Supplier<T> factory, String name) {
        return MiscCompat.computeIfAbsent(storage, loader(factory), factory, name);
    }

    public static <T extends SavedData> T get(DimensionDataStorage storage, Supplier<T> factory, String name) {
        return RoundCompat.getSavedData(storage, loader(factory), name);
    }

    /** {@code set(data)}: stored under the name it was built with. */
    public static void set(DimensionDataStorage storage, SavedData data) {
        String name = NAMES.get(data);
        if (name == null) throw new IllegalStateException("Saved data without the name it was built with: " + data.getClass().getName());
        storage.set(name, data);
    }

    private static <T extends SavedData> Function<CompoundTag, T> loader(Supplier<T> factory) {
        return tag -> {
            T data = factory.get();
            load(data, tag);
            return data;
        };
    }

    /** The mod's {@code load(CompoundTag)} (1.16's abstract {@code WorldSavedData.load}; 1.21.1's {@code SavedData} has no such method). */
    private static void load(Object data, CompoundTag tag) {
        Method m = LOADS.computeIfAbsent(data.getClass(), c -> {
            for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                try {
                    Method found = k.getDeclaredMethod("load", CompoundTag.class);
                    found.setAccessible(true);
                    return found;
                } catch (NoSuchMethodException next) {
                    // a superclass declares it
                }
            }
            throw new IllegalStateException("Saved data class without load(CompoundTag): " + c.getName());
        });
        try {
            m.invoke(data, tag);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not load saved data " + data.getClass().getName(), e.getCause() != null ? e.getCause() : e);
        }
    }
}
