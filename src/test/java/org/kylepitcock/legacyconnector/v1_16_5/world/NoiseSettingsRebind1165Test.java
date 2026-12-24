package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Settings a 1.16 mod builds in code borrow the built-in preset's router; held by a world's generator they must be writable in that world. */
class NoiseSettingsRebind1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void codeBuiltSettingsAreWrittenWithTheWorldsRouter() {
        NoiseGeneratorSettings code = NoiseSettings1165.nether(null, Blocks.STONE.defaultBlockState(), Blocks.WATER.defaultBlockState(), null);
        HolderLookup.Provider world = VanillaRegistries.createLookup(); // a registry set of its own, as a world's is
        var own = world.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.CAVES).value();
        assertNotSame(own.noiseRouter(), code.noiseRouter(), "built in code from the built-in preset");
        NoiseGeneratorSettings bound = NoiseSettings1165.rebind(code, world);
        // the world's holders: what its level.dat codec can write (the built-in ones are "not valid in current registry set")
        assertSame(own.noiseRouter(), bound.noiseRouter());
        assertSame(own.surfaceRule(), bound.surfaceRule());
        assertSame(bound, NoiseSettings1165.rebind(bound, world), "already the world's");
        assertEquals(code.defaultBlock(), bound.defaultBlock());
        assertEquals(code.defaultFluid(), bound.defaultFluid());
        assertEquals(code.noiseSettings(), bound.noiseSettings());
        assertEquals(NoiseSettings1165.bedrockFloorPosition(code), NoiseSettings1165.bedrockFloorPosition(bound));
    }
}
