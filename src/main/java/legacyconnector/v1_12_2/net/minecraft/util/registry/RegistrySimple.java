package legacyconnector.v1_12_2.net.minecraft.util.registry;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class RegistrySimple<K, V> implements IRegistry<K, V> {
    protected final Map<K, V> registryObjects = createUnderlyingMap();

    /** Vanilla hook: GregTech and others override it or cast the map ({@link RegistryNamespaced} answers a BiMap). Insertion ordered. */
    protected Map<K, V> createUnderlyingMap() {
        return new LinkedHashMap<>();
    }

    @Override
    public V getObject(K name) {
        return registryObjects.get(name);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void putObject(K key, V value) {
        V kept = (V) mcc$adapt(value); // erased: a value of another legacy version reaches mcc$adapt, not a cast
        registryObjects.put(key, kept);
        mcc$kept(key, kept);
    }

    /** The value a registry of one value type keeps for one of another legacy version's (Dispensers1122); the value itself here. */
    protected Object mcc$adapt(Object value) {
        return value;
    }

    /** After {@link #putObject}: what the registry does with the value it kept; nothing here. */
    protected void mcc$kept(Object key, Object value) {}

    @Override
    public Set<K> getKeys() {
        return java.util.Collections.unmodifiableSet(registryObjects.keySet());
    }

    public boolean containsKey(K key) {
        return registryObjects.containsKey(key);
    }

    /** A random entry, or null for an empty registry (through {@link #iterator}, so registry views pick from their live entries). */
    public V getRandomObject(java.util.Random random) {
        java.util.List<V> values = new java.util.ArrayList<>();
        for (Iterator<V> it = iterator(); it.hasNext(); ) {
            V v = it.next();
            if (v != null) values.add(v);
        }
        return values.isEmpty() ? null : values.get(random.nextInt(values.size()));
    }

    @Override
    public Iterator<V> iterator() {
        return registryObjects.values().iterator();
    }
}
