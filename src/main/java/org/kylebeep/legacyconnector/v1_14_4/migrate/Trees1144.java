package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyTreeGrower;

/**
 * 1.14's saplings: a grower ({@code Tree}, {@code BigTree}) answers the tree feature itself, where 1.15 answers a configured feature and 1.21.1 a key of one.
 * The grower classes are marked with {@link Grower} / {@link MegaGrower} (forward/1.14.4/mc-bridges.tsv); the game's {@code TreeGrower.growTree} comes here
 * for a sapling that was made with one ({@code TreeGrowerLegacyMixin}), and so does a mod that grows a tree itself.
 */
public final class Trees1144 {
    private Trees1144() {}

    /** A mod's 1.14 {@code AbstractTreeGrower}. */
    public interface Grower {
        TreeFeature1144<?> getFeature(Random random);
    }

    /** A mod's 1.14 {@code AbstractMegaTreeGrower}: the tree of four saplings. */
    public interface MegaGrower {
        TreeFeature1144<?> getMegaFeature(Random random);
    }

    /** Null when the sapling's grower is not one of a 1.14 mod, else whether a tree grew. */
    public static Boolean growHost(TreeGrower grower, ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state,
            net.minecraft.util.RandomSource random) {
        LegacyTreeGrower legacy = ApiCompat.legacyGrower(grower);
        return legacy instanceof Grower ? grow(legacy, level, generator, pos, state, Random1182.random(random)) : null;
    }

    /** 1.14's {@code grower.growTree(level, pos, state, random)}. */
    public static boolean growTree(LegacyTreeGrower grower, LevelAccessor level, BlockPos pos, BlockState state, Random random) {
        ServerLevel server = level instanceof ServerLevel s ? s : level instanceof net.minecraft.world.level.ServerLevelAccessor a ? a.getLevel() : null;
        if (server == null) return false;
        ChunkGenerator generator = server.getChunkSource().getGenerator();
        if (grower instanceof Grower) return grow(grower, level, generator, pos, state, random);
        return grower.growTree(server, generator, pos, state, Random1182.source(random));
    }

    private static boolean grow(LegacyTreeGrower grower, LevelAccessor level, ChunkGenerator generator, BlockPos pos, BlockState state, Random random) {
        if (grower instanceof MegaGrower mega) {
            for (int dx = 0; dx >= -1; dx--) {
                for (int dz = 0; dz >= -1; dz--) {
                    BlockPos corner = pos.offset(dx, 0, dz);
                    if (!fourSaplings(level, corner, state.getBlock())) continue;
                    TreeFeature1144<?> tree = mega.getMegaFeature(random);
                    if (tree != null) return place(tree, level, generator, corner, state, random, 2);
                }
            }
        }
        TreeFeature1144<?> tree = ((Grower) grower).getFeature(random);
        return tree != null && place(tree, level, generator, pos, state, random, 1);
    }

    private static boolean fourSaplings(LevelAccessor level, BlockPos corner, Block sapling) {
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) if (!level.getBlockState(corner.offset(x, 0, z)).is(sapling)) return false;
        return true;
    }

    /** The saplings give way to the tree and come back when it does not fit; other mods see the growth (and may replace or stop it) as for any tree. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean place(TreeFeature1144<?> tree, LevelAccessor level, ChunkGenerator generator, BlockPos pos, BlockState sapling, Random random, int size) {
        ConfiguredFeature<?, ?> own = new ConfiguredFeature(tree, NoneFeatureConfiguration.INSTANCE);
        var event = net.neoforged.neoforge.event.EventHooks.fireBlockGrowFeature(level, Random1182.source(random), pos, Holder.direct(own));
        Holder<ConfiguredFeature<?, ?>> chosen = event.getFeature();
        if (event.isCanceled() || chosen == null) return false;
        fill(level, pos, Blocks.AIR.defaultBlockState(), size);
        boolean grown = chosen.value() == own ? tree.grow(level, random, pos)
                : level instanceof net.minecraft.world.level.WorldGenLevel w && chosen.value().place(w, generator, Random1182.source(random), pos);
        if (!grown) fill(level, pos, sapling, size);
        return grown;
    }

    private static void fill(LevelAccessor level, BlockPos corner, BlockState state, int size) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) level.setBlock(corner.offset(x, 0, z), state, 4);
    }

    /** 1.14's {@code new RandomBooleanFeatureConfiguration(feature, config, otherFeature, otherConfig)}: two configured features since 1.15. */
    public static net.minecraft.world.level.levelgen.feature.configurations.RandomBooleanFeatureConfiguration randomBoolean(Feature<?> feature,
            FeatureConfiguration config, Feature<?> other, FeatureConfiguration otherConfig) {
        return org.kylebeep.legacyconnector.v1_16_5.world.FeatureConfigs1165.randomBoolean(() -> Features1171.configured(feature, config),
                () -> Features1171.configured(other, otherConfig));
    }

    /** 1.14's {@code new RandomFeatureConfiguration(features, configs, chances, defaultFeature, defaultConfig)}: parallel arrays, a list of entries since 1.15. */
    public static RandomFeatureConfiguration randomFeatures(Feature<?>[] features, FeatureConfiguration[] configs, float[] chances, Feature<?> other,
            FeatureConfiguration otherConfig) {
        List<WeightedPlacedFeature> entries = new ArrayList<>();
        for (int i = 0; i < features.length; i++) entries.add(Features1171.weighted(Features1171.configured(features[i], configs[i]), chances[i]));
        return Features1171.randomFeatures(entries, Features1171.configured(other, otherConfig));
    }
}
