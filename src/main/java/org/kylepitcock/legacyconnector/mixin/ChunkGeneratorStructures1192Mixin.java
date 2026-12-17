package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ChunkGenerators1192;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A 1.19.2 chunk generator that limited itself to some structure sets (its super constructor's overrides, {@link ChunkGenerators1192}) places only
 * those, the way a 1.21.1 generator does it ({@code FlatLevelSource.createState}). Every other generator is left alone: nothing is recorded for it.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorStructures1192Mixin {
    @Shadow
    @Final
    protected BiomeSource biomeSource;

    @Inject(method = "createState", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyStructureOverrides(HolderLookup<StructureSet> structureSets, RandomState randomState, long seed,
            CallbackInfoReturnable<ChunkGeneratorStructureState> cir) {
        HolderSet<StructureSet> overrides = ChunkGenerators1192.overrides(biomeSource);
        if (overrides != null) cir.setReturnValue(ChunkGeneratorStructureState.createForFlat(randomState, seed, biomeSource, overrides.stream()));
    }
}
