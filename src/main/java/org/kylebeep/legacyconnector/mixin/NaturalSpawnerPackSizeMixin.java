package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.kylebeep.legacyconnector.core.SpawnPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The pack size of hosted mobs of 1.12.2 and older ({@link SpawnPacks}). The game computes {@code minCount + nextInt(1 + maxCount - minCount)}, the fifth
 * random number of the method; the first four are the steps to the next position.
 */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerPackSizeMixin {
    @WrapOperation(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 4), require = 0)
    private static int legacyconnector$oldPackSize(RandomSource random, int bound, Operation<Integer> original, @Local MobSpawnSettings.SpawnerData entry) {
        int drawn = original.call(random, bound);
        return SpawnPacks.tries(entry.type, random, entry.minCount + drawn) - entry.minCount;
    }
}
