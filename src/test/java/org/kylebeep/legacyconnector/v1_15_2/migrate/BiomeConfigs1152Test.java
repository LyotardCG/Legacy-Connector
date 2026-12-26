package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.world.PlainFlowers1165;

/** The BiomeDefaultFeatures configurations of 1.15 (rows of forward/1.15.2/mc-fields.tsv), against the values in 1.15.2's bytecode. */
class BiomeConfigs1152Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Block first(BlockStateProvider provider) {
        return provider.getState(RandomSource.create(1L), BlockPos.ZERO).getBlock();
    }

    @Test
    void everyRowOfTheTableIsBuilt() throws Exception {
        int rows = 0;
        for (String line : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.15.2/mc-fields.tsv"))) {
            if (!line.contains("/BiomeConfigs1152.") || line.startsWith("#")) continue;
            String[] c = line.split("\t");
            var helper = BiomeConfigs1152.class.getMethod(c[5].substring(c[5].lastIndexOf('.') + 1), String.class);
            assertEquals(c[2], helper.getReturnType().descriptorString(), c[1]);
            Object made = helper.invoke(null, c[1]);
            assertNotNull(made, c[1]);
            assertSame(made, helper.invoke(null, c[1]), c[1] + " is one object");
            rows++;
        }
        assertEquals(59, rows);
    }

    @Test
    void treesHaveTheirHeightsAndBees() {
        LegacySmallTree1152 birch = BiomeConfigs1152.smallTree("SUPER_BIRCH_TREE_WITH_BEES_0002_CONFIG");
        assertEquals(5, birch.baseHeight);
        assertEquals(2, birch.heightRandA);
        assertEquals(6, birch.heightRandB);
        assertInstanceOf(BeehiveDecorator.class, birch.decorators.get(0));
        assertSame(Blocks.BIRCH_LOG, first(birch.trunkProvider));
        assertEquals(1, BiomeConfigs1152.smallTree("SWAMP_TREE_CONFIG").maxWaterDepth);
        assertEquals(3, BiomeConfigs1152.smallTree("JUNGLE_TREE_CONFIG").decorators.size());
        assertTrue(BiomeConfigs1152.smallTree("JUNGLE_TREE_NOVINE_CONFIG").decorators.isEmpty());
        assertEquals(3, BiomeConfigs1152.megaTree("MEGA_PINE_TREE_CONFIG").crownHeight);
        assertEquals(13, BiomeConfigs1152.megaTree("MEGA_SPRUCE_TREE_CONFIG").crownHeight);
        assertSame(Blocks.OAK_LEAVES, first(BiomeConfigs1152.bush("JUNGLE_BUSH_CONFIG").foliageProvider));
    }

    @Test
    void patchesPilesAndMushrooms() {
        var melon = BiomeConfigs1152.patch("MELON_CONFIG");
        assertTrue(melon.canReplace);
        assertFalse(melon.project);
        assertEquals(Set.of(Blocks.GRASS_BLOCK), melon.whitelist);
        assertEquals(64, melon.tries);
        assertEquals(10, BiomeConfigs1152.patch("WATERLILLY_CONFIG").tries);
        assertTrue(BiomeConfigs1152.patch("WATERLILLY_CONFIG").project);
        assertSame(Blocks.BROWN_MUSHROOM, first(BiomeConfigs1152.patch("BROWN_MUSHROOM_CONFIG").stateProvider));
        var red = BiomeConfigs1152.mushroom("HUGE_RED_MUSHROOM_CONFIG");
        assertEquals(2, red.foliageRadius);
        assertFalse(red.capProvider.getState(RandomSource.create(1L), BlockPos.ZERO).getValue(HugeMushroomBlock.DOWN));
        assertEquals(3, BiomeConfigs1152.mushroom("HUGE_BROWN_MUSHROOM_CONFIG").foliageRadius);
        assertFalse(BiomeConfigs1152.spring("OPEN_NETHER_SPRING_CONFIG").requiresBlockBelow);
        assertTrue(BiomeConfigs1152.spring("WATER_SPRING_CONFIG").requiresBlockBelow);
    }

    @Test
    void plainFlowersFollowTheNoise() {
        Set<Block> seen = new HashSet<>();
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 4000; i++) seen.add(PlainFlowers1165.INSTANCE.getState(random, new BlockPos(i * 37, 64, i * 91)).getBlock());
        assertTrue(seen.contains(Blocks.DANDELION) && seen.contains(Blocks.CORNFLOWER) && seen.contains(Blocks.RED_TULIP), seen.toString());
        assertEquals(9, seen.size());
    }
}
