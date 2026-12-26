package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * A registry a 1.8 mod made for objects of its own class, which are no registry entries: name, number and object
 * ({@link PersistentRegistryManager#createRegistry(ResourceLocation, Class, ResourceLocation, int, int, boolean, FMLControlledNamespacedRegistry.AddCallback)}).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
final class ObjectRegistry189 extends FMLControlledNamespacedRegistry {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2");

    private final Class type;
    private final ResourceLocation defaultKey;
    private final int maxId;
    private final int minId;
    private final AddCallback callback;
    private final Map<ResourceLocation, Object> byName = new LinkedHashMap<>();
    private final Map<Object, ResourceLocation> names = new IdentityHashMap<>();
    private final Map<Object, Integer> ids = new IdentityHashMap<>();
    private final TreeMap<Integer, Object> byId = new TreeMap<>();
    private Object defaultObject;

    ObjectRegistry189(Class type, ResourceLocation defaultKey, int maxId, int minId, AddCallback callback) {
        super(null);
        this.type = type;
        this.defaultKey = defaultKey;
        this.maxId = maxId;
        this.minId = minId;
        this.callback = callback;
    }

    /** The wished id when it is free, else (or for a negative one) the next free one from the lowest. */
    @Override
    public synchronized void register(int wished, ResourceLocation name, Object value) {
        if (name == null) throw new NullPointerException("Can't use a null-name for the registry, object " + value + ".");
        if (value == null) throw new NullPointerException("Can't add null-object to the registry, name " + name + ".");
        if (name.equals(defaultKey) && defaultObject == null) defaultObject = value;
        int id = wished;
        if (id < 0 || byId.containsKey(id)) {
            id = minId;
            while (byId.containsKey(id)) id++;
        }
        if (id > maxId) throw new RuntimeException("Invalid id " + id + " - maximum id range exceeded.");
        Object known = byName.get(name);
        if (known == value) {
            LOG.warn("The object {} has been registered twice for the same name {}.", value, name);
            return;
        }
        if (known != null) throw new IllegalArgumentException("The name " + name + " has been registered twice, for " + known + " and " + value + ".");
        if (ids.containsKey(value)) {
            throw new IllegalArgumentException("The object " + value + " has been registered twice, using the names " + names.get(value) + " and " + name + ".");
        }
        if (!type.isInstance(value)) throw new IllegalArgumentException("The object to be added to the registry is not of the right type: " + value.getClass().getName());
        byName.put(name, value);
        names.put(value, name);
        ids.put(value, id);
        byId.put(id, value);
        if (callback != null) callback.onAdd(value, id);
    }

    private Object orDefault(Object value) {
        return value == null ? defaultObject : value;
    }

    @Override
    public synchronized Object getDefaultValue() {
        return defaultObject;
    }

    @Override
    public Object getObjectById(int id) {
        return orDefault(byId.get(id));
    }

    @Override
    public int getIDForObject(Object value) {
        return ids.getOrDefault(value, -1);
    }

    @Override
    public ResourceLocation getNameForObject(Object value) {
        return names.get(value);
    }

    @Override
    public Object getObject(Object name) {
        return orDefault(byName.get(name instanceof String s ? new ResourceLocation(s) : name));
    }

    @Override
    public boolean containsKey(Object name) {
        return byName.containsKey(name instanceof String s ? new ResourceLocation(s) : name);
    }

    @Override
    public boolean containsKey(ResourceLocation name) {
        return byName.containsKey(name);
    }

    /** The typed lookup of later versions: these objects are no registry entries, so it only finds those that are. */
    @Override
    public IForgeRegistryEntry getObject(ResourceLocation name) {
        return getObject((Object) name) instanceof IForgeRegistryEntry entry ? entry : null;
    }

    @Override
    public IForgeRegistryEntry getValue(ResourceLocation name) {
        return getObject(name);
    }

    @Override
    public int getId(ResourceLocation name) {
        return getIDForObject(byName.get(name));
    }

    @Override
    public Object getRaw(int id) {
        return byId.get(id);
    }

    /** In the order of the ids. */
    @Override
    public Iterator iterator() {
        return new ArrayList<>(byId.values()).iterator();
    }

    @Override
    public List getValues() {
        return new ArrayList<>(byId.values());
    }

    @Override
    public Set getKeys() {
        return new LinkedHashSet<>(byName.keySet());
    }

    @Override
    public Set getEntries() {
        Set<Map.Entry> out = new LinkedHashSet<>();
        byName.forEach((name, value) -> out.add(new AbstractMap.SimpleImmutableEntry(name, value)));
        return out;
    }

    @Override
    public Class getRegistrySuperType() {
        return type;
    }
}
