package org.kylebeep.legacyconnector.fabric.v1_16_5;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric API 1.16.5's biome modifications named a <em>configured</em> feature; since 1.18 a biome holds placed features, and the descriptors are the same
 * ({@code ResourceKey}), so the old key reached the placed feature registry and ended the start. The key is turned into that of the placed feature the
 * layer writes for every configured feature such a mod registers ({@code WorldgenData1192}: its decoration, then the biome check, as for a Forge mod's
 * {@code addFeature}). A feature that has none (one of the game's own of 1.16, or one that could not be written) is left out and named once.
 */
public final class FabricBiomes1165 {
    private FabricBiomes1165() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Fabric");
    private static final Set<ResourceLocation> UNKNOWN = ConcurrentHashMap.newKeySet();

    /** {@code BiomeModifications.addFeature(selector, step, configuredFeatureKey)}. */
    public static void addFeature(Predicate<BiomeSelectionContext> selector, GenerationStep.Decoration step, ResourceKey<?> key) {
        BiomeModifications.create(key.location()).add(ModificationPhase.ADDITIONS, selector,
                context -> addFeature(context.getGenerationSettings(), step, key));
    }

    public static void addFeature(BiomeModificationContext.GenerationSettingsContext context, GenerationStep.Decoration step, ResourceKey<?> key) {
        try {
            context.addFeature(step, placedKey(key));
        } catch (IllegalStateException | IllegalArgumentException e) {
            left(key, e);
        }
    }

    public static boolean removeFeature(BiomeModificationContext.GenerationSettingsContext context, GenerationStep.Decoration step, ResourceKey<?> key) {
        try {
            return context.removeFeature(step, placedKey(key));
        } catch (IllegalStateException | IllegalArgumentException e) {
            left(key, e);
            return false;
        }
    }

    public static boolean removeFeature(BiomeModificationContext.GenerationSettingsContext context, ResourceKey<?> key) {
        try {
            return context.removeFeature(placedKey(key));
        } catch (IllegalStateException | IllegalArgumentException e) {
            left(key, e);
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    static ResourceKey<PlacedFeature> placedKey(ResourceKey<?> key) {
        return key.isFor(Registries.CONFIGURED_FEATURE) ? ResourceKey.create(Registries.PLACED_FEATURE, key.location()) : (ResourceKey<PlacedFeature>) key;
    }

    private static void left(ResourceKey<?> key, RuntimeException e) {
        if (UNKNOWN.add(key.location())) LOG.warn("A biome modification names a feature there is no placed feature of; it is left out: {}", key.location(), e);
    }
}
