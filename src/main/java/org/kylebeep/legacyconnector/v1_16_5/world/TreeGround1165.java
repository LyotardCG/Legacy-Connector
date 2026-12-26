package org.kylebeep.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Where a tree of 1.15 to 1.17 may stand. Its tree feature asked that itself; since 1.18 the placement does, so without this such a tree stood on water, on
 * other trees and on bare stone.
 * <ul>
 * <li>1.16.5 {@code TreeFeature.doPlace} (1.15.2 {@code AbstractSmallTreeFeature.getProjectedOrigin} alike): a tree that is not grown from a sapling moves to
 * the configuration's height map and is refused where the water ({@code WORLD_SURFACE} less {@code OCEAN_FLOOR}) is deeper than its
 * {@code maxWaterDepth}; every tree is refused unless grass, dirt or farmland is below it.</li>
 * <li>1.17.1: refused unless the configuration's sapling can survive there.</li>
 * </ul>
 * The rule travels as a decorator of the tree that places nothing: it is the one part of a tree configuration a mod can add a kind to, so the rule stays with
 * the tree when the layer writes it out as data. {@code TreeGround1165Mixin} asks it before the game grows the tree.
 */
public final class TreeGround1165 extends TreeDecorator {
    private static final MapCodec<TreeGround1165> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Heightmap.Types.CODEC.optionalFieldOf("heightmap").forGetter(t -> t.heightmap),
            Codec.INT.optionalFieldOf("max_water_depth", 0).forGetter(t -> t.maxWaterDepth),
            BlockStateProvider.CODEC.optionalFieldOf("sapling_provider").forGetter(t -> t.sapling)).apply(i, TreeGround1165::new));
    private static final TreeDecoratorType<TreeGround1165> TYPE = new TreeDecoratorType<>(CODEC);

    /** What a mod told a builder; the builder of 1.21.1 has no place for it. */
    private static final Map<Object, TreeGround1165> BUILDERS = Collections.synchronizedMap(new WeakHashMap<>());
    /** Whether a sapling is growing a tree on this thread (1.16's grower marked the configuration itself, for good, so the next generated ones were taken for grown). */
    private static final ThreadLocal<Boolean> GROWING = ThreadLocal.withInitial(() -> false);

    final Optional<Heightmap.Types> heightmap;
    final int maxWaterDepth;
    final Optional<BlockStateProvider> sapling;
    /** 1.16's transient {@code fromSapling}, as a mod sets it. */
    private volatile boolean fromSapling;

    private TreeGround1165(Optional<Heightmap.Types> heightmap, int maxWaterDepth, Optional<BlockStateProvider> sapling) {
        this.heightmap = heightmap;
        this.maxWaterDepth = maxWaterDepth;
        this.sapling = sapling;
    }

    /** The same rule for another tree: a mod may mark one of them as grown from a sapling. */
    TreeGround1165(TreeGround1165 other) {
        this(other.heightmap, other.maxWaterDepth, other.sapling);
    }

    /** 1.16's settings; its builder's own were {@code OCEAN_FLOOR} and 0. */
    public static TreeGround1165 of(Heightmap.Types heightmap, int maxWaterDepth) {
        return new TreeGround1165(Optional.of(heightmap), maxWaterDepth, Optional.empty());
    }

    /** 1.17's. */
    public static TreeGround1165 of(BlockStateProvider sapling) {
        return new TreeGround1165(Optional.empty(), 0, Optional.of(sapling));
    }

    static void register(IEventBus modBus) {
        DeferredRegister<TreeDecoratorType<?>> types = DeferredRegister.create(Registries.TREE_DECORATOR_TYPE, "legacyconnector");
        types.register("tree_ground_1165", () -> TYPE);
        types.register(modBus);
    }

    @Override
    protected TreeDecoratorType<?> type() {
        return TYPE;
    }

    @Override
    public void place(Context context) {
    }

    /** The rule of a tree, or null (a tree of the game or of a newer mod). */
    @Nullable
    public static TreeGround1165 of(TreeConfiguration config) {
        for (TreeDecorator d : config.decorators) if (d instanceof TreeGround1165 ground) return ground;
        return null;
    }

    /** These decorators with that rule in place of any other. */
    public static List<TreeDecorator> with(List<TreeDecorator> decorators, TreeGround1165 ground) {
        List<TreeDecorator> out = new ArrayList<>(decorators.size() + 1);
        for (TreeDecorator d : decorators) if (!(d instanceof TreeGround1165)) out.add(d);
        out.add(ground);
        return List.copyOf(out);
    }

    /** The feature with that rule when it is a tree (one of the game's, read by an old mod), else as it is. */
    public static ConfiguredFeature<?, ?> ruled(ConfiguredFeature<?, ?> feature, TreeGround1165 ground) {
        if (!(feature.feature() instanceof net.minecraft.world.level.levelgen.feature.TreeFeature tree) || !(feature.config() instanceof TreeConfiguration config)) return feature;
        return new ConfiguredFeature<>(tree, WorldgenData1165.withDecorators(config, with(config.decorators, new TreeGround1165(ground))));
    }

    // ------------------------------------------------------------------ what 1.16/1.17 code calls

    /** 1.16's {@code builder.heightmap(type)}. */
    public static TreeConfiguration.TreeConfigurationBuilder heightmap(TreeConfiguration.TreeConfigurationBuilder builder, Heightmap.Types type) {
        BUILDERS.put(builder, of(type, settings(builder).maxWaterDepth));
        return builder;
    }

    /** 1.16's {@code builder.maxWaterDepth(n)}. */
    public static TreeConfiguration.TreeConfigurationBuilder maxWaterDepth(TreeConfiguration.TreeConfigurationBuilder builder, int depth) {
        BUILDERS.put(builder, of(settings(builder).heightmap.orElse(Heightmap.Types.OCEAN_FLOOR), depth));
        return builder;
    }

    private static TreeGround1165 settings(Object builder) {
        TreeGround1165 known = BUILDERS.get(builder);
        return known != null ? known : of(Heightmap.Types.OCEAN_FLOOR, 0);
    }

    /** 1.16's {@code builder.build()}. */
    public static TreeConfiguration build(TreeConfiguration.TreeConfigurationBuilder builder) {
        return built(builder, settings(builder));
    }

    /** 1.17's {@code builder.build()}. */
    public static TreeConfiguration build1171(TreeConfiguration.TreeConfigurationBuilder builder) {
        TreeGround1165 known = BUILDERS.get(builder);
        return known == null ? builder.build() : built(builder, known);
    }

    private static TreeConfiguration built(TreeConfiguration.TreeConfigurationBuilder builder, TreeGround1165 ground) {
        TreeConfiguration config = builder.build();
        return WorldgenData1165.withDecorators(config, with(config.decorators, new TreeGround1165(ground)));
    }

    /** {@code =args} hook of 1.17's builder constructor: the sapling 1.18's no longer takes. */
    public static void sapling(Object builder, Object sapling) {
        if (sapling instanceof BlockStateProvider provider) BUILDERS.put(builder, of(provider));
    }

    /** {@code =args} token of 1.16's configuration constructor. */
    public static List<TreeDecorator> decorators(List<TreeDecorator> decorators, int maxWaterDepth, Heightmap.Types heightmap) {
        return with(decorators, of(heightmap, maxWaterDepth));
    }

    /** {@code =args} token of 1.17's configuration constructor. */
    public static List<TreeDecorator> decorators1171(List<TreeDecorator> decorators, BlockStateProvider sapling) {
        return with(decorators, of(sapling));
    }

    /** 1.17's {@code configuration.saplingProvider}; the game's own trees no longer name theirs (an oak sapling, 1.17's oak). */
    public static BlockStateProvider saplingProvider(TreeConfiguration config) {
        TreeGround1165 ground = of(config);
        return ground != null && ground.sapling.isPresent() ? ground.sapling.get() : BlockStateProvider.simple(Blocks.OAK_SAPLING);
    }

    static boolean fromSapling(TreeConfiguration config) {
        TreeGround1165 ground = of(config);
        return GROWING.get() || ground != null && ground.fromSapling;
    }

    static void setFromSapling(TreeConfiguration config, boolean value) {
        TreeGround1165 ground = of(config);
        if (ground != null) ground.fromSapling = value;
    }

    // ------------------------------------------------------------------ the rule

    /** Grows a tree from a sapling: it stays where the sapling stood. */
    public static boolean growing(BooleanSupplier place) {
        boolean before = GROWING.get();
        GROWING.set(true);
        try {
            return place.getAsBoolean();
        } finally {
            GROWING.set(before);
        }
    }

    /** Where this tree grows when it is placed at {@code pos}, or null when it does not. */
    @Nullable
    public static BlockPos position(TreeConfiguration config, WorldGenLevel level, RandomSource random, BlockPos pos) {
        TreeGround1165 ground = of(config);
        if (ground == null) return pos;
        if (ground.sapling.isPresent()) return ground.sapling.get().getState(random, pos).canSurvive(level, pos) ? pos : null;
        if (ground.heightmap.isPresent() && !fromSapling(config)) {
            int floor = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, pos).getY();
            int surface = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos).getY();
            if (surface - floor > ground.maxWaterDepth) return null;
            pos = new BlockPos(pos.getX(), level.getHeightmapPos(ground.heightmap.get(), pos).getY(), pos.getZ());
        }
        return Features1165.isGrassOrDirtOrFarmland(level, pos.below()) ? pos : null;
    }

    /** 1.16's {@code TrunkPlacer.setDirtAt} left what {@code Feature.isDirt} knew, but for grass and mycelium, as it was (Forge: the blocks of its dirt tag, so a mod's soil stays). */
    public static boolean keepsGround(TreeConfiguration config, LevelSimulatedReader level, BlockPos pos) {
        TreeGround1165 ground = of(config);
        return ground != null && ground.sapling.isEmpty() && level.isStateAtPosition(pos, state -> {
            Block block = state.getBlock();
            return Features1165.isDirt(block) && block != Blocks.GRASS_BLOCK && block != Blocks.MYCELIUM;
        });
    }
}
