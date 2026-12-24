package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import org.kylepitcock.legacyconnector.v1_16_5.world.Levels1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 1.16 asked every dimension's generator for its copy for the world's seed ({@code DimensionGeneratorSettings.withSeed}), so a mod's generator
 * decoded from data (which holds no seed, or a placeholder) became seeded. 1.21.1 never asks; each level the server builds gets its dimension with
 * that copy when the generator's class overrides 1.16's {@code withSeed} (Levels1165.reseeded). Every other dimension is passed on unchanged.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerReseedLevels1165Mixin {
    @ModifyArg(method = "createLevels", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;<init>(Lnet/minecraft/server/MinecraftServer;Ljava/util/concurrent/Executor;"
            + "Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;Lnet/minecraft/world/level/storage/ServerLevelData;"
            + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/level/dimension/LevelStem;"
            + "Lnet/minecraft/server/level/progress/ChunkProgressListener;ZJLjava/util/List;ZLnet/minecraft/world/RandomSequences;)V"), index = 5, require = 0)
    private LevelStem legacyconnector$reseedLegacyGenerator(LevelStem stem) {
        return Levels1165.reseeded(stem, ((MinecraftServer) (Object) this).getWorldData().worldGenOptions().seed());
    }
}
