package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Forge 1.18.2's registry entry names ({@code IForgeRegistryEntry}: {@code Block}, {@code Item}, ... extended {@code ForgeRegistryEntry} and carried
 * their own name; 1.19 removed it, the registry knows the name). Forward stage B maps {@code IForgeRegistryEntry} to {@code Object} (its erasure in every
 * descriptor) and turns {@code getRegistryName()}, {@code setRegistryName(...)} and {@code getRegistryType()} on any receiver into these helpers
 * (mc-calls.tsv). A name a mod set before registering is kept per object; otherwise the registry holding the object answers.
 */
public final class RegistryNames1182 {
    /** Names mods gave objects with {@code setRegistryName} (weak: an object that was never registered is not kept alive). */
    private static final Map<Object, ResourceLocation> NAMES = Collections.synchronizedMap(new WeakHashMap<>());

    /** The registry that last held an object of a class: the first one asked next time. */
    private static final ClassValue<Registry<?>[]> LAST = new ClassValue<>() {
        @Override
        protected Registry<?>[] computeValue(Class<?> type) {
            return new Registry<?>[1];
        }
    };

    /** A public {@code getRegistryName()} of the receiver's own class (a library class that still has one, a mod's own entry type), or null. */
    private static final ClassValue<Optional<Method>> OWN = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            try {
                Method m = type.getMethod("getRegistryName");
                if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != ResourceLocation.class) return Optional.empty();
                // the layer's own method of a former ForgeRegistryEntry subclass calls back here; an interface default never answered for an entry
                // on Forge 40 (the entry's inherited method won) and may ask another object of the mod, which asks the entry: neither is the class's own
                if (m.isSynthetic() || m.getDeclaringClass().isInterface()) return Optional.empty();
                return Optional.of(m);
            } catch (NoSuchMethodException | RuntimeException | LinkageError e) {
                // getMethod resolves every public method's signature: a block with a client-only method (a RenderType getter) cannot be
                // looked at on a dedicated server ("Attempted to load class ... for invalid dist"); it has no own getRegistryName for us then
                return Optional.empty();
            }
        }
    };

    private RegistryNames1182() {}

    /** {@code entry.delegate} (Forge 40's field of every registry entry): the entry's one delegate. */
    public static RegistryDelegate1182<?> delegate(Object entry) {
        return RegistryDelegate1182.Holder.of(entry);
    }

    /** {@code entry.getRegistryName()}. */
    public static ResourceLocation getRegistryName(Object entry) {
        if (entry == null) throw new NullPointerException("getRegistryName() on null");
        ResourceLocation set = NAMES.get(entry);
        if (set != null) return set;
        if (entry instanceof legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryEntry<?> own) return own.getRegistryName();
        if (entry instanceof legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry<?> registry) return registry.getRegistryName();
        Optional<Method> method = OWN.get(entry.getClass());
        if (method.isPresent()) {
            try {
                return (ResourceLocation) method.get().invoke(entry);
            } catch (ReflectiveOperationException | RuntimeException e) {
                // fall through to the registries
            }
        }
        return lookup(entry);
    }

    /** The name of {@code entry} in whichever registry holds it, or null (not registered yet, as Forge answered then). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static ResourceLocation lookup(Object entry) {
        Registry<?>[] last = LAST.get(entry.getClass());
        Registry hint = last[0];
        if (hint != null) {
            ResourceLocation id = hint.getKey(entry);
            if (id != null && hint.get(id) == entry) return id;
        }
        for (Registry registry : BuiltInRegistries.REGISTRY) {
            Optional<ResourceKey> key = registry.getResourceKey(entry);
            if (key.isPresent()) {
                last[0] = registry;
                return key.get().location();
            }
        }
        // data driven registries (biomes, enchantments): only while a world runs
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            for (var reg : server.registryAccess().registries().toList()) {
                Optional<ResourceKey> key = ((Registry) reg.value()).getResourceKey(entry);
                if (key.isPresent()) return key.get().location();
            }
        }
        return null;
    }

    /** {@code entry.setRegistryName(name)}: Forge's answer was the entry itself. */
    public static Object setRegistryName(Object entry, ResourceLocation name) {
        if (entry instanceof legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryEntry<?> own) return own.setRegistryName(name);
        NAMES.put(entry, name);
        return entry;
    }

    /** {@code entry.setRegistryName("name")} or {@code "modid:name"}: without a namespace the mod being loaded owns the name (Forge's checkPrefix). */
    public static Object setRegistryName(Object entry, String name) {
        return setRegistryName(entry, withPrefix(name));
    }

    /** {@code entry.setRegistryName("modid", "name")}. */
    public static Object setRegistryName(Object entry, String namespace, String path) {
        return setRegistryName(entry, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    /**
     * {@code entry.getRegistryType()}: the class the entry's registry was declared for ({@code Block} for every block: Forge's
     * {@code ForgeRegistryEntry<Block>}), which mods compare with {@code IForgeRegistry.getRegistrySuperType()} to pick a registry for an entry
     * (LibX's registration registers only entries whose type equals the event's registry type). The most specific 1.18.2 registry class the object
     * is an instance of; the object's own class when it belongs to none.
     */
    public static Class<?> getRegistryType(Object entry) {
        return registryTypeOf(entry.getClass());
    }

    static Class<?> registryTypeOf(Class<?> type) {
        return REGISTRY_TYPE.get(type);
    }

    private static final ClassValue<Class<?>> REGISTRY_TYPE = new ClassValue<>() {
        @Override
        protected Class<?> computeValue(Class<?> type) {
            Class<?> best = null;
            for (Class<?> candidate : org.kylepitcock.legacyconnector.v1_18_2.Registry1182.registryTypes()) {
                if (candidate.isAssignableFrom(type) && (best == null || best.isAssignableFrom(candidate))) best = candidate;
            }
            return best != null ? best : type;
        }
    };

    /** {@code ResourceKey.getRegistryName()}: the name of the registry the key belongs to ({@code registry()} since 1.19). */
    public static ResourceLocation keyRegistryName(ResourceKey<?> key) {
        return key.registry();
    }

    /** Forge's checkPrefix, for the {@code ForgeRegistryEntry} facade. */
    public static ResourceLocation withPrefixPublic(String name) {
        return withPrefix(name);
    }

    static ResourceLocation withPrefix(String name) {
        int colon = name.indexOf(':');
        if (colon >= 0) return ResourceLocation.parse(name);
        String namespace = ModLoadingContext.get().getActiveNamespace();
        return ResourceLocation.fromNamespaceAndPath(namespace == null ? "minecraft" : namespace, name);
    }
}
