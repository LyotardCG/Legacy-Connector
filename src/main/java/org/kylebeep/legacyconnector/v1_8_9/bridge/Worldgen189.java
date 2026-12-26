package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_12_2.net.minecraft.util.IProgressUpdate;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.IChunkProvider;
import legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorSettings;
import legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkProviderServer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkProvider189;
import legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGenerator;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.GenLayer;
import legacyconnector.v1_12_2.net.minecraft.world.storage.WorldInfo;
import legacyconnector.v1_12_2.net.minecraftforge.common.DimensionManager;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.ChunkGeneratorEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.PopulateChunkEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/**
 * World generation of a 1.8 mod on the 1.12.2 shim (targets of the rows in {@code forward/1.8.9/}).
 *
 * <p>1.8 had one interface, {@code IChunkProvider}, for the chunks of a world and for a generator; 1.9 made the generator {@code IChunkGenerator}. The
 * mods' own classes are both ({@link IChunkProvider189}); vanilla's generators are only the second here, yet a 1.8 mod holds them in variables of the
 * first type (the JVM does not check interface types until a call). So every 1.8 call on an {@code IChunkProvider} comes here and is made on what the
 * object is. For the same reason values typed {@code IChunkProvider} by the mod are passed as {@code Object}.</p>
 */
public final class Worldgen189 {
    private Worldgen189() {}

    // ------------------------------------------------------------------ calls on an IChunkProvider

    public static Chunk provideChunk(Object provider, int x, int z) {
        return provider instanceof IChunkProvider p ? p.provideChunk(x, z) : ((IChunkGenerator) provider).generateChunk(x, z);
    }

