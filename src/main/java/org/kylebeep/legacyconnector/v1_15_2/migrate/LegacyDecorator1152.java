package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.BiasedToBottomHeight;
import net.minecraft.world.level.levelgen.heightproviders.VeryBiasedToBottomHeight;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.NoiseThresholdCountPlacement;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import org.kylebeep.legacyconnector.util.Declared;
import org.kylebeep.legacyconnector.v1_17_1.world.ChanceDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.ConfiguredDecorator1171;
import org.kylebeep.legacyconnector.v1_17_1.world.DecorationContext1171;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FeatureDecorator1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FrequencyWithExtraChanceDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.NoiseCountFactorDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.NoiseDependantDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.Placements1171;

/**
 * The decorators 1.15 had and 1.16 folded into its composable ones ({@code COUNT_RANGE}, {@code COUNT_HEIGHTMAP}, {@code CHANCE_RANGE}, ...): a 1.15
 * jar's {@code FeatureDecorator.X} reads one of these, and {@code X.configured(config)} answers the 1.21.1 placement modifiers that place as 1.15 did
 * (a count, the spread over the chunk, the height), in the layer's decorator form ({@link ConfiguredDecorator1171}).
 * <p>The rules are read from the bytecode of 1.13.2, 1.14.4 and 1.15.2, which agree. Heights drawn from a heightmap with headroom
 * ({@code COUNT_HEIGHTMAP_32}: anywhere up to 32 above the surface, {@code _DOUBLE}: up to twice its height) are drawn as they were
 * ({@link Placements1152.Headroom}): mods chose their counts for tries that mostly miss. A feature that goes to the surface by itself (1.15's grass
 * patches) still does. Every constant that places otherwise than 1.16's of the same name has its case here.
 */
public class LegacyDecorator1152 extends FeatureDecorator1171<DecoratorConfiguration1171> {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.15.2");
    static final java.util.Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final String kind;

    protected LegacyDecorator1152(String kind) {
        super(kind + "_1152", null);
        this.kind = kind;
    }

    /** One a mod makes ({@link LegacyDecorators1152}) with its configuration's deserializer. */
    @SuppressWarnings("unchecked")
    protected LegacyDecorator1152(String kind, java.util.function.Function<com.mojang.serialization.Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
        super(kind + "_1152", (com.mojang.serialization.Codec<DecoratorConfiguration1171>) Worldgen1152.codec(deserializer));
        this.kind = kind;
    }

    /** Whether a mod's subclass places by its own {@code getPositions}. */
    private boolean ownPositions() {
        try {
            return Declared.publicMethod(getClass(), "getPositions", DecorationContext1171.class, java.util.Random.class,
                    DecoratorConfiguration1171.class, BlockPos.class).getDeclaringClass() != LegacyDecorator1152.class;
        } catch (NoSuchMethodException | LinkageError e) {
            return false;
        }
    }

    private static final java.util.Map<String, LegacyDecorator1152> KINDS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The decorator of a 1.15 {@code FeatureDecorator} field ({@code none-name} rows of mc-fields.tsv). */
    public static FeatureDecorator1171 field(String name) {
        return KINDS.computeIfAbsent(name, LegacyDecorator1152::new);
    }

    /** The positions of its kind, for a direct call and a subclass's {@code super} call. */
    @Override
    public Stream<BlockPos> getPositions(DecorationContext1171 context, java.util.Random random, DecoratorConfiguration1171 config, BlockPos pos) {
        return ConfiguredDecorator1171.of(modifiers(kind, config).toArray(PlacementModifier[]::new)).getPositions(context, random, pos);
    }

    /** Of {@code configured(config)} and of {@code new ConfiguredDecorator(decorator, config)}. */
    @Override
    protected List<PlacementModifier> modifiers(DecoratorConfiguration1171 config) {
        return ownPositions() ? List.of(new Placements1171.ModDecorator(this, config)) : modifiers(kind, config);
    }

    private static List<PlacementModifier> surface(IntProvider count, Heightmap.Types heightmap) {
        return List.of(CountPlacement.of(count), InSquarePlacement.spread(), HeightmapPlacement.onHeightmap(heightmap));
    }

