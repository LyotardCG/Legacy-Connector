package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Strongholds1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A level's structure state learns whether its generator still places the vanilla strongholds ({@link ChunkGeneratorStrongholdsLegacy1165Mixin}). */
@Mixin(ChunkMap.class)
public abstract class ChunkMapStrongholdsLegacy1165Mixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private ChunkGeneratorStructureState legacyconnector$strongholds1165(ChunkGenerator generator, HolderLookup<StructureSet> sets, RandomState random, long seed,
            Operation<ChunkGeneratorStructureState> original) {
        ChunkGeneratorStructureState state = original.call(generator, sets, random, seed);
        if (!((Strongholds1165.Source) generator).legacyconnector$places1165()) ((Strongholds1165.State) state).legacyconnector$withoutStrongholds1165();
        return state;
    }
}