    public static Chunk provideChunkAt(Object provider, BlockPos pos) {
        return provider instanceof IChunkProvider189 p ? p.provideChunk(pos) : provideChunk(provider, pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean chunkExists(Object provider, int x, int z) {
        if (provider instanceof IChunkProvider189 p) return p.chunkExists(x, z);
        if (provider instanceof ChunkProviderServer p) return p.chunkExists(x, z);
        return !(provider instanceof IChunkProvider p) || p.getLoadedChunk(x, z) != null; // vanilla's generators answered true
    }

    /** {@code provider.populate(worldProvider, x, z)}; the world's own provider decorates by itself here. */
    public static void populate(Object provider, Object worldProvider, int x, int z) {
        if (provider instanceof IChunkProvider189 p) p.populate(providerFor(p, worldProvider), x, z);
        else if (provider instanceof IChunkGenerator g) g.populate(x, z);
    }

    public static boolean populateChunk(Object provider, Object worldProvider, Chunk chunk, int x, int z) {
        if (provider instanceof IChunkProvider189 p) return p.populateChunk(providerFor(p, worldProvider), chunk, x, z);
        return provider instanceof IChunkGenerator g && g.generateStructures(chunk, x, z);
    }

    public static boolean saveChunks(Object provider, boolean all, IProgressUpdate progress) {
        if (provider instanceof IChunkProvider189 p) return p.saveChunks(all, progress);
        return !(provider instanceof ChunkProviderServer p) || p.saveChunks(all);
    }

    public static void saveExtraData(Object provider) {
        if (provider instanceof IChunkProvider189 p) p.flushToDisk();
        else if (provider instanceof ChunkProviderServer p) p.flushToDisk();
    }

    public static boolean unloadQueuedChunks(Object provider) {
        return provider instanceof IChunkProvider p && p.tick();
    }

    public static boolean canSave(Object provider) {
        if (provider instanceof IChunkProvider189 p) return p.canSave();
        return !(provider instanceof ChunkProviderServer p) || p.canSave();
    }

    public static String makeString(Object provider) {
        return provider instanceof IChunkProvider p ? p.makeString() : "RandomLevelSource";
    }

    public static int getLoadedChunkCount(Object provider) {
        if (provider instanceof IChunkProvider189 p) return p.getLoadedChunkCount();
        return provider instanceof ChunkProviderServer p ? p.getLoadedChunkCount() : 0;
    }

    public static List<Biome.SpawnListEntry> getPossibleCreatures(Object provider, EnumCreatureType type, BlockPos pos) {
        if (provider instanceof ChunkProviderServer p) return p.getPossibleCreatures(type, pos);
        return provider instanceof IChunkGenerator g ? g.getPossibleCreatures(type, pos) : null;
    }

    public static BlockPos getStrongholdGen(Object provider, World world, String structure, BlockPos pos) {
        if (provider instanceof IChunkProvider189 p) return p.getNearestStructurePos(world, structure, pos);
        if (provider instanceof ChunkProviderServer p) return p.getNearestStructurePos(world, structure, pos, false);
        return provider instanceof IChunkGenerator g ? g.getNearestStructurePos(world, structure, pos, false) : null;
    }

    public static void recreateStructures(Object provider, Chunk chunk, int x, int z) {
        if (provider instanceof IChunkGenerator g) g.recreateStructures(chunk, x, z);
    }

    /** The provider a mod's method is handed: the one it was called with, or the generator itself when that is a vanilla generator (no provider here). */
    private static IChunkProvider providerFor(IChunkProvider189 generator, Object given) {
        return given == null || given instanceof IChunkProvider ? (IChunkProvider) given : generator;
    }

    // ------------------------------------------------------------------ a provider where 1.12 takes the generator

    /** The generator behind a 1.8 {@code IChunkProvider}: itself, or the world's for the provider of a world (null when there is none). */
    public static IChunkGenerator generator(Object provider) {
        if (provider instanceof IChunkGenerator g) return g;
        return provider instanceof ChunkProviderServer p ? ChunkProviderServer.mcc$get$chunkGenerator(p) : null;
    }

    public static boolean terrainPopulate(IChunkProvider provider, World world, java.util.Random rand, int chunkX, int chunkZ, boolean village,
            PopulateChunkEvent.Populate.EventType type) {
        return TerrainGen.populate(generator(provider), world, rand, chunkX, chunkZ, village, type);
    }

    /** {@code event.chunkProvider}. */
    public static Object eventProvider(Object event) {
        return ((ChunkGeneratorEvent) event).getGenerator();
    }

    /** {@code chunkProviderServer.serverChunkGenerator}. */
    public static Object serverGenerator(Object provider) {
        return ChunkProviderServer.mcc$get$chunkGenerator((ChunkProviderServer) provider);
    }

    public static void setServerGenerator(Object provider, Object generator) {
        ChunkProviderServer.mcc$set$chunkGenerator((ChunkProviderServer) provider, generator(generator));
    }

    public static ChunkProviderServer serverProvider(Object world) {
        return ((WorldServer) world).getChunkProvider();
    }

    /** {@code new WorldChunkManager(world)}: 1.12 takes the world's info. */
    public static WorldInfo worldInfo(World world) {
        return world == null ? null : world.getWorldInfo();
    }

    /** The customized world settings of their JSON string; null (the defaults) for none. */
    public static ChunkGeneratorSettings settings(String json) {
        return json == null || json.isEmpty() ? null : ChunkGeneratorSettings.Factory.jsonToFactory(json).build();
    }

    /** {@code GenLayer.initializeAllBiomeGenerators(seed, type, settings)}: 1.8 read the string for the customized type only. */
    public static GenLayer[] biomeLayers(long seed, WorldType type, String json) {
        return GenLayer.initializeAllBiomeGenerators(seed, type, type == WorldType.CUSTOMIZED ? settings(json) : null);
    }

    /** {@code TerrainGen.getModdedNoiseGenerators(world, rand, original)}: the array as the 1.12 context it corresponds to, so handlers of both versions see it. */
    public static NoiseGenerator[] moddedNoiseGenerators(World world, java.util.Random rand, NoiseGenerator[] original) {
        return TerrainGen.getModdedNoiseGenerators(world, rand, noiseContext(original)).mcc$toArray();
    }

    static legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent.Context noiseContext(NoiseGenerator[] a) {
        boolean octaves = true;
        for (int i = 0; i < a.length; i++) if (!(a[i] instanceof legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorOctaves) && i != 3) octaves = false;
        if (octaves && a.length == 7) {
            var o = new legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorOctaves[7];
            for (int i = 0; i < 7; i++) o[i] = a[i] instanceof legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorOctaves n ? n : null;
            if (a[3] instanceof legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorPerlin height) return new legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent.ContextOverworld(o[0], o[1], o[2], height, o[4], o[5], o[6]);
            if (o[3] != null) return new legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent.ContextHell(o[0], o[1], o[2], o[3], o[4], o[5], o[6]);
        }
        return new legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent.mcc$ContextArray(a);
    }

    public static NoiseGenerator[] newNoiseGens(legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent<?> event) {
        return event.mcc$newNoiseGens();
    }

    public static void setNewNoiseGens(legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent<?> event, NoiseGenerator[] generators) {
        event.mcc$newNoiseGens(generators);
    }

    public static NoiseGenerator[] originalNoiseGens(legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitNoiseGensEvent<?> event) {
        return event.mcc$originalNoiseGens();
    }

    // ------------------------------------------------------------------ structures, chunks and biomes

    /** {@code start.components}: the shim keeps a linked list, as 1.8 declared it. */
    @SuppressWarnings("unchecked")
    public static java.util.LinkedList<legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureComponent> components(legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureStart start) {
        return (java.util.LinkedList<legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureComponent>) start.getComponents();
    }

    public static legacyconnector.v1_12_2.net.minecraft.block.Block block(Chunk chunk, int x, int y, int z) {
        return chunk.getBlockState(x, y, z).getBlock();
    }

    public static int blockMetadata(Chunk chunk, BlockPos pos) {
        var state = chunk.getBlockState(pos);
        return state.getBlock().getMetaFromState(state);
    }

    /** {@code biome.getIntRainfall()}: 16.16 fixed point. */
    public static int intRainfall(Biome biome) {
        return (int) (biome.getRainfall() * 65536.0F);
    }

    public static List<Chunk> loadedChunks(ChunkProviderServer provider) {
        return new java.util.ArrayList<>(provider.getLoadedChunks());
    }

    /** 1.8's End had no cities. */
    public static boolean endStructures() {
        return false;
    }

    /** Where 1.8's End put arriving players (WorldProviderEnd.getSpawnCoordinate). */
    public static BlockPos endSpawn() {
        return new BlockPos(100, 50, 0);
    }

    // ------------------------------------------------------------------ dimensions: provider ids before 1.9's DimensionType

    /** Provider id to the type the layer registers dimensions with. */
    private static final Map<Integer, DimensionType> PROVIDERS = new TreeMap<>(Map.of(0, DimensionType.OVERWORLD, -1, DimensionType.NETHER, 1, DimensionType.THE_END));

    public static boolean registerProviderType(int id, Class<?> provider, boolean keepLoaded) {
        synchronized (PROVIDERS) {
            if (PROVIDERS.containsKey(id)) return false;
            PROVIDERS.put(id, DimensionType.register(providerName(provider), "_" + id, id, provider, keepLoaded));
            return true;
        }
    }

    /** The provider's class name without the usual affixes ({@code QuantumRealmWorldProvider}: {@code QuantumRealm}): the dimension's key is made of it. */
    static String providerName(Class<?> provider) {
        String name = provider.getSimpleName();
        String bare = name.replace("WorldProvider", "");
        return bare.isEmpty() ? name : bare;
    }

    /** Takes a provider id and the dimensions that use it away; answers those dimensions. */
    public static int[] unregisterProviderType(int id) {
        synchronized (PROVIDERS) {
            DimensionType type = PROVIDERS.remove(id);
            if (type == null) return new int[0];
            int[] dimensions = DimensionManager.getDimensions(type);
            for (int dimension : dimensions) DimensionManager.unregisterDimension(dimension);
            return dimensions;
        }
    }

    public static void registerDimension(int id, int providerId) {
        DimensionType type;
        synchronized (PROVIDERS) {
            type = PROVIDERS.get(providerId);
        }
        if (type == null) {
            throw new IllegalArgumentException(String.format("Failed to register dimension for id %d, provider type %d does not exist", id, providerId));
        }
        DimensionManager.registerDimension(id, type);
    }

    /** The provider id of a dimension; one registered by a newer mod answers its type's id. */
    public static int getProviderType(int dimension) {
        DimensionType type = DimensionManager.getProviderType(dimension);
        synchronized (PROVIDERS) {
            for (var e : PROVIDERS.entrySet()) if (e.getValue() == type) return e.getKey();
        }
        return type.getId();
    }
}
