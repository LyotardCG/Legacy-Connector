package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12's own biomes answer 1.12's names: mods choose biomes by the text of either (config lists, {@code getBiomeName().contains("Hills")}). */
class VanillaBiomeNames1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void displayAndRegistryNames() {
        assertEquals("Extreme Hills", Biomes.EXTREME_HILLS.getBiomeName());
        assertEquals("Mega Taiga", Biomes.REDWOOD_TAIGA.getBiomeName());
        assertEquals("Savanna M", Biomes.MUTATED_SAVANNA.getBiomeName());
        assertEquals("minecraft:ice_flats", Biomes.ICE_PLAINS.getRegistryName().toString());
        assertEquals("minecraft:extreme_hills", Biomes.EXTREME_HILLS.getRegistryName().toString());
        assertSame(Biomes.ICE_PLAINS, Registries1122.BIOMES.getValue(new ResourceLocation("minecraft", "ice_flats")));
        assertSame(Biomes.ICE_PLAINS, Registries1122.BIOMES.getValue(new ResourceLocation("minecraft", "ice_plains")), "the name of earlier builds");
    }

    @Test
    void theSixRenamedBiomesKeepTheirTypesAndModernBiomes() {
        for (Biome b : new Biome[] {Biomes.ICE_PLAINS, Biomes.BEACH, Biomes.COLD_TAIGA, Biomes.SAVANNA_PLATEAU, Biomes.EXTREME_HILLS_EDGE, Biomes.COLD_TAIGA_HILLS}) {
            assertNotNull(b.getRegistryName());
            assertFalse(BiomeDictionary.getTypes(b).isEmpty(), b.getBiomeName());
            assertFalse(BiomeBridge1122.modernIds(b).isEmpty(), b.getBiomeName());
        }
        assertEquals("beach", BiomeBridge1122.modernId(Biomes.BEACH).getPath());
    }
}
