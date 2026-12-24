package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.stateproviders.NoiseProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** r21 rows: 1.16 NoiseGeneratorSettings presets and constructor, FOREST_FLOWER_PROVIDER. */
class NoisePresets1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void presetsAreTheGamesSettingsOfThatKind() {
        assertSame(NoiseSettings1165.preset(NoiseGeneratorSettings.OVERWORLD), NoiseSettings1165.overworld(null, false, null));
        assertSame(NoiseSettings1165.preset(NoiseGeneratorSettings.AMPLIFIED), NoiseSettings1165.overworld(null, true, null));
        NoiseGeneratorSettings nether = NoiseSettings1165.nether(null, Blocks.NETHERRACK.defaultBlockState(), Blocks.LAVA.defaultBlockState(), null);
        assertSame(NoiseSettings1165.preset(NoiseGeneratorSettings.NETHER), nether, "vanilla's blocks: the preset itself");
        NoiseGeneratorSettings caves = NoiseSettings1165.nether(null, Blocks.STONE.defaultBlockState(), Blocks.WATER.defaultBlockState(), null);
        assertSame(NoiseSettings1165.preset(NoiseGeneratorSettings.CAVES).noiseRouter(), caves.noiseRouter(), "1.16's caves: stone and water");
        NoiseGeneratorSettings end = NoiseSettings1165.end(null, Blocks.OBSIDIAN.defaultBlockState(), Blocks.AIR.defaultBlockState(), null, true, true);
        assertSame(NoiseSettings1165.preset(NoiseGeneratorSettings.END).noiseRouter(), end.noiseRouter());
        assertEquals(Blocks.OBSIDIAN.defaultBlockState(), end.defaultBlock(), "the mod's block");
    }

    @Test
    void theConstructorKeepsTheModsValuesWithTheRouterOfItsKind() {
        var island = NoiseSettings1165.create(128, NoiseSettings1165.END.sampling(), NoiseSettings1165.END.topSlide(), NoiseSettings1165.END.bottomSlide(),
                2, 1, 0, 0, true, false, true, false);
        NoiseGeneratorSettings made = NoiseSettings1165.create(null, island, Blocks.END_STONE.defaultBlockState(), Blocks.AIR.defaultBlockState(), -10, -10,
                0, true);
        assertSame(island, made.noiseSettings());
        assertSame(NoiseSettings1165.preset(NoiseGeneratorSettings.END).noiseRouter(), made.noiseRouter(), "island noise: the end's router");
        assertEquals(0, made.seaLevel());
        assertEquals(true, made.disableMobGeneration());
        assertEquals(-10, NoiseSettings1165.bedrockRoofPosition(made));
        assertEquals(-10, NoiseSettings1165.bedrockFloorPosition(made));
    }

    @Test
    void forestFlowerTypeIsAUnitOfTheFlowerForestProvider() {
        assertInstanceOf(NoiseProvider.class, ForestFlowerProvider1165.provider());
        var encoded = ForestFlowerProvider1165.TYPE.codec().codec().encodeStart(JsonOps.INSTANCE, ForestFlowerProvider1165.provider()).getOrThrow();
        assertSame(ForestFlowerProvider1165.provider(), ForestFlowerProvider1165.TYPE.codec().codec().parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }
}
