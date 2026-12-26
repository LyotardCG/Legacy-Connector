package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.LeaveVineDecorator;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.material.FluidState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a tree of 1.15 to 1.17 remembers of the ground it may stand on. Where it then grows needs a world (scenario). */
class TreeGround1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static TreeConfiguration.TreeConfigurationBuilder oak() {
        return new TreeConfiguration.TreeConfigurationBuilder(BlockStateProvider.simple(Blocks.OAK_LOG), new StraightTrunkPlacer(4, 2, 0),
                BlockStateProvider.simple(Blocks.OAK_LEAVES), new BlobFoliagePlacer(net.minecraft.util.valueproviders.ConstantInt.of(2),
                net.minecraft.util.valueproviders.ConstantInt.of(0), 3), new TwoLayersFeatureSize(1, 0, 1));
    }

    @Test
    void theBuilderOf116GivesTheTreeItsRule() {
        TreeGround1165 plain = TreeGround1165.of(TreeGround1165.build(oak()));
        assertEquals(Optional.of(Heightmap.Types.OCEAN_FLOOR), plain.heightmap);
        assertEquals(0, plain.maxWaterDepth);

        var builder = oak().decorators(List.of(new LeaveVineDecorator(0.25F)));
        TreeConfiguration set = TreeGround1165.build(TreeGround1165.maxWaterDepth(TreeGround1165.heightmap(builder, Heightmap.Types.MOTION_BLOCKING), 3));
        TreeGround1165 ground = TreeGround1165.of(set);
        assertEquals(Optional.of(Heightmap.Types.MOTION_BLOCKING), ground.heightmap);
        assertEquals(3, ground.maxWaterDepth);
        assertEquals(2, set.decorators.size(), "the tree's own decorators stay");
    }

    @Test
    void theBuilderOf117KeepsTheSapling() {
        BlockStateProvider birch = BlockStateProvider.simple(Blocks.BIRCH_SAPLING);
        var builder = oak();
        TreeGround1165.sapling(builder, birch);
        TreeConfiguration tree = TreeGround1165.build1171(builder);
        assertSame(birch, TreeGround1165.of(tree).sapling.orElseThrow());
        assertSame(birch, TreeGround1165.saplingProvider(tree));
        assertNull(TreeGround1165.of(oak().build()), "a tree of the game or of a newer mod has no rule");
    }

    /** 1.16's flag on the configuration, and a grower's for as long as it grows. */
    @Test
    void grownFromASapling() {
        var builder = oak();
        TreeConfiguration one = TreeGround1165.build(builder), other = TreeGround1165.build(builder);
        assertNotSame(TreeGround1165.of(one), TreeGround1165.of(other));
        TreeGround1165.setFromSapling(one, true);
        assertTrue(TreeGround1165.fromSapling(one));
        assertFalse(TreeGround1165.fromSapling(other));
        assertTrue(TreeGround1165.growing(() -> TreeGround1165.fromSapling(other)));
        assertFalse(TreeGround1165.fromSapling(other));
    }

    @Test
    void theRuleIsWrittenAndRead() throws Exception {
        var field = TreeGround1165.class.getDeclaredField("CODEC");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var codec = ((MapCodec<TreeGround1165>) field.get(null)).codec();
        // as the loader writes them (Worldgen1165.ground)
        for (String json : new String[] {"{\"heightmap\":\"MOTION_BLOCKING_NO_LEAVES\",\"max_water_depth\":2}",
                "{\"sapling_provider\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:birch_sapling\",\"Properties\":{\"stage\":\"0\"}}}}"}) {
            TreeGround1165 read = codec.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
            assertEquals(JsonParser.parseString(json), codec.encodeStart(JsonOps.INSTANCE, read).getOrThrow());
        }
    }

    @Test
    void theTrunkLeavesDirtButNotGrassOrMycelium() {
        TreeConfiguration old = TreeGround1165.build(oak());
        assertTrue(TreeGround1165.keepsGround(old, on(Blocks.PODZOL), BlockPos.ZERO));
        assertFalse(TreeGround1165.keepsGround(old, on(Blocks.GRASS_BLOCK), BlockPos.ZERO));
        assertFalse(TreeGround1165.keepsGround(old, on(Blocks.MYCELIUM), BlockPos.ZERO));
        assertFalse(TreeGround1165.keepsGround(oak().build(), on(Blocks.PODZOL), BlockPos.ZERO));
    }

    private static LevelSimulatedReader on(Block block) {
        return new LevelSimulatedReader() {
            @Override
            public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> test) {
                return test.test(block.defaultBlockState());
            }

            @Override
            public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> test) {
                return test.test(block.defaultBlockState().getFluidState());
            }

            @Override
            public <T extends BlockEntity> Optional<T> getBlockEntity(BlockPos pos, BlockEntityType<T> type) {
                return Optional.empty();
            }

            @Override
            public BlockPos getHeightmapPos(Heightmap.Types type, BlockPos pos) {
                return pos;
            }
        };
    }
}
