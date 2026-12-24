package org.kylepitcock.legacyconnector.mixin;

import java.util.function.Predicate;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.kylepitcock.legacyconnector.v1_16_5.world.Structures1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Loss row 54: a structure a 1.16 mod put in {@code FlatLevelGeneratorSettings.STRUCTURE_FEATURES} is placed in any biome of a superflat world whose
 * settings list its set, as 1.16 added it to the flat biome ({@link Structures1165#flatAllows}). Other generators and structures keep the game's test.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorFlatStructures1165Mixin {
    @ModifyVariable(method = "tryGenerateStructure", at = @At("STORE"), ordinal = 0, require = 0)
    private Predicate<Holder<Biome>> legacyconnector$flatStructureBiomes(Predicate<Holder<Biome>> biomes, StructureSet.StructureSelectionEntry entry) {
        if (!((Object) this instanceof FlatLevelSource) || entry == null || !Structures1165.flatAllows(entry.structure().value())) return biomes;
        return biome -> true;
    }
}
