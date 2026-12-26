package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import org.kylebeep.legacyconnector.core.worldgen.LevelUnderConstruction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy dimension's generator is made from its level: the level is told while the generator makes its state ({@link LevelUnderConstruction}). */
@Mixin(ChunkMap.class)
public abstract class ChunkMapGeneratorLevelMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private ChunkGeneratorStructureState legacyconnector$tellLevel(ChunkGenerator generator, HolderLookup<?> sets, RandomState random, long seed,
            Operation<ChunkGeneratorStructureState> original, @Local(argsOnly = true) ServerLevel level) {
        return LevelUnderConstruction.with(level, () -> original.call(generator, sets, random, seed));
    }
}
