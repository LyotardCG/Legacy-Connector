package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ConfiguredSurfaceBuilder1165;
import org.kylebeep.legacyconnector.v1_18_2.world.BiomeLoading1182;

/**
 * Forward stage A0 (1.15.2 and older): the fields of {@code Biome} mods read and write through an access transformer or from a biome class of their own
 * ({@code biome.temperature = -0.5F} on every biome of the registry). 1.16 made biomes data, so a write is kept per biome like the features and spawns of
 * {@link Biomes1152} and goes into the climate and the colours when the biome loads; a read answers what was written before.
 */
public final class BiomeFields1152 {
    private BiomeFields1152() {}

    /** What mods wrote to one biome; null: untouched. */
    private static final class Written {
        volatile Float temperature;
        volatile Float downfall;
        volatile Biome.Precipitation precipitation;
        volatile Integer waterColor;
        volatile Integer waterFogColor;
    }

    private static final Map<Object, Written> WRITTEN = new ConcurrentHashMap<>();
    private static final Written NOTHING = new Written();

    private static Written read(Biome biome) {
        Object id = Biomes1152.owner(biome);
        return id == null ? NOTHING : WRITTEN.getOrDefault(id, NOTHING);
    }

    private static Written write(Biome biome, String field) {
        Object id = Biomes1152.target(biome, field);
        if (id == null) return new Written();
        Biomes1152.subscribe();
        return WRITTEN.computeIfAbsent(id, k -> new Written());
    }

    /** The biome loads: the values kept under {@code id} (a biome id, or a mod's own biome object). */
    static void apply(BiomeLoading1182 event, Object id) {
        Written w = id == null ? null : WRITTEN.get(id);
        if (w == null) return;
        event.layerValues(w.temperature, w.downfall, w.precipitation == null ? null : w.precipitation != Biome.Precipitation.NONE, w.waterColor, w.waterFogColor);
    }

    public static float temperature(Biome biome) {
        Float written = read(biome).temperature;
        return written != null ? written : Biomes1152.inWorld(biome).getBaseTemperature();
    }

    public static void setTemperature(Biome biome, float value) {
        write(biome, "temperature").temperature = value;
    }

    public static float downfall(Biome biome) {
        Float written = read(biome).downfall;
        return written != null ? written : Biomes1152.inWorld(biome).getModifiedClimateSettings().downfall();
    }

    public static void setDownfall(Biome biome, float value) {
        write(biome, "downfall").downfall = value;
    }

    /** Rain or snow was a value of its own; 1.21.1 knows "has precipitation" and takes snow from a temperature below 0.15, as 1.15's weather did. */
    public static Biome.Precipitation precipitation(Biome biome) {
        Biome.Precipitation written = read(biome).precipitation;
        if (written != null) return written;
        if (!Biomes1152.inWorld(biome).hasPrecipitation()) return Biome.Precipitation.NONE;
        return temperature(biome) < 0.15F ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
    }

    public static void setPrecipitation(Biome biome, Biome.Precipitation value) {
        write(biome, "precipitation").precipitation = value;
    }

    public static int waterColor(Biome biome) {
        Integer written = read(biome).waterColor;
        return written != null ? written : Biomes1152.inWorld(biome).getWaterColor();
    }

    public static void setWaterColor(Biome biome, int value) {
        write(biome, "water colour").waterColor = value;
    }

    public static int waterFogColor(Biome biome) {
        Integer written = read(biome).waterFogColor;
        return written != null ? written : Biomes1152.inWorld(biome).getWaterFogColor();
    }

    public static void setWaterFogColor(Biome biome, int value) {
        write(biome, "water fog colour").waterFogColor = value;
    }

    /** {@code biome.spawners}: the spawn lists by category; what a mod adds to a list joins the biome's spawns ({@link Biomes1152#getMobs}). */
    public static Map<MobCategory, List<MobSpawnSettings.SpawnerData>> spawners(Biome biome) {
        Map<MobCategory, List<MobSpawnSettings.SpawnerData>> out = new EnumMap<>(MobCategory.class);
        for (MobCategory category : MobCategory.values()) out.put(category, Biomes1152.getMobs(biome, category));
        return out;
    }

    /** {@code biome.carvers}, to read. */
    public static Map<GenerationStep.Carving, List<ConfiguredWorldCarver<?>>> carvers(Biome biome) {
        Map<GenerationStep.Carving, List<ConfiguredWorldCarver<?>>> out = new EnumMap<>(GenerationStep.Carving.class);
        for (GenerationStep.Carving step : GenerationStep.Carving.values()) {
            List<ConfiguredWorldCarver<?>> carvers = Biomes1152.getCarvers(biome, step);
            if (!carvers.isEmpty()) out.put(step, carvers);
        }
        return out;
    }

    /**
     * {@code biome.flowerFeatures}: the flowers bone meal picks from. 1.21.1 takes them from the biome's features itself, so an entry a mod adds to the
     * list alone has no effect; the flowers it adds with {@code addFeature} are found.
     */
    public static List<ConfiguredFeature<?, ?>> flowerFeatures(Biome biome) {
        return new ArrayList<>(Biomes1152.getFlowerFeatures(biome));
    }

    public static ConfiguredSurfaceBuilder1165 surfaceBuilder(Biome biome) {
        return Biomes1152.getSurfaceBuilder(biome);
    }
}
