package org.kylepitcock.legacyconnector.mixin;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 1.21.1's private {@code TreeFeature.doPlace}, for the 1.19.2 call with a BiConsumer foliage setter (LinkGaps1192.treeDoPlace). */
@Mixin(TreeFeature.class)
public interface TreeFeatureDoPlaceInvoker1192 {
    @Invoker("doPlace")
    boolean legacyconnector$doPlace(WorldGenLevel level, RandomSource random, BlockPos pos, BiConsumer<BlockPos, BlockState> roots,
            BiConsumer<BlockPos, BlockState> trunk, FoliagePlacer.FoliageSetter foliage, TreeConfiguration config);
}
