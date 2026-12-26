package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.kylebeep.legacyconnector.v1_18_2.world.structure.Generators1182;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A level whose generator has its own 1.18.2 {@code climateSampler()} reads its biomes with that one, from before its structures are laid out; one with its
 * own {@code possibleStructureSets()} (1.18.2, 1.19.2) places the structures that lists.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapOwnSamplerLegacy1182Mixin {
    @Shadow
    @Final
    ServerLevel level;

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private ChunkGeneratorStructureState legacyconnector$ownSampler(ChunkGenerator generator, HolderLookup<StructureSet> sets, RandomState random,
            long seed, Operation<ChunkGeneratorStructureState> original) {
        Climate.Sampler own = Generators1182.ownSampler(generator, random, level.registryAccess(), seed);
        if (own != null) ((RandomStateSamplerAccess) (Object) random).legacyconnector$setSampler(own);
        ChunkGeneratorStructureState state = original.call(generator, sets, random, seed);
        List<Holder<StructureSet>> listed = Generators1182.ownStructureSets(generator, state.possibleStructureSets(), key -> sets.get(key).orElse(null));
        if (listed != null) ((ChunkGeneratorStructureStateAccess) state).legacyconnector$setPossibleStructureSets(listed);
        return state;
    }
}
