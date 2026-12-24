package org.kylepitcock.legacyconnector.mixin;

import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The lazily built biome set of a 1.21.1 biome source (Forge 1.19.2 {@code BiomeSource.lazyPossibleBiomes}): legacy biome mods replace it once with a
 * list that holds their region biomes too, before any generator asks for it.
 */
@Mixin(BiomeSource.class)
public interface BiomeSourcePossibleBiomesAccessor {
    @Accessor("possibleBiomes")
    Supplier<Set<Holder<Biome>>> legacyconnector$possibleBiomes();

    @Mutable
    @Accessor("possibleBiomes")
    void legacyconnector$setPossibleBiomes(Supplier<Set<Holder<Biome>>> biomes);
}
