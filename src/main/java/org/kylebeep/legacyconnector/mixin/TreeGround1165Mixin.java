package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.kylebeep.legacyconnector.v1_16_5.world.TreeGround1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A tree of a 1.15 to 1.17 mod looks for its ground itself ({@link TreeGround1165}); a tree without that rule is untouched. */
@Mixin(TreeFeature.class)
public abstract class TreeGround1165Mixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/TreeFeature;doPlace("
            + "Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Ljava/util/function/BiConsumer;"
            + "Ljava/util/function/BiConsumer;Lnet/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer$FoliageSetter;"
            + "Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)Z"))
    private boolean legacyconnector$ground(TreeFeature self, WorldGenLevel level, RandomSource random, BlockPos pos, BiConsumer<BlockPos, BlockState> roots,
            BiConsumer<BlockPos, BlockState> trunk, FoliagePlacer.FoliageSetter foliage, TreeConfiguration config, Operation<Boolean> original) {
        BlockPos at = TreeGround1165.position(config, level, random, pos);
        return at != null && original.call(self, level, random, at, roots, trunk, foliage, config);
    }
}
