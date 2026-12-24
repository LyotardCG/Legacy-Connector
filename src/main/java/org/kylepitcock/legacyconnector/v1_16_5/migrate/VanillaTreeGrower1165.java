package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyTreeGrower;

/**
 * One of the game's tree growers as a 1.16 {@code AbstractTreeGrower} (1.20.3 made the growers a final class of keys): 1.16's {@code OakTree} and
 * the others stand in as subclasses ({@code forward/1.16.5/mc-classes.tsv}, block {@code r10-block-item}), and {@code sapling.treeGrower} reads a
 * game grower as one. A sapling built from it uses the game's grower itself ({@code ApiCompat.saplingGrower}); growing asks the game's grower.
 */
public class VanillaTreeGrower1165 extends LegacyTreeGrower {
    private final TreeGrower grower;

    public VanillaTreeGrower1165(TreeGrower grower) {
        this.grower = grower;
    }

    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return grower.getConfiguredFeature(random, hasFlowers);
    }

    @Override
    public boolean growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random) {
        return grower.growTree(level, generator, pos, state, random);
    }

    @Override
    public TreeGrower legacyconnector$hostGrower() {
        return grower;
    }
}
