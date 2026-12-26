package org.kylebeep.legacyconnector.v1_20_1.migrate;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.kylebeep.legacyconnector.v1_16_5.world.TreeGround1165;
import org.kylebeep.legacyconnector.v1_17_1.migrate.Trees1171;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182;

/**
 * Stands in for {@code net.minecraft.world.level.block.grower.AbstractTreeGrower} (1.20.1); {@code TreeGrower} is a final class of keys in 1.21.1. A sapling built
 * from a subclass gets a {@code TreeGrower} for the keys this object answers (see {@link ApiCompat#saplingGrower}).
 */
public abstract class LegacyTreeGrower {
    /** Null: no tree. Not abstract, since a 1.14 grower answers a tree feature instead (forward stage Z0, {@code Trees1144}). */
    @Nullable
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return null;
    }

    public boolean growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random) {
        boolean flowers = hasFlowers(level, pos);
        var feature = this instanceof Trees1171.Grower old ? Trees1171.holder(level, old.getConfiguredFeature(Random1182.random(random), flowers))
                : Trees1171.holder(level, getConfiguredFeature(random, flowers));
        if (feature == null) return false;
        // as Forge's grower and the game's: another mod may change or stop the tree
        var event = net.neoforged.neoforge.event.EventHooks.fireBlockGrowFeature(level, random, pos, feature);
        if (event.isCanceled() || event.getFeature() == null) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        level.setBlock(pos, air, 4);
        if (TreeGround1165.growing(() -> event.getFeature().value().place(level, generator, random, pos))) {
            if (level.getBlockState(pos) == air) level.sendBlockUpdated(pos, state, air, 2);
            return true;
        }
        level.setBlock(pos, state, 4);
        return false;
    }

    /**
     * The game's grower this one stands for (a stand-in of a vanilla grower class, as 1.16's {@code OakTree}), or null: a sapling built from it uses
     * that grower itself ({@link ApiCompat#saplingGrower}).
     */
    @Nullable
    public net.minecraft.world.level.block.grower.TreeGrower legacyconnector$hostGrower() {
        return null;
    }

    private static final ClassValue<Boolean> GROWS_ITSELF = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            // a 1.15 to 1.17 grower answers a feature, for which the game's grower has no place
            return Trees1171.Grower.class.isAssignableFrom(type) || OwnMethods1201.nearest(type, c -> c != LegacyTreeGrower.class, "growTree", boolean.class, ServerLevel.class, ChunkGenerator.class,
                    BlockPos.class, BlockState.class, RandomSource.class) != null;
        }
    };

    /**
     * Whether this grower's own {@code growTree} has to run: a mod overrides it, it answers a feature instead of a key, or it is a grower of 2x2 patches ({@link LegacyMegaTreeGrower}), whose mega
     * tree the game's grower, made without keys, knows nothing of. The others grow through the game's, which asks {@link #getConfiguredFeature}.
     */
    public final boolean legacyconnector$growsItself() {
        return GROWS_ITSELF.get(getClass());
    }

    private static boolean hasFlowers(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.MutableBlockPos.betweenClosed(pos.below().north(2).west(2), pos.above().south(2).east(2))) {
            if (level.getBlockState(p).is(BlockTags.FLOWERS)) return true;
        }
        return false;
    }
}
