package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.function.LongFunction;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.LazyArea;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.BigContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.LazyAreaContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.AreaTransformer1;

/**
 * 1.16's {@code Layers} (MCP {@code LayerUtil}): the helpers mods' layer stacks use (zoom, ocean tests, biome categories) and 1.16's overworld stack
 * ({@code getDefaultLayer}), which mods build their own biome sources on (1.21.1's overworld is not made of layers; this is 1.16's, with Forge 36's
 * weighted biome lists in {@link BiomeInitLayer}).
 */
public class Layers {
    private static final Int2IntOpenHashMap CATEGORIES = new Int2IntOpenHashMap();

    public enum Category {
        NONE, TAIGA, EXTREME_HILLS, JUNGLE, MESA, BADLANDS_PLATEAU, PLAINS, SAVANNA, ICY, BEACH, FOREST, OCEAN, DESERT, RIVER, SWAMP, MUSHROOM
    }

    static {
        register(Category.BEACH, 16, 26);
        register(Category.DESERT, 2, 17, 130);
        register(Category.EXTREME_HILLS, 131, 162, 20, 3, 34);
        register(Category.FOREST, 27, 28, 29, 157, 132, 4, 155, 156, 18);
        register(Category.ICY, 140, 13, 12);
        register(Category.JUNGLE, 168, 169, 21, 23, 22, 149, 151);
        register(Category.MESA, 37, 165, 167, 166);
        register(Category.BADLANDS_PLATEAU, 39, 38);
        register(Category.MUSHROOM, 14, 15);
        register(Category.NONE, 25);
        register(Category.OCEAN, 46, 49, 50, 48, 24, 47, 10, 45, 0, 44);
        register(Category.PLAINS, 1, 129);
        register(Category.RIVER, 11, 7);
        register(Category.SAVANNA, 35, 36, 163, 164);
        register(Category.SWAMP, 6, 134);
        register(Category.TAIGA, 160, 161, 32, 33, 30, 31, 158, 5, 19, 133);
    }

    private static void register(Category category, int... ids) {
        for (int id : ids) CATEGORIES.put(id, category.ordinal());
    }

    public static <T extends Area, C extends BigContext<T>> AreaFactory<T> zoom(long seed, AreaTransformer1 layer, AreaFactory<T> parent, int count,
            LongFunction<C> context) {
        AreaFactory<T> factory = parent;
        for (int i = 0; i < count; ++i) factory = layer.run(context.apply(seed + i), factory);
        return factory;
    }

    /** 1.16's {@code getDefaultLayer(seed, legacyBiomeInitLayer, biomeSize, riverSize)}: the overworld's biome layer stack, read as biomes. */
    public static Layer getDefaultLayer(long seed, boolean legacyBiomeInitLayer, int biomeSize, int riverSize) {
        AreaFactory<LazyArea> factory = getDefaultLayer(legacyBiomeInitLayer, biomeSize, riverSize, salt -> new LazyAreaContext(25, seed, salt));
        return new Layer(factory);
    }

    /** 1.16's stack, step for step (salts and order as 1.16.5's {@code LayerUtil}). */
    public static <T extends Area, C extends BigContext<T>> AreaFactory<T> getDefaultLayer(boolean legacyBiomeInitLayer, int biomeSize, int riverSize,
            LongFunction<C> context) {
        return getDefaultLayer(legacyBiomeInitLayer, -1, biomeSize, riverSize, context);
    }

