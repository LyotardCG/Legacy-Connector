package legacyconnector.v1_12_2.net.minecraft.util.registry;

import java.util.IdentityHashMap;
import java.util.Map;

/** A registry that also numbers its entries: the next free id in registration order, or the id given to {@link #register}. */
public class RegistryNamespaced<K, V> extends RegistrySimple<K, V> {
    protected final legacyconnector.v1_12_2.net.minecraft.util.IntIdentityHashBiMap<V> underlyingIntegerMap = new legacyconnector.v1_12_2.net.minecraft.util.IntIdentityHashBiMap<>(256);
    protected final Map<V, K> inverseObjectRegistry = new IdentityHashMap<>();
    /** No id from here on was given by {@link #register}. */
    private int mcc$nextId;

    @Override
    protected Map<K, V> createUnderlyingMap() {
        return com.google.common.collect.HashBiMap.create();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static RegistryNamespaced mcc$synthDefault(String key) {
        return RegistryNamespacedDefaultedByKey.mcc$synthDefault(key);
    }

    /** Registers the object under the key with that numeric id. */
    public synchronized void register(int id, K key, V value) {
        underlyingIntegerMap.put(value, id);
        mcc$nextId = Math.max(mcc$nextId, id + 1);
        mcc$put(key, value);
        inverseObjectRegistry.put(value, key);
    }

    /** One value under two keys threw nowhere before the map became a BiMap: the newest key wins instead of failing. */
    private void mcc$put(K key, V value) {
        if (registryObjects instanceof com.google.common.collect.BiMap<K, V> bi) bi.forcePut(key, value);
        else registryObjects.put(key, value);
    }

    @Override
    public synchronized void putObject(K key, V value) {
        if (!registryObjects.containsKey(key)) {
            while (underlyingIntegerMap.get(mcc$nextId) != null) mcc$nextId++; // an id a mod put into the map itself
            register(mcc$nextId, key, value);
            return;
        }
        mcc$put(key, value);
        inverseObjectRegistry.put(value, key);
    }

    public synchronized K getNameForObject(V value) {
        return inverseObjectRegistry.get(value);
    }

    public synchronized int getIDForObject(V value) {
        return underlyingIntegerMap.getId(value);
    }

    public synchronized V getObjectById(int id) {
        return underlyingIntegerMap.get(id);
    }
}
