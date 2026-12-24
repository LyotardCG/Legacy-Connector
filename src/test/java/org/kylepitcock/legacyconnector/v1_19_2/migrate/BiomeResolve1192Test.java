package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A biome object a mod built in code is not the registry's (that one was read from the data the layer wrote): it resolves by its registered id. */
class BiomeResolve1192Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Biome plains() {
        return VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value();
    }

    @Test
    void aCodeBiomeResolvesToTheEntryOfItsId() {
        ResourceKey<Biome> id = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("resolvetest", "code_biome"));
        MappedRegistry<Biome> registry = new MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
        Biome fromData = plains();
        net.minecraft.core.Registry.register(registry, id, fromData);
        Biome inCode = plains();
        WorldgenData1192.other(Registries.BIOME, id.location(), inCode);
        var holder = BiomeSources1192.resolve(registry, inCode);
        assertEquals(id, holder.unwrapKey().orElseThrow());
        assertTrue(holder.value() == fromData, "the registry's own object");
        assertTrue(BiomeSources1192.resolve(registry, plains()).unwrapKey().isEmpty(), "no registration names it: direct");
        // a search with the mod's own object (b == myBiome) matches the world's holder of that id
        assertTrue(BiomeSources1192.is(holder, inCode));
        assertTrue(BiomeSources1192.is(holder, fromData));
        assertTrue(!BiomeSources1192.is(holder, plains()), "another object of no registration");
        assertTrue(BiomeSources1192.legacyValue(holder) == inCode);
    }
}
