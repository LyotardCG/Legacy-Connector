package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Minecraft 1.15.2's {@code DimensionType} (forward stage A0, {@code forward/1.15.2/mc-classes.tsv} renames the class to this one). In 1.15 a dimension
 * type was the identity of a dimension: an object per world with a numeric id ({@code OVERWORLD} 0, {@code NETHER} -1, {@code THE_END} 1), compared with
 * {@code ==}, handed to {@code MinecraftServer.getLevel(type)}. 1.16 split it into the data-driven {@code DimensionType} (sky light, ceiling, ...) and the
 * level key {@code ResourceKey<Level>}; this class is the level key with the 1.15 face. One instance per key ({@link #of}), so {@code ==} still works.
 * Numeric ids of mod dimensions are handed out in the order the keys are first seen (they were never stable across worlds in 1.15 either).
 */
public class LegacyDimensionType1152 {
    private static final Map<ResourceKey<Level>, LegacyDimensionType1152> BY_KEY = new ConcurrentHashMap<>();
    private static final Map<Integer, LegacyDimensionType1152> BY_ID = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_ID = new AtomicInteger(2);

    // vanilla's own keys by name (ResourceKey.create answers one object per name), so this class's initialiser does not load Level (HelperStaticInitTest)
    public static final LegacyDimensionType1152 OVERWORLD = register(vanilla("overworld"), 0, "");
    public static final LegacyDimensionType1152 NETHER = register(vanilla("the_nether"), -1, "_nether");
    public static final LegacyDimensionType1152 THE_END = register(vanilla("the_end"), 1, "_end");

    private final ResourceKey<Level> key;
    private final int id;
    private final String fileSuffix;

    protected LegacyDimensionType1152(ResourceKey<Level> key, int id, String fileSuffix) {
        this.key = key;
        this.id = id;
        this.fileSuffix = fileSuffix;
    }

    private static ResourceKey<Level> vanilla(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.withDefaultNamespace(name));
    }

    private static LegacyDimensionType1152 register(ResourceKey<Level> key, int id, String suffix) {
        LegacyDimensionType1152 t = new LegacyDimensionType1152(key, id, suffix);
        BY_KEY.put(key, t);
        BY_ID.put(id, t);
        return t;
    }

    /** The 1.15 dimension type of a level key (one object per key). */
    public static LegacyDimensionType1152 of(ResourceKey<Level> key) {
        if (key == null) return null;
        LegacyDimensionType1152 t = BY_KEY.get(key);
        if (t != null) return t;
        synchronized (BY_KEY) {
            t = BY_KEY.get(key);
            if (t == null) t = register(key, NEXT_ID.getAndIncrement(), "_" + key.location().getPath());
            return t;
        }
    }

    /** The dimension type of a level (null for null). */
    public static LegacyDimensionType1152 of(Level level) {
        return level == null ? null : of(level.dimension());
    }

    /** The level key this type stands for (helpers of this package hand it to the 1.21.1 API). */
    public ResourceKey<Level> key() {
        return key;
    }

    public int getId() {
        return id;
    }

    public String getFileSuffix() {
        return fileSuffix;
    }

    /** 1.15: the folder of the dimension under the world folder ({@code DIM-1}, {@code DIM1}, a mod's folder). */
    public File getStorageFolder(File world) {
        return net.minecraft.world.level.dimension.DimensionType.getStorageFolder(key, world.toPath()).toFile();
    }

    /** 1.15's sky light flag: the level's dimension type when the level exists, else what the three vanilla dimensions had. */
    public boolean hasSkyLight() {
        ServerLevel l = level();
        if (l != null) return l.dimensionType().hasSkyLight();
        return this != NETHER && this != THE_END;
    }

    /** Forge 1.15: the registry name of the type (the dimension's id). */
    public ResourceLocation getRegistryName() {
        return key.location();
    }

    /** Forge 1.15: true for the three vanilla dimensions. */
    public boolean isVanilla() {
        return this == OVERWORLD || this == NETHER || this == THE_END;
    }

    /** Forge 1.15: the {@code ModDimension} of a mod type; 1.21.1 dimensions are data, there is none. */
    public Object getModType() {
        return null;
    }

    /** The server level of this type, or null without a running server or when the server has no such level. */
    public ServerLevel level() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getLevel(key);
    }

    public static LegacyDimensionType1152 getById(int id) {
        LegacyDimensionType1152 t = BY_ID.get(id);
        if (t != null) return t;
        // a mod id asked before the level was seen: look at the server's levels (they get ids in their order)
        for (LegacyDimensionType1152 each : getAllTypes()) if (each.id == id) return each;
        return null;
    }

    /** 1.15: the registered type of that name, or null. Vanilla's three answer always; another one when the server has the level. */
    public static LegacyDimensionType1152 getByName(ResourceLocation name) {
        if (name == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, name);
        LegacyDimensionType1152 t = BY_KEY.get(key);
        if (t != null) return t;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getLevel(key) != null) return of(key);
        return null;
    }

    public static ResourceLocation getName(LegacyDimensionType1152 type) {
        return type == null ? null : type.key.location();
    }

    /** 1.15: every registered type (here: the server's levels, or the vanilla three without a server). */
    public static Iterable<LegacyDimensionType1152> getAllTypes() {
        List<LegacyDimensionType1152> out = new ArrayList<>();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return List.of(OVERWORLD, NETHER, THE_END);
        for (ServerLevel l : server.getAllLevels()) out.add(of(l.dimension()));
        return out;
    }

    @Override
    public String toString() {
        return key.location().toString();
    }
}
