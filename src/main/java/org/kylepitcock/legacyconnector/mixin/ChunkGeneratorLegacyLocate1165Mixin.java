package org.kylepitcock.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.kylepitcock.legacyconnector.v1_16_5.world.Locate1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * A 1.16 generator's own structure search ({@code findNearestMapFeature}) answers 1.21.1's {@code /locate}, explorer map and eye of ender search
 * ({@link Locate1165}), and its own {@code hasStronghold(chunk)} decides where the game's strongholds start, as in 1.16 (whose stronghold feature asked
 * the generator); every other generator searches and places as the game does.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorLegacyLocate1165Mixin {
    @Inject(method = "findNearestMapStructure", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacySearch(ServerLevel level, HolderSet<Structure> structures, BlockPos pos, int radius, boolean skipKnown,
            CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir) {
        Optional<Pair<BlockPos, Holder<Structure>>> own = Locate1165.findNearest((ChunkGenerator) (Object) this, level, structures, pos, radius, skipKnown);
        if (own != null) cir.setReturnValue(own.orElse(null));
    }

    // createStructures asks each structure set's placement inside its per-set lambda
    @WrapOperation(method = "lambda$createStructures$14", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/placement/StructurePlacement;isStructureChunk(Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;II)Z"),
            require = 0)
    private boolean legacyconnector$legacyStrongholds(StructurePlacement placement, ChunkGeneratorStructureState state, int chunkX, int chunkZ,
            Operation<Boolean> original) {
        Boolean own = Locate1165.ownStrongholdStart((ChunkGenerator) (Object) this, placement, chunkX, chunkZ);
        return own != null ? own : original.call(placement, state, chunkX, chunkZ);
    }
}
