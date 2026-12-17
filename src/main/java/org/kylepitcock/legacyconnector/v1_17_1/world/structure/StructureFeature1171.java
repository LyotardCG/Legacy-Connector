package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.ConfiguredStructureFeature1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.Generators1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.PieceGenerator1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.PieceGeneratorSupplier1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.StructureFeature1182;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Minecraft 1.17.1's {@code StructureFeature} (forward stage A2): a structure a mod subclasses with a start factory, whose start adds the pieces
 * ({@link StructureStart1171#generatePieces}), and an optional chunk check ({@link #isFeatureChunk}). 1.18.2 replaced the start by a piece generator
 * supplier; this stand-in is a 1.18.2 structure feature ({@link StructureFeature1182}, a 1.21.1 structure type) whose supplier runs the 1.17 start, so
 * everything after that (data, placement, locate) is the 1.18.2 path. Placement and biomes, which 1.17 set in code, come from {@link Structures1171}.
 */
public abstract class StructureFeature1171<C extends FeatureConfiguration> extends StructureFeature1182<C> {
    /** 1.17's name map of structure features (mods put theirs in it; the registry is what the layer reads). */
    public static final BiMap<String, StructureFeature1171<?>> STRUCTURES_REGISTRY = Maps.synchronizedBiMap(HashBiMap.create());
    /** 1.17's structures that adapt the terrain around them (mods replace the list with one that has theirs too). */
    public static List<StructureFeature1171<?>> NOISE_AFFECTING_FEATURES = new ArrayList<>();

    /** The 1.18.2 supplier context of the start being generated on this thread (1.17's jigsaw assembly needs the generation context). */
    static final ThreadLocal<PieceGeneratorSupplier1182.Context<?>> CURRENT = new ThreadLocal<>();

    private final MapCodec<ConfiguredStructureFeature1182<C>> codec1171;

    public StructureFeature1171(Codec<C> configCodec) {
        super(configCodec, null);
        this.codec1171 = RecordCodecBuilder.<ConfiguredStructureFeature1182<C>>mapCodec(i -> i.group(
                Structure.settingsCodec(i),
                configCodec.fieldOf("config").forGetter(s -> s.config)
        ).apply(i, (settings, config) -> new ConfiguredStructureFeature1171<>(this, config, settings)));
    }

    public abstract StructureStartFactory1171<C> getStartFactory();

    /** 1.17's generation step of the structure (a mod overrides it). */
    public GenerationStep.Decoration getDecorationStage() {
        return GenerationStep.Decoration.SURFACE_STRUCTURES;
    }

    @Override
    public GenerationStep.Decoration step() {
        GenerationStep.Decoration set = STEP.get(this);
        return set != null ? set : getDecorationStage();
    }

    /** 1.17's chunk check after the placement grid picked the chunk (a mod overrides it to refuse some chunks). */
    protected boolean isFeatureChunk(ChunkGenerator generator, BiomeSource biomeSource, long seed, WorldgenRandom random, ChunkPos chunk, Biome biome,
            ChunkPos potential, C config, LevelHeightAccessor level) {
        return true;
    }

    public String getFeatureName() {
        String name = STRUCTURES_REGISTRY.inverse().get(this);
        if (name != null) return name;
        ResourceLocation id = BuiltInRegistries.STRUCTURE_TYPE.getKey(this);
        return id == null ? getClass().getName() : id.toString();
    }

    /** Forge 37's default spawns of the structure's area (a mod overrides them; empty: the biome's). */
    public List<MobSpawnSettings.SpawnerData> getDefaultSpawnList() {
        return List.of();
    }

    public List<MobSpawnSettings.SpawnerData> getDefaultCreatureSpawnList() {
        return List.of();
    }

    public ConfiguredStructureFeature1171<C> configured(C config) {
        return new ConfiguredStructureFeature1171<>(this, config);
    }

    public static void bootstrap() {
    }

    @Override
    public MapCodec<ConfiguredStructureFeature1182<C>> codec() {
        return codec1171;
    }

    @Override
    public Codec<ConfiguredStructureFeature1182<C>> configuredStructureCodec() {
        return codec1171.codec();
    }

    @Override
    public PieceGeneratorSupplier1182<C> pieceGeneratorSupplier() {
        return this::createGenerator;
    }

    /** 1.17: the biome at the chunk's middle must allow the structure, the structure's chunk check must pass, then the start adds its pieces. */
    private Optional<PieceGenerator1182<C>> createGenerator(PieceGeneratorSupplier1182.Context<C> context) {
        ChunkPos chunk = context.chunkPos();
        RandomState state = context.generation() != null ? context.generation().randomState() : Generators1182.randomState(context.chunkGenerator());
        Holder<Biome> biome = context.biomeSource().getNoiseBiome(QuartPos.fromSection(chunk.x) + 2, 0, QuartPos.fromSection(chunk.z) + 2, state.sampler());
        if (!context.validBiome().test(biome)) return Optional.empty();
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureSeed(context.seed(), chunk.x, chunk.z);
        if (!isFeatureChunk(context.chunkGenerator(), context.biomeSource(), context.seed(), random, chunk, biome.value(), chunk, context.config(),
                context.heightAccessor())) {
            return Optional.empty();
        }
        StructureStart1171<C> start = getStartFactory().create(this, chunk, 0, context.seed());
        CURRENT.set(context);
        try {
            start.generatePieces(context.registryAccess(), context.chunkGenerator(), context.structureManager(), chunk, biome.value(), context.config(),
                    context.heightAccessor());
        } finally {
            CURRENT.remove();
        }
        if (start.pieces.isEmpty()) return Optional.empty();
        List<StructurePiece> pieces = List.copyOf(start.pieces);
        return Optional.of((builder, c) -> pieces.forEach(builder::addPiece));
    }

    /** The spawns of a category from Forge 37's default lists (monsters and creatures). */
    List<MobSpawnSettings.SpawnerData> defaultSpawns(MobCategory category) {
        return category == MobCategory.MONSTER ? getDefaultSpawnList() : category == MobCategory.CREATURE ? getDefaultCreatureSpawnList() : List.of();
    }
}
