package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Trees1144;
import org.kylebeep.legacyconnector.v1_16_5.world.TreeGround1165;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyTreeGrower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A tree grower of a legacy mod answers its feature key when the tree grows, not when the sapling block is registered (its feature holders are not bound
 * then; a mod's configured feature class reads them in its static initializer).
 */
@Mixin(TreeGrower.class)
public abstract class TreeGrowerLegacyMixin {
    @Inject(method = "getConfiguredFeature", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyFeature(RandomSource random, boolean flowers, CallbackInfoReturnable<ResourceKey<ConfiguredFeature<?, ?>>> cir) {
        if (ApiCompat.legacyGrowerFeature((TreeGrower) (Object) this, random, flowers, cir)) return;
    }

    /** A 1.15 or 1.16 tree that a sapling grows stays where the sapling stood; one that is generated looks for its own height. */
    @WrapMethod(method = "growTree")
    private boolean legacyconnector$fromSapling(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random, Operation<Boolean> original) {
        return TreeGround1165.growing(() -> original.call(level, generator, pos, state, random));
    }

    /** A 1.14 grower answers a tree feature written in code, which has no key: the tree is placed there. */
    @Inject(method = "growTree", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$growLegacyTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random,
            CallbackInfoReturnable<Boolean> cir) {
        Boolean grown = Trees1144.growHost((TreeGrower) (Object) this, level, generator, pos, state, random);
        if (grown != null) {
            cir.setReturnValue(grown);
            return;
        }
        // a grower that overrides growTree, or one of 2x2 patches: its own method (the game's grower made for it has no mega tree)
        LegacyTreeGrower legacy = ApiCompat.legacyGrower((TreeGrower) (Object) this);
        if (legacy != null && legacy.legacyconnector$growsItself()) cir.setReturnValue(legacy.growTree(level, generator, pos, state, random));
    }
}
