package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;
import legacyconnector.v1_6_4.facade.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge's static biome lists of WorldType (1.4 to 1.6.4), which mods walk while they load. */
class WorldTypeBaseBiomes164Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void theListsHoldTheOverworldBiomesOfTheirVersion() {
        BiomeGenBase[] eleven = {BiomeGenBase.desert, BiomeGenBase.forest, BiomeGenBase.extremeHills, BiomeGenBase.swampland, BiomeGenBase.plains, BiomeGenBase.taiga};
        BiomeGenBase[] twelve = java.util.Arrays.copyOf(eleven, 7);
        twelve[6] = BiomeGenBase.jungle;
        assertArrayEquals(eleven, WorldType.mcc$get$base11Biomes());
        assertArrayEquals(twelve, WorldType.mcc$get$base12Biomes());
    }
}
