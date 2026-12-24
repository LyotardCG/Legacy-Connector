package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.levelgen.GenerationStep;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.18.2's {@code BiomeSource.featuresPerStep()}: the per-step feature lists of the source's biomes, built once per source. */
class WorldMembers1182Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void featuresPerStepListsTheBiomesFeaturesByStep() {
        var plains = net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        FixedBiomeSource source = new FixedBiomeSource(plains);
        List<FeatureSorter.StepFeatureData> steps = WorldMembers1182.featuresPerStep(source);
        int ores = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        assertTrue(steps.size() > ores, "a list per step up to the ores: " + steps.size());
        var oreStep = steps.get(ores);
        var plainsOres = plains.value().getGenerationSettings().features().get(ores);
        assertEquals(plainsOres.size(), oreStep.features().size());
        // each feature's index in its step (Mekanism's retrogen reads indexMapping to place its ores in vanilla's order)
        var first = plainsOres.iterator().next().value();
        assertEquals(oreStep.features().indexOf(first), oreStep.indexMapping().applyAsInt(first));
        assertSame(steps, WorldMembers1182.featuresPerStep(source), "built once per source");
    }

    /** 1.18.2's {@code NoteBlockInstrument.byState}: wood plays the bass, stone the bass drum, sand the snare, anything else the harp. */
    @Test
    void noteInstrumentAnswersWhat18sMaterialTableDid() {
        assertEquals(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS,
                WorldMembers1182.noteInstrument(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState()));
        assertEquals(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM,
                WorldMembers1182.noteInstrument(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
        assertEquals(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.SNARE,
                WorldMembers1182.noteInstrument(net.minecraft.world.level.block.Blocks.SAND.defaultBlockState()));
        assertEquals(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.HARP,
                WorldMembers1182.noteInstrument(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState()));
    }

    /**
     * 1.18.2's {@code new LevelChunkSection(sectionY, ...)}: a 1.21.1 section with those containers. The bottom y is kept by the section's mixin
     * ({@code SectionBottoms.Holder}), which unit tests do not apply: here the section has none, and in a game it answers -48.
     */
    @Test
    void sectionKeepsItsHeight() {
        // the biome container is only stored: the block-state container stands in for it here
        var states = new net.minecraft.world.level.chunk.PalettedContainer<>(net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY,
                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.world.level.chunk.PalettedContainer.Strategy.SECTION_STATES);
        var section = WorldMembers1182.newSection(-3, states, states);
        assertSame(states, section.getStates());
        assertEquals(Integer.MIN_VALUE, org.kylepitcock.legacyconnector.core.SectionBottoms.get(section), "no mixin in unit tests");
    }
}
