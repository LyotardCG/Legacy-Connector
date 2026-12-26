package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which locations the game bakes, for a bakery that lists none of them because it loads models on demand. */
class ModelBakeryCompatTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static boolean bakes(String id, String variant) {
        return ModelBakeryCompat.bakes(new ModelResourceLocation(ResourceLocation.parse(id), variant));
    }

    @Test
    void registeredItemsAndExistingBlockStates() {
        assertTrue(bakes("minecraft:stick", "inventory"));
        assertTrue(bakes("minecraft:stone", ""));
        assertTrue(bakes("minecraft:oak_log", "axis=x"));
    }

    @Test
    void nothingElse() {
        assertFalse(bakes("mod:absent", "inventory"));
        assertFalse(bakes("mod:absent", ""));
        assertFalse(bakes("minecraft:oak_log", "axis=w"));
        assertFalse(bakes("minecraft:stick", "standalone"));
    }
}
