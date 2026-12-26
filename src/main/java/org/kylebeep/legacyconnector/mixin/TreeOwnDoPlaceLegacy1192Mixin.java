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
import org.kylebeep.legacyconnector.v1_19_2.migrate.OwnTrees1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A tree feature with its own {@code doPlace} of 1.17 to 1.19.4 grows its own tree ({@link OwnTrees1192}); every other tree feature is untouched. */
@Mixin(TreeFeature.class)
public abstract class TreeOwnDoPlaceLegacy1192Mixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/feature/TreeFeature;doPlace(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Ljava/util/function/BiConsumer;Ljava/util/function/BiConsumer;Lnet/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer$FoliageSetter;Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)Z"))
    private boolean legacyconnector$ownDoPlace(TreeFeature feature, WorldGenLevel level, RandomSource random, BlockPos pos,
            BiConsumer<BlockPos, BlockState> roots, BiConsumer<BlockPos, BlockState> logs, FoliagePlacer.FoliageSetter leaves, TreeConfiguration config,
            Operation<Boolean> original) {
        OwnTrees1192.Own own = OwnTrees1192.of(feature.getClass());
        if (own == null) return original.call(feature, level, random, pos, roots, logs, leaves, config);
        return OwnTrees1192.place(own, feature, level, random, pos, roots, logs, leaves::set, config);
    }
}
