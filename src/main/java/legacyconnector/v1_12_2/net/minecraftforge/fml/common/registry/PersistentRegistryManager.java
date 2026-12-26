package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryBuilder;

/**
 * Forge 1.9 and 1.10 created a mod's own registry here ({@code RegistryBuilder} exists since 1.10). The add callback is bridged from its 1.10 shape by the
 * loader; the clear and create callbacks are not called: no jar at hand shows their old shape, the known callers pass null.
 */
public final class PersistentRegistryManager {
    private PersistentRegistryManager() {}

    /** 1.8 and 1.9: the state of the registries as a world or a server sends it. The layer neither saves nor sends one; mods fill their own. */
    public static class GameDataSnapshot {
        public final java.util.Map<ResourceLocation, Entry> entries = new java.util.HashMap<>();

        /** One registry: name to number, substituted names, old name to new, blocked numbers, dummied names. */
        public static class Entry {
            public final java.util.Map<ResourceLocation, Integer> ids;
            public final java.util.Set<ResourceLocation> substitutions;
            public final java.util.Map<ResourceLocation, ResourceLocation> aliases;
            public final java.util.Set<Integer> blocked;
            public final java.util.Set<ResourceLocation> dummied;

            public Entry() {
                this(new java.util.HashMap<>(), new java.util.HashSet<>(), new java.util.HashMap<>(), new java.util.HashSet<>(), new java.util.HashSet<>());
            }

            public Entry(java.util.Map<ResourceLocation, Integer> ids, java.util.Set<ResourceLocation> substitutions, java.util.Map<ResourceLocation, ResourceLocation> aliases,
                    java.util.Set<Integer> blocked, java.util.Set<ResourceLocation> dummied) {
                this.ids = ids;
                this.substitutions = substitutions;
                this.aliases = aliases;
                this.blocked = blocked;
                this.dummied = dummied;
            }

            public Entry(FMLControlledNamespacedRegistry<?> registry) {
                this();
                registry.serializeIds(ids);
                registry.serializeSubstitutions(substitutions);
                registry.serializeAliases(aliases);
                registry.serializeBlockList(blocked);
                registry.serializeDummied(dummied);
            }
        }
    }

    /** The registries of 1.8 mods by the class of their objects: one class of a family could have one. */
    private static final java.util.Map<Class<?>, ResourceLocation> OBJECT_REGISTRIES = new java.util.LinkedHashMap<>();
    static {
        OBJECT_REGISTRIES.put(legacyconnector.v1_12_2.net.minecraft.block.Block.class, new ResourceLocation("minecraft:blocks"));
        OBJECT_REGISTRIES.put(legacyconnector.v1_12_2.net.minecraft.item.Item.class, new ResourceLocation("minecraft:items"));
        OBJECT_REGISTRIES.put(legacyconnector.v1_12_2.net.minecraft.potion.Potion.class, new ResourceLocation("minecraft:potions"));
    }

    /**
     * 1.8's form, for objects of any class: the highest id comes before the lowest, and nobody but the mod knows the registry. 1.8 saved the ids with the
     * world; here they are given anew each start, in the order the mod registers, so a mod that lets the registry choose them may see others in an old world.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static synchronized FMLControlledNamespacedRegistry createRegistry(ResourceLocation registryName, Class registryType, ResourceLocation defaultObjectKey,
            int maxId, int minId, boolean isDelegated, FMLControlledNamespacedRegistry.AddCallback addCallback) {
        for (var known : OBJECT_REGISTRIES.entrySet()) {
            if (!known.getKey().isAssignableFrom(registryType)) continue;
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2").error("Registry {} of {} not made: {} already holds {}", registryName, registryType.getName(),
                    known.getValue(), known.getKey().getName());
            throw new IllegalArgumentException("Duplicate registry parent type found - you can only have one registry for a particular super type");
        }
        OBJECT_REGISTRIES.put(registryType, registryName);
        return new ObjectRegistry189(registryType, defaultObjectKey, maxId, minId, addCallback);
    }

    /** 1.8's form without a callback. */
    @SuppressWarnings("rawtypes")
    public static FMLControlledNamespacedRegistry createRegistry(ResourceLocation registryName, Class registryType, ResourceLocation defaultObjectKey, int maxId, int minId,
            boolean isDelegated) {
        return createRegistry(registryName, registryType, defaultObjectKey, maxId, minId, isDelegated, null);
    }

    public static <I extends IForgeRegistryEntry<I>> FMLControlledNamespacedRegistry<I> createRegistry(ResourceLocation registryName, Class<I> registryType,
            ResourceLocation defaultObjectKey, int minId, int maxId, boolean persist, IForgeRegistry.AddCallback<I> addCallback, IForgeRegistry.ClearCallback<I> clearCallback,
            IForgeRegistry.CreateCallback<I> createCallback) {
        RegistryBuilder<I> builder = new RegistryBuilder<I>().setName(registryName).setType(registryType).setIDRange(minId, maxId);
        if (defaultObjectKey != null) builder.setDefaultKey(defaultObjectKey);
        if (addCallback != null) builder.add(addCallback);
        return new FMLControlledNamespacedRegistry<>(builder.create(), defaultObjectKey);
    }
}