    /** Where a decorator of a kind with headroom, or its sibling on the surface, puts a try. */
    private static PlacementModifier height(String kind) {
        if (kind.endsWith("_HEIGHTMAP_DOUBLE")) return new Placements1152.Headroom(Heightmap.Types.MOTION_BLOCKING, 2, 0);
        if (kind.endsWith("_HEIGHTMAP_32")) return new Placements1152.Headroom(Heightmap.Types.MOTION_BLOCKING, 1, 32);
        return HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING);
    }

    /** {@code nextInt(bound)}. */
    private static IntProvider upTo(int bound) {
        return UniformInt.of(0, Math.max(0, bound - 1));
    }

    private static int count(DecoratorConfiguration1171 c) {
        if (c instanceof LegacyFrequency1152 f) return f.count;
        if (c instanceof LegacyFrequencyChance1152 f) return f.count;
        if (c instanceof LegacyCountRange1152 r) return r.count;
        if (c instanceof FrequencyWithExtraChanceDecoratorConfiguration1171 f) return f.count;
        return 1;
    }

    /** {@code nextFloat() < probability}. */
    private static PlacementModifier chance(float probability) {
        return new Placements1171.ProbabilityFilter(probability);
    }

    static List<PlacementModifier> modifiers(String kind, DecoratorConfiguration1171 c) {
        List<PlacementModifier> out = new ArrayList<>();
        switch (kind) {
            case "COUNT_HEIGHTMAP", "COUNT_HEIGHTMAP_32", "COUNT_HEIGHTMAP_DOUBLE" -> {
                out.add(CountPlacement.of(count(c)));
                out.add(InSquarePlacement.spread());
                out.add(height(kind));
            }
            case "NOISE_HEIGHTMAP_32", "NOISE_HEIGHTMAP_DOUBLE" -> {
                if (c instanceof NoiseDependantDecoratorConfiguration1171 n) out.add(NoiseThresholdCountPlacement.of(n.noiseLevel, n.belowNoise, n.aboveNoise));
                out.add(InSquarePlacement.spread());
                out.add(height(kind));
            }
            case "FOREST_ROCK" -> out.addAll(surface(upTo(count(c)), Heightmap.Types.MOTION_BLOCKING)); // nextInt(count) tries
            // nextInt(5) tries. 1.15 answered the block below the free one, the end stone, and its chorus feature grew on top of that; since 1.16 both name
            // the free block, and a 1.15 jar's Feature.CHORUS_PLANT is the game's of today
            case "CHORUS_PLANT" -> out.addAll(surface(upTo(5), Heightmap.Types.MOTION_BLOCKING));
            case "TOP_SOLID_HEIGHTMAP" -> out.addAll(surface(ConstantInt.of(1), Heightmap.Types.OCEAN_FLOOR_WG)); // 1.16's leaves the square to another decorator
            case "TOP_SOLID_HEIGHTMAP_RANGE" -> {
                int min = c instanceof LegacyRange1152 r ? Math.max(0, r.min) : 1, max = c instanceof LegacyRange1152 r ? r.max : 2;
                out.addAll(surface(UniformInt.of(min, Math.max(min, max - 1)), Heightmap.Types.OCEAN_FLOOR_WG)); // nextInt(max - min) + min tries
            }
            case "DARK_OAK_TREE" -> {
                out.add(Placements1152.DarkOakSpots.INSTANCE);
                out.add(HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING));
            }
            case "ICEBERG" -> {
                // one chunk in chance, nextInt(8) + 4 along both axes
                if (c instanceof ChanceDecoratorConfiguration1171 ch) out.add(RarityFilter.onAverageOnceEvery(Math.max(1, ch.chance)));
                out.add(RandomOffsetPlacement.of(UniformInt.of(4, 11), ConstantInt.of(0)));
                out.add(HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING));
            }
            case "END_GATEWAY" -> {
                // one chunk in 700, 3 + nextInt(7) above the ground
                out.add(RarityFilter.onAverageOnceEvery(700));
                out.addAll(surface(ConstantInt.of(1), Heightmap.Types.MOTION_BLOCKING));
                out.add(RandomOffsetPlacement.vertical(UniformInt.of(3, 9)));
            }
            case "TOP_SOLID_HEIGHTMAP_NOISE_BIASED" -> {
                NoiseCountFactorDecoratorConfiguration1171 n = c instanceof NoiseCountFactorDecoratorConfiguration1171 x ? x
                        : new NoiseCountFactorDecoratorConfiguration1171(1, 80.0, 0.0);
                out.add(net.minecraft.world.level.levelgen.placement.NoiseBasedCountPlacement.of(n.noiseToCountRatio, n.noiseFactor, n.noiseOffset));
                out.add(InSquarePlacement.spread());
                out.add(HeightmapPlacement.onHeightmap(n.heightmap != null ? n.heightmap : Heightmap.Types.OCEAN_FLOOR_WG));
            }
            case "COUNT_TOP_SOLID" -> out.addAll(surface(ConstantInt.of(count(c)), Heightmap.Types.OCEAN_FLOOR_WG));
            case "COUNT_EXTRA_HEIGHTMAP" -> {
                // count, and extraCount more with extraChance
                IntProvider n = c instanceof FrequencyWithExtraChanceDecoratorConfiguration1171 f ? extra(f) : ConstantInt.of(count(c));
                out.addAll(surface(n, Heightmap.Types.MOTION_BLOCKING));
            }
            case "COUNT_CHANCE_HEIGHTMAP", "COUNT_CHANCE_HEIGHTMAP_DOUBLE" -> {
                // every try is kept with the chance of its own
                out.add(CountPlacement.of(count(c)));
                if (c instanceof LegacyFrequencyChance1152 f) out.add(chance(f.chance));
                out.add(InSquarePlacement.spread());
                out.add(height(kind));
            }
            case "CHANCE_HEIGHTMAP", "CHANCE_HEIGHTMAP_DOUBLE", "CHANCE_TOP_SOLID_HEIGHTMAP" -> {
                if (c instanceof ChanceDecoratorConfiguration1171 ch) out.add(RarityFilter.onAverageOnceEvery(Math.max(1, ch.chance)));
                out.add(InSquarePlacement.spread());
                out.add(kind.equals("CHANCE_TOP_SOLID_HEIGHTMAP") ? HeightmapPlacement.onHeightmap(Heightmap.Types.OCEAN_FLOOR_WG) : height(kind));
            }
            case "COUNT_RANGE", "COUNT_BIASED_RANGE", "COUNT_VERY_BIASED_RANGE", "RANDOM_COUNT_RANGE" -> {
                LegacyCountRange1152 r = c instanceof LegacyCountRange1152 x ? x : new LegacyCountRange1152(count(c), 0, 0, 64);
                int bottom = r.bottomOffset, top = Math.max(r.bottomOffset, r.bottomOffset + r.maximum - r.topOffset - 1);
                out.add(CountPlacement.of(kind.equals("RANDOM_COUNT_RANGE") ? UniformInt.of(0, Math.max(0, r.count - 1)) : ConstantInt.of(r.count)));
                out.add(InSquarePlacement.spread());
                VerticalAnchor lo = VerticalAnchor.absolute(bottom), hi = VerticalAnchor.absolute(top);
                out.add(switch (kind) {
                    // 1.15: nextInt(nextInt(maximum - topOffset) + bottomOffset), from 0 up: the bottom offset is the inner bound, not a floor
                    case "COUNT_BIASED_RANGE" -> HeightRangePlacement.of(BiasedToBottomHeight.of(VerticalAnchor.absolute(0), hi, Math.max(1, r.bottomOffset)));
                    case "COUNT_VERY_BIASED_RANGE" -> HeightRangePlacement.of(VeryBiasedToBottomHeight.of(VerticalAnchor.absolute(0), hi, Math.max(1, r.bottomOffset)));
                    default -> HeightRangePlacement.uniform(lo, hi);
                });
            }
            case "CHANCE_RANGE" -> {
                LegacyChanceRange1152 r = c instanceof LegacyChanceRange1152 x ? x : new LegacyChanceRange1152(1.0F, 0, 0, 64);
                out.add(chance(r.chance));
                out.add(InSquarePlacement.spread());
                out.add(HeightRangePlacement.uniform(VerticalAnchor.absolute(r.bottomOffset), VerticalAnchor.absolute(Math.max(r.bottomOffset, r.bottomOffset + r.top - r.topOffset - 1))));
            }
            case "CHANCE_PASSTHROUGH" -> {
                if (c instanceof ChanceDecoratorConfiguration1171 ch) out.add(RarityFilter.onAverageOnceEvery(Math.max(1, ch.chance)));
            }
            case "COUNT_HEIGHT_64" -> {
                out.add(CountPlacement.of(count(c)));
                out.add(InSquarePlacement.spread());
                out.add(HeightRangePlacement.uniform(VerticalAnchor.absolute(64), VerticalAnchor.absolute(64)));
            }
            case "COUNT_DEPTH_AVERAGE" -> {
                // 1.15: y = nextInt(spread) + nextInt(spread) - spread + baseline, count times
                LegacyDepthAverage1152 d = c instanceof LegacyDepthAverage1152 x ? x : new LegacyDepthAverage1152(1, 16, 16);
                out.add(CountPlacement.of(d.count));
                out.add(InSquarePlacement.spread());
                out.add(HeightRangePlacement.triangle(VerticalAnchor.absolute(d.baseline - d.spread), VerticalAnchor.absolute(d.baseline + Math.max(d.spread, 2 - d.spread) - 2)));
            }
            case "HELL_FIRE", "LIGHT_GEM_CHANCE" -> {
                // 1.15: nextInt(nextInt(count) + 1) positions (fire: see there) anywhere in the chunk, y 4 to 123
                out.add(CountPlacement.of(kind.equals("HELL_FIRE") ? fires(ConstantInt.of(count(c)))
                        : net.minecraft.util.valueproviders.BiasedToBottomInt.of(0, Math.max(1, count(c)) - 1)));
                out.add(InSquarePlacement.spread());
                out.add(HeightRangePlacement.uniform(VerticalAnchor.absolute(4), VerticalAnchor.absolute(123)));
            }
            case "END_ISLAND" -> out.addAll(FeatureDecorator1171.endIsland());
            case "DUNGEONS" -> {
                // 1.15: "chance" tries, anywhere in the chunk at any height
                out.add(CountPlacement.of(c instanceof ChanceDecoratorConfiguration1171 ch ? Math.max(0, ch.chance) : 8));
                out.add(InSquarePlacement.spread());
                out.add(HeightRangePlacement.uniform(VerticalAnchor.bottom(), VerticalAnchor.top()));
            }
            default -> {
                if (WARNED.add(kind)) LOG.warn("1.15 decorator {} is not known here; its features are placed once in the chunk, on the surface", kind);
                out.addAll(surface(ConstantInt.of(1), Heightmap.Types.MOTION_BLOCKING));
            }
        }
        return out;
    }
}