    /** The same with 1.14's and 1.15's fixed biome of the world settings (every pixel of the biome layer is that one, before rivers and oceans are mixed in; -1: none). */
    private static <T extends Area, C extends BigContext<T>> AreaFactory<T> getDefaultLayer(boolean legacyBiomeInitLayer, int fixedBiome, int biomeSize,
            int riverSize, LongFunction<C> context) {
        AreaFactory<T> land = IslandLayer.INSTANCE.run(context.apply(1L));
        land = ZoomLayer.FUZZY.run(context.apply(2000L), land);
        land = AddIslandLayer.INSTANCE.run(context.apply(1L), land);
        land = ZoomLayer.NORMAL.run(context.apply(2001L), land);
        land = AddIslandLayer.INSTANCE.run(context.apply(2L), land);
        land = AddIslandLayer.INSTANCE.run(context.apply(50L), land);
        land = AddIslandLayer.INSTANCE.run(context.apply(70L), land);
        land = RemoveTooMuchOceanLayer.INSTANCE.run(context.apply(2L), land);
        AreaFactory<T> ocean = OceanLayer.INSTANCE.run(context.apply(2L));
        ocean = zoom(2001L, ZoomLayer.NORMAL, ocean, 6, context);
        land = AddSnowLayer.INSTANCE.run(context.apply(2L), land);
        land = AddIslandLayer.INSTANCE.run(context.apply(3L), land);
        land = AddEdgeLayer.CoolWarm.INSTANCE.run(context.apply(2L), land);
        land = AddEdgeLayer.HeatIce.INSTANCE.run(context.apply(2L), land);
        land = AddEdgeLayer.IntroduceSpecial.INSTANCE.run(context.apply(3L), land);
        land = ZoomLayer.NORMAL.run(context.apply(2002L), land);
        land = ZoomLayer.NORMAL.run(context.apply(2003L), land);
        land = AddIslandLayer.INSTANCE.run(context.apply(4L), land);
        land = AddMushroomIslandLayer.INSTANCE.run(context.apply(5L), land);
        land = AddDeepOceanLayer.INSTANCE.run(context.apply(4L), land);
        land = zoom(1000L, ZoomLayer.NORMAL, land, 0, context);
        AreaFactory<T> river = zoom(1000L, ZoomLayer.NORMAL, land, 0, context);
        river = RiverInitLayer.INSTANCE.run(context.apply(100L), river);
        AreaFactory<T> biomes = new BiomeInitLayer(legacyBiomeInitLayer, fixedBiome).run(context.apply(200L), land);
        biomes = RareBiomeLargeLayer.INSTANCE.run(context.apply(1001L), biomes);
        biomes = zoom(1000L, ZoomLayer.NORMAL, biomes, 2, context);
        biomes = BiomeEdgeLayer.INSTANCE.run(context.apply(1000L), biomes);
        AreaFactory<T> hills = zoom(1000L, ZoomLayer.NORMAL, river, 2, context);
        biomes = RegionHillsLayer.INSTANCE.run(context.apply(1000L), biomes, hills);
        river = zoom(1000L, ZoomLayer.NORMAL, river, 2, context);
        river = zoom(1000L, ZoomLayer.NORMAL, river, riverSize, context);
        river = RiverLayer.INSTANCE.run(context.apply(1L), river);
        river = SmoothLayer.INSTANCE.run(context.apply(1000L), river);
        biomes = RareBiomeSpotLayer.INSTANCE.run(context.apply(1001L), biomes);
        for (int i = 0; i < biomeSize; ++i) {
            biomes = ZoomLayer.NORMAL.run(context.apply(1000L + i), biomes);
            if (i == 0) biomes = AddIslandLayer.INSTANCE.run(context.apply(3L), biomes);
            if (i == 1 || biomeSize == 1) biomes = ShoreLayer.INSTANCE.run(context.apply(1000L), biomes);
        }
        biomes = SmoothLayer.INSTANCE.run(context.apply(1000L), biomes);
        biomes = RiverMixerLayer.INSTANCE.run(context.apply(100L), biomes, river);
        return OceanMixerLayer.INSTANCE.run(context.apply(100L), biomes, ocean);
    }

    /**
     * 1.14's {@code getDefaultLayers(seed, type, settings)}: the biomes at a quarter of the scale, the biomes per block ({@code VoronoiZoom}, which 1.15 took out
     * of the stack) and the first again. The stack below is 1.15's and 1.16's; 1.14's large biomes are of size 6, and only the old world type
     * has the old biomes.
     */
    public static Layer[] getDefaultLayers(long seed, org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152 type,
            org.kylebeep.legacyconnector.v1_15_2.world.LegacyOverworldSettings1152 settings) {
        LongFunction<LazyAreaContext> context = salt -> new LazyAreaContext(25, seed, salt);
        int biomeSize = settings == null ? 4 : settings.getBiomeSize(), riverSize = settings == null ? 4 : settings.getRiverSize();
        if (type == org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152.LARGE_BIOMES) biomeSize = 6;
        boolean oldBiomes = type == org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152.NORMAL_1_1;
        AreaFactory<LazyArea> biomes = getDefaultLayer(oldBiomes, oldBiomes || settings == null ? -1 : settings.getFixedBiome(), biomeSize, riverSize, context);
        AreaFactory<LazyArea> blocks = org.kylebeep.legacyconnector.v1_14_4.world.VoronoiZoom1144.INSTANCE.run(context.apply(10L), biomes);
        return new Layer[] {new Layer(biomes), new Layer(blocks), new Layer(biomes)};
    }

    /** Forge 25 to 31's hook (it posted a world type event, which no hosted mod can listen to here): the size as it is. */
    public static int getModdedBiomeSize(org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152 type, int size) {
        return size;
    }

    public static boolean isSame(int a, int b) {
        if (a == b) return true;
        return CATEGORIES.get(a) == CATEGORIES.get(b);
    }

    public static boolean isOcean(int id) {
        return id == 44 || id == 45 || id == 0 || id == 46 || id == 10 || id == 47 || id == 48 || id == 24 || id == 49 || id == 50;
    }

    public static boolean isShallowOcean(int id) {
        return id == 44 || id == 45 || id == 0 || id == 46 || id == 10;
    }
}
