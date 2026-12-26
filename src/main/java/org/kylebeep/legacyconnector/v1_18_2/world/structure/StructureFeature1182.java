package org.kylebeep.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Minecraft 1.18.2's {@code StructureFeature}: a kind of structure with a configuration codec, a piece generator supplier and a post placement step.
 * 1.19 split it into {@link StructureType} (the registry entry, with the codec of the structure) and {@link Structure} (the configured structure).
 * This stand-in is both the type a mod registers (into {@code minecraft:worldgen/structure_type}, where 1.18.2's {@code STRUCTURE_FEATURE} registry
 * went) and the factory of its configured structures ({@link ConfiguredStructureFeature1182}). Its codec reads 1.18.2's configured structure data
 * ({@code "config": {...}}) inside 1.21.1's structure file, which the loader writes from the mod's {@code configured_structure_feature} files.
 *
 * <p>It is a {@link Feature} as well: until 1.15 a structure was a feature, and mods hand theirs to methods and fields typed so
 * ({@code Biome.addFeature} helpers, their feature lists). 1.16 to 1.18.2 code never asks.
 */
public class StructureFeature1182<C extends FeatureConfiguration> extends Feature<C> implements StructureType<ConfiguredStructureFeature1182<C>> {
    /** 1.18.2's {@code StructureFeature.STEP}: the generation step of each structure feature (mods put theirs in it). */
    public static final Map<StructureFeature1182<?>, GenerationStep.Decoration> STEP = new ConcurrentHashMap<>();

    /**
     * 1.18.2's vanilla jigsaw features, for mods that configure them with their own pools (a village of the mod's houses). They are structure types
     * of the layer ({@code legacyconnector:village_1182}, ...; {@link Structures1182#install}) with 1.18.2's start height and assembly parameters.
     */
    public static final StructureFeature1182<JigsawConfiguration1182> VILLAGE = org.kylebeep.legacyconnector.v1_20_1.migrate.StandInNames.named(jigsaw(0, true, true), "village");
    public static final StructureFeature1182<JigsawConfiguration1182> PILLAGER_OUTPOST = org.kylebeep.legacyconnector.v1_20_1.migrate.StandInNames.named(jigsaw(0, false, true), "pillager_outpost");
    public static final StructureFeature1182<JigsawConfiguration1182> BASTION_REMNANT = org.kylebeep.legacyconnector.v1_20_1.migrate.StandInNames.named(jigsaw(33, false, false), "bastion_remnant");

    private static StructureFeature1182<JigsawConfiguration1182> jigsaw(int startY, boolean expansionHack, boolean projectToHeightmap) {
        return new StructureFeature1182<>(JigsawConfiguration1182.CODEC, context -> JigsawPlacement1182.addPieces(context, null,
                new net.minecraft.core.BlockPos(context.chunkPos().getMinBlockX(), startY, context.chunkPos().getMinBlockZ()), expansionHack, projectToHeightmap));
    }

    private final PieceGeneratorSupplier1182<C> pieceGenerator;
    private final PostPlacementProcessor1182 postPlacementProcessor;
    private final MapCodec<ConfiguredStructureFeature1182<C>> codec;

    /** A view of another structure type ({@link VanillaStructureFeature1182}): no configuration codec of its own, no pieces. */
    @SuppressWarnings("unchecked")
    StructureFeature1182() {
        super((Codec<C>) (Codec<?>) NoneFeatureConfiguration.CODEC);
        this.pieceGenerator = context -> java.util.Optional.empty();
        this.postPlacementProcessor = PostPlacementProcessor1182.NONE;
        this.codec = null;
    }

    public StructureFeature1182(Codec<C> configCodec, PieceGeneratorSupplier1182<C> pieceGenerator) {
        this(configCodec, pieceGenerator, PostPlacementProcessor1182.NONE);
    }

    public StructureFeature1182(Codec<C> configCodec, PieceGeneratorSupplier1182<C> pieceGenerator, PostPlacementProcessor1182 postPlacementProcessor) {
        super(configCodec);
        this.pieceGenerator = pieceGenerator;
        this.postPlacementProcessor = postPlacementProcessor == null ? PostPlacementProcessor1182.NONE : postPlacementProcessor;
        this.codec = RecordCodecBuilder.mapCodec(i -> i.group(
                Structure.settingsCodec(i),
                configCodec.fieldOf("config").forGetter(s -> s.config)
        ).apply(i, (settings, config) -> new ConfiguredStructureFeature1182<>(this, config, settings)));
    }

