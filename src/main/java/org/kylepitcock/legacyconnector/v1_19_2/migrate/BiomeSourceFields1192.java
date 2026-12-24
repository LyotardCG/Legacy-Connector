package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.kylepitcock.legacyconnector.mixin.BiomeSourcePossibleBiomesAccessor;
import org.kylepitcock.legacyconnector.mixin.MultiNoiseBiomeSourceAccessor;

/**
 * 1.19.2 biome source fields whose type changed by 1.21.1, read and written by legacy region mods (directly and through their mixins' shadows):
 * <ul>
 *   <li>{@code MultiNoiseBiomeSource.parameters}, the climate list; since 1.19.4 the field holds either the list or a preset, and the private
 *   {@code parameters()} answers the list as the old field did (for a preset, the preset's shared list, as the old source built from that preset held);</li>
 *   <li>Forge's {@code BiomeSource.lazyPossibleBiomes}, the lazily built biome set; vanilla 1.21.1's {@code possibleBiomes} field is the same supplier.</li>
 * </ul>
 */
public final class BiomeSourceFields1192 {
    private BiomeSourceFields1192() {}

    public static Climate.ParameterList<Holder<Biome>> parameters(MultiNoiseBiomeSource source) {
        return ((MultiNoiseBiomeSourceAccessor) source).legacyconnector$parameters();
    }

    public static Supplier<Set<Holder<Biome>>> lazyPossibleBiomes(BiomeSource source) {
        return ((BiomeSourcePossibleBiomesAccessor) source).legacyconnector$possibleBiomes();
    }

    public static void setLazyPossibleBiomes(BiomeSource source, Supplier<Set<Holder<Biome>>> biomes) {
        ((BiomeSourcePossibleBiomesAccessor) source).legacyconnector$setPossibleBiomes(biomes);
    }
}
