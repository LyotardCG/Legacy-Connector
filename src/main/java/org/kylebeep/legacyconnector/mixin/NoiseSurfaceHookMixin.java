package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TerrainEvents1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.MapGens1710;
import org.kylebeep.legacyconnector.v1_7_10.bridge.TerrainEvents1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's {@code ReplaceBiomeBlocks} (1.7.10 {@code ChunkProviderEvent}, 1.12.2 {@code ChunkGeneratorEvent}), which NeoForge has no event for: between the bare terrain and the biomes' surface. */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseSurfaceHookMixin {
    @Inject(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$replaceBiomeBlocks(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk, CallbackInfo ci) {
        boolean denied = TerrainEvents1710.surface(region, chunk);
        denied |= TerrainEvents1122.surface(region, chunk); // both versions' handlers see the chunk
        if (denied) ci.cancel();
    }

    /** What mods put in the place of 1.7.10's cave generators ({@code InitMapGenEvent}) ran after the surface. */
    @WrapMethod(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V",
            require = 0)
    private void legacyconnector$mapGenerators(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk, Operation<Void> original) {
        MapGens1710.surface(region, chunk, () -> original.call(region, structures, random, chunk));
    }
}