    /** As a biome feature a 1.14/1.15 structure placed the pieces of the starts around; the game's own structure step does that here. */
    @Override
    public boolean place(FeaturePlaceContext<C> context) {
        return false;
    }

    @Override
    public MapCodec<ConfiguredStructureFeature1182<C>> codec() {
        return codec;
    }

    /** 1.18.2's {@code configuredStructureCodec()}. */
    public Codec<ConfiguredStructureFeature1182<C>> configuredStructureCodec() {
        return codec.codec();
    }

    /** The generation step (1.18.2: {@link #STEP}, surface structures when a mod put none). */
    public GenerationStep.Decoration step() {
        return STEP.getOrDefault(this, GenerationStep.Decoration.SURFACE_STRUCTURES);
    }

    private volatile Map<MobCategory, StructureSpawnOverride> gatheredSpawns;

    /** The spawns mods add through Forge 1.18.2's {@code StructureSpawnListGatherEvent} (posted once, on the game bus). */
    Map<MobCategory, StructureSpawnOverride> gatheredSpawns() {
        Map<MobCategory, StructureSpawnOverride> g = gatheredSpawns;
        if (g == null) {
            synchronized (this) {
                if (gatheredSpawns == null) {
                    StructureSpawnListGatherEvent1182 event = new StructureSpawnListGatherEvent1182(this);
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
                    gatheredSpawns = event.overrides();
                }
                g = gatheredSpawns;
            }
        }
        return g;
    }

    public PieceGeneratorSupplier1182<C> pieceGeneratorSupplier() {
        return pieceGenerator;
    }

    public PostPlacementProcessor1182 getPostPlacementProcessor() {
        return postPlacementProcessor;
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes) {
        return configured(config, biomes, false, Map.of());
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes, boolean adaptNoise) {
        return configured(config, biomes, adaptNoise, Map.of());
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes, Map<MobCategory, StructureSpawnOverride> spawnOverrides) {
        return configured(config, biomes, false, spawnOverrides);
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes, boolean adaptNoise, Map<MobCategory, StructureSpawnOverride> spawnOverrides) {
        HolderSet<Biome> set = org.kylebeep.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.tag(Registries.BIOME, biomes);
        return new ConfiguredStructureFeature1182<>(this, config, set, adaptNoise, spawnOverrides);
    }

    /** {@code StructureFeature.bootstrap()} (1.18.2): empty there too; callers ran it to make sure the class (and its features) were initialized. */
    public static void bootstrap() {
    }

    /**
     * {@code StructureFeature.getLocatePos(placement, chunk)} (1.18.2, static): where locating reports a random spread structure of that chunk (the
     * chunk's corner at y 0 moved by the placement's locate offset; 1.19.3 made it the placement's own {@code getLocatePos}).
     */
    public static net.minecraft.core.BlockPos getLocatePos(net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement placement,
            net.minecraft.world.level.ChunkPos chunk) {
        return placement.getLocatePos(chunk);
    }

    /**
     * 1.18.2's {@code canGenerate(...)}: whether the feature has pieces for that chunk. 1.18.2 asked it when it looked for a structure without generating
     * the chunk; 1.21.1 asks the generation point instead, so a mod's override is only reached through the mod's own calls.
     */
    public boolean canGenerate(net.minecraft.core.RegistryAccess registries, net.minecraft.world.level.chunk.ChunkGenerator generator,
            net.minecraft.world.level.biome.BiomeSource biomeSource, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates,
            long seed, net.minecraft.world.level.ChunkPos chunkPos, C config, net.minecraft.world.level.LevelHeightAccessor heightAccessor,
            java.util.function.Predicate<net.minecraft.core.Holder<Biome>> validBiome) {
        return pieceGeneratorSupplier().createGenerator(new PieceGeneratorSupplier1182.Context<>(generator, biomeSource, seed, chunkPos, config, heightAccessor,
                validBiome, templates, registries)).isPresent();
    }
}
