package org.kylebeep.legacyconnector.mixin;

import com.google.common.base.Suppliers;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.kylebeep.legacyconnector.core.worldgen.FeatureIndex;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's {@code ChunkGenerator.refreshFeaturesPerStep}, which Forge 1.20.1 does not have. */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorFeatureIndexMixin implements FeatureIndex {
    @Shadow
    @Final
    protected BiomeSource biomeSource;
    @Shadow
    @Final
    @Mutable
    private Supplier<List<FeatureSorter.StepFeatureData>> featuresPerStep;
    @Shadow
    @Final
    private Function<Holder<Biome>, BiomeGenerationSettings> generationSettingsGetter;

    @Override
    public void legacyconnector$refreshFeatures() {
        featuresPerStep = Suppliers.memoize(() -> FeatureSorter.buildFeaturesPerStep(List.copyOf(biomeSource.possibleBiomes()),
                biome -> generationSettingsGetter.apply(biome).features(), true));
    }
}
