package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import net.minecraft.core.HolderSet;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.ConfiguredStructureFeature1182;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 1.17.1's {@code ConfiguredStructureFeature}: a structure feature with its configuration only. 1.17 put the biomes ({@code BiomeLoadingEvent}), the
 * placement ({@code StructureSettings}) and the terrain adaptation ({@code NOISE_AFFECTING_FEATURES}) elsewhere; this 1.21.1 structure answers them from
 * there ({@link Structures1171}).
 */
public class ConfiguredStructureFeature1171<C extends FeatureConfiguration> extends ConfiguredStructureFeature1182<C> {
    /**
     * 1.16's and 1.17's {@code feature} field, typed as the 1.17 feature (a mod reads {@code configured.feature} as one); it hides
     * {@link ConfiguredStructureFeature1182#feature}, the same object typed as 1.18.2's feature.
     */
    @SuppressWarnings("hiding")
    public final StructureFeature1171<C> feature;

    public ConfiguredStructureFeature1171(StructureFeature1171<C> feature, C config) {
        super(feature, config, HolderSet.direct(), false, Map.of());
        this.feature = feature;
    }

    ConfiguredStructureFeature1171(StructureFeature1171<C> feature, C config, net.minecraft.world.level.levelgen.structure.Structure.StructureSettings settings) {
        super(feature, config, settings);
        this.feature = feature;
    }

    private StructureFeature1171<?> feature1171() {
        return feature;
    }

    /**
     * 1.16's {@code generate(registries, generator, biomeSource, templates, seed, chunk, biome, references, grid)}: the feature's start in {@code chunk}
     * with this configuration ({@link StructureFeature1171#generate}).
     */
    public StructureStart1171<?> generate(net.minecraft.core.RegistryAccess registries, net.minecraft.world.level.chunk.ChunkGenerator generator,
            net.minecraft.world.level.biome.BiomeSource biomeSource, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates,
            long seed, net.minecraft.world.level.ChunkPos chunk, Biome biome, int references, StructureFeatureConfiguration1171 grid) {
        StructureStart1171<?> start = feature.generate(registries, generator, biomeSource, templates, seed, chunk, biome, references,
                new net.minecraft.world.level.levelgen.WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(0L)), grid, config);
        StructureStart1171.generatedBy(start, this);
        return start;
    }

    /**
     * The biomes mods added the structure to while biomes loaded (1.17's {@code BiomeLoadingEvent}) and the biomes whose 1.16 files start it, once
     * the server's registries exist.
     */
    @Override
    public HolderSet<Biome> biomes() {
        HolderSet<Biome> added = Structures1171.biomes(feature1171(), this);
        return added != null ? added : super.biomes();
    }

    /**
     * 1.16's and 1.17's {@code createStructures}: no start where the generator's settings give the feature no grid (a dimension a mod took the
     * structure out of with its own settings, {@link Structures1171#places}).
     */
    @Override
    protected java.util.Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!Structures1171.places(context.chunkGenerator(), feature1171())) return java.util.Optional.empty();
        return super.findGenerationPoint(context);
    }

    @Override
    public TerrainAdjustment terrainAdaptation() {
        return Structures1171.adaptsTerrain1171(feature1171()) ? TerrainAdjustment.BEARD_THIN : super.terrainAdaptation();
    }

    @Override
    public Map<MobCategory, StructureSpawnOverride> spawnOverrides() {
        Map<MobCategory, StructureSpawnOverride> base = super.spawnOverrides();
        Map<MobCategory, StructureSpawnOverride> out = null;
        for (MobCategory category : new MobCategory[] {MobCategory.MONSTER, MobCategory.CREATURE}) {
            List<MobSpawnSettings.SpawnerData> spawns = feature1171().defaultSpawns(category);
            if (spawns.isEmpty() || base.containsKey(category)) continue;
            if (out == null) {
                out = new EnumMap<>(MobCategory.class);
                out.putAll(base);
            }
            out.put(category, new StructureSpawnOverride(StructureSpawnOverride.BoundingBoxType.STRUCTURE, WeightedRandomList.create(spawns)));
        }
        return out == null ? base : out;
    }
}
