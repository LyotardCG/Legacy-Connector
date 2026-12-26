package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.StructureManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A chunk generator whose biome source a mod replaced after construction keeps a feature index that fits it. 1.21.1 builds {@code featuresPerStep}
 * from the source the generator was CONSTRUCTED with (the lazy captures the constructor argument; NeoForge's {@code refreshFeaturesPerStep} re-reads
 * that same source), while 1.18 to 1.20 mods swap the source of the vanilla Nether and End generators at server start (BYG's
 * {@code BiomeSourceRepairUtils} through its accessor, other mods by writing the field). The new source's own biomes then had no index for their
 * features, and biome decoration failed in every chunk ({@code Index -1}). Before a chunk is decorated, a source other than the one the index was
 * built from rebuilds the index from the current source, with the generator's own generation settings getter (NeoForge's biome modifiers included).
 * A generator whose source never changes costs one reference compare per chunk.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorSwappedSourceMixin {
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

    /** The source {@link #featuresPerStep} was built from. */
    @Unique
    private volatile BiomeSource legacyconnector$indexedSource;

    @Inject(method = "<init>(Lnet/minecraft/world/level/biome/BiomeSource;Ljava/util/function/Function;)V", at = @At("RETURN"), require = 0)
    private void legacyconnector$recordIndexedSource(BiomeSource source, Function<Holder<Biome>, BiomeGenerationSettings> getter, CallbackInfo ci) {
        legacyconnector$indexedSource = source;
    }

    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"), require = 0)
    private void legacyconnector$reindexSwappedSource(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        BiomeSource now = biomeSource;
        if (now == legacyconnector$indexedSource || legacyconnector$indexedSource == null) return;
        synchronized (this) {
            if (now == legacyconnector$indexedSource) return;
            Function<Holder<Biome>, BiomeGenerationSettings> getter = generationSettingsGetter;
            featuresPerStep = net.neoforged.neoforge.common.util.Lazy.of(
                    () -> FeatureSorter.buildFeaturesPerStep(List.copyOf(now.possibleBiomes()), biome -> getter.apply(biome).features(), true));
            legacyconnector$indexedSource = now;
        }
    }
}
