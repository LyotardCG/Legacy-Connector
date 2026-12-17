package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;

/** 1.17's random patch, run as 1.17 ran it ({@code legacyconnector:random_patch_1171}; see {@link RandomPatchConfiguration1171}). */
public final class RandomPatchFeature1171 extends Feature<RandomPatchConfiguration1171> {
    public static final RandomPatchFeature1171 INSTANCE = new RandomPatchFeature1171();

    private RandomPatchFeature1171() {
        super(RandomPatchConfiguration1171.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<RandomPatchConfiguration1171> context) {
        RandomPatchConfiguration1171 config = context.config();
        RandomSource random = context.random();
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        BlockState state = config.stateProvider.getState(random, origin);
        BlockPos start = config.project ? level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, origin) : origin;
        int placed = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < config.tries; i++) {
            at.setWithOffset(start, random.nextInt(config.xspread + 1) - random.nextInt(config.xspread + 1),
                    random.nextInt(config.yspread + 1) - random.nextInt(config.yspread + 1),
                    random.nextInt(config.zspread + 1) - random.nextInt(config.zspread + 1));
            BlockPos below = at.below();
            BlockState belowState = level.getBlockState(below);
            if ((level.isEmptyBlock(at) || config.canReplace && level.getBlockState(at).canBeReplaced())
                    && state.canSurvive(level, at)
                    && (config.whitelist.isEmpty() || config.whitelist.contains(belowState.getBlock()))
                    && !config.blacklist.contains(belowState)
                    && (!config.needWater || level.getFluidState(below.west()).is(FluidTags.WATER) || level.getFluidState(below.east()).is(FluidTags.WATER)
                        || level.getFluidState(below.north()).is(FluidTags.WATER) || level.getFluidState(below.south()).is(FluidTags.WATER))) {
                config.blockPlacer.place(level, at.immutable(), state, Random1182.random(random));
                placed++;
            }
        }
        return placed > 0;
    }
}
