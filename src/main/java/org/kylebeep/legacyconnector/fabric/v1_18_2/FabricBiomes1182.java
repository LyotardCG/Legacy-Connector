package org.kylebeep.legacyconnector.fabric.v1_18_2;

import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.kylebeep.legacyconnector.fabric.v1_19_2.FabricBiomes1192;
import org.kylebeep.legacyconnector.v1_18_2.world.BiomeCategory1182;
import org.kylebeep.legacyconnector.v1_18_2.world.structure.ConfiguredStructureFeature1182;

/** Biome selections of Fabric API 1.18.2 by the category a biome had, which 1.19 replaced by tags, and by configured structures. */
public final class FabricBiomes1182 {
    private FabricBiomes1182() {}

    /** {@code BiomeSelectors.categories(...)}. */
    public static Predicate<BiomeSelectionContext> categories(BiomeCategory1182... categories) {
        Set<BiomeCategory1182> wanted = Set.copyOf(java.util.Arrays.asList(categories));
        return context -> wanted.contains(BiomeCategory1182.of(context.getBiomeRegistryEntry()));
    }

    public static boolean validForBuiltInStructure(BiomeSelectionContext context, ConfiguredStructureFeature1182<?> structure) {
        return FabricBiomes1192.validForBuiltInStructure(context, structure);
    }

    public static Optional<ResourceKey<Structure>> getStructureKey(BiomeSelectionContext context, ConfiguredStructureFeature1182<?> structure) {
        return context.getStructureKey(structure);
    }
}
