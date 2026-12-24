package org.kylepitcock.legacyconnector.v1_18_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Forge 36 posted the registry events after blocks and items by name: worldgen/block_placer_type and worldgen/decorator before worldgen/feature,
 * whose handlers configure features with the mod's decorators. The layer's registries for those two get their legacy event at that place, once.
 */
class ForgePlaceOrder1165Test {
    private static ResourceKey<? extends Registry<?>> layer(String path) {
        return ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("legacyconnector", path));
    }

    @Test
    void decoratorsAndBlockPlacersGoOutBeforeTheFeatureEventOnce() {
        Registry1182.FORGE_PLACE_POSTED.clear();
        try {
            assertEquals(List.of(), Registry1182.dueBefore(Registries.ITEM), "minecraft:item sorts before them");
            assertEquals(List.of(layer("block_placer_type_1171")), Registry1182.dueBefore(Registries.CARVER));
            assertEquals(List.of(layer("decorator_1171")), Registry1182.dueBefore(Registries.FEATURE));
            assertEquals(List.of(), Registry1182.dueBefore(Registries.FEATURE), "posted once");
            assertEquals(List.of(), Registry1182.dueBefore(layer("decorator_1171")), "its own event triggers nothing");
            Registry1182.FORGE_PLACE_POSTED.clear();
            assertEquals(List.of(layer("block_placer_type_1171"), layer("decorator_1171")), Registry1182.dueBefore(Registries.FEATURE),
                    "both at once, in Forge's order");
        } finally {
            Registry1182.FORGE_PLACE_POSTED.clear();
        }
    }
}
