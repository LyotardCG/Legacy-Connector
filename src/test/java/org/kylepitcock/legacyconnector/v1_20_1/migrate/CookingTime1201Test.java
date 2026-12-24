package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code SimpleCookingSerializer.defaultCookingTime} read back through the serializer's codec (Round6Compat). */
class CookingTime1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void vanillaSerializersAnswerTheirDefaults() {
        assertEquals(200, Round6Compat.defaultCookingTime((SimpleCookingSerializer<?>) RecipeSerializer.SMELTING_RECIPE));
        assertEquals(100, Round6Compat.defaultCookingTime((SimpleCookingSerializer<?>) RecipeSerializer.BLASTING_RECIPE));
        assertEquals(100, Round6Compat.defaultCookingTime((SimpleCookingSerializer<?>) RecipeSerializer.SMOKING_RECIPE));
        assertEquals(100, Round6Compat.defaultCookingTime((SimpleCookingSerializer<?>) RecipeSerializer.CAMPFIRE_COOKING_RECIPE));
    }
}
