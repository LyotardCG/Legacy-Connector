package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.biome.Biome;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ConfiguredSurfaceBuilder1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilder1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilderConfiguration1165;
import org.kylebeep.legacyconnector.v1_18_2.world.BiomeCategory1182;

/** The parts of 1.14/1.15's {@code Biome.BiomeBuilder} that 1.16 moved to the biome's effects and generation settings, kept beside the builder. */
public final class BiomeBuilder1152 {
    static final class Values {
        int waterColor = 4159204;
        int waterFogColor = 329011;
        String parent;
        ConfiguredSurfaceBuilder1165 surface;
        BiomeCategory1182 category;
    }

    private static final Map<Biome.BiomeBuilder, Values> VALUES = Collections.synchronizedMap(new WeakHashMap<>());

    private BiomeBuilder1152() {}

    static Values of(Biome.BiomeBuilder builder) {
        return VALUES.computeIfAbsent(builder, b -> new Values());
    }

    public static Biome.BiomeBuilder waterColor(Biome.BiomeBuilder builder, int color) {
        of(builder).waterColor = color;
        return builder;
    }

    public static Biome.BiomeBuilder waterFogColor(Biome.BiomeBuilder builder, int color) {
        of(builder).waterFogColor = color;
        return builder;
    }

    public static Biome.BiomeBuilder parent(Biome.BiomeBuilder builder, String parent) {
        of(builder).parent = parent;
        return builder;
    }

    public static Biome.BiomeBuilder surfaceBuilder(Biome.BiomeBuilder builder, SurfaceBuilder1165 surface, SurfaceBuilderConfiguration1165 config) {
        return surfaceBuilder(builder, new ConfiguredSurfaceBuilder1165(surface, config));
    }

    public static Biome.BiomeBuilder surfaceBuilder(Biome.BiomeBuilder builder, ConfiguredSurfaceBuilder1165 surface) {
        of(builder).surface = surface;
        return builder;
    }

    public static Biome.BiomeBuilder biomeCategory(Biome.BiomeBuilder builder, BiomeCategory1182 category) {
        of(builder).category = category;
        return builder;
    }
}
