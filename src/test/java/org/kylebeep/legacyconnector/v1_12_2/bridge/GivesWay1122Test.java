package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12.2's {@code Block.canPlaceBlockAt} asked the block that stands there ({@code isReplaceable}): a box with a block in it gives way while it is opened. */
class GivesWay1122Test {
    static final class Box extends Block {
        boolean opening;

        Box() {
            super(Material.CLOTH);
        }

        @Override
        public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
            return opening;
        }
    }

    private static final class Holding extends World {
        final BlockState state;

        Holding(BlockState state) {
            super((LevelAccessor) null);
            this.state = state;
        }

        @Override
        public BlockState mcc$state(net.minecraft.core.BlockPos p) {
            return state;
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return StatesBridge1122.toLegacy(state);
        }
    }

    @BeforeAll
    static void boot() throws Exception {
        RegistryOverride1122Test.bootstrap();
    }

    @AfterAll
    static void freezeAgain() {
        RegistryOverride1122Test.freezeAgain();
    }

    @Test
    void theBlockThatStandsThereIsAsked() {
        Box box = new Box();
        box.setRegistryName(new ResourceLocation("lcgivesway", "box"));
        Registries1122.BLOCKS.register(box);
        World world = new Holding(BlockBridge1122.modern(box).defaultBlockState());
        Block inside = legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE;
        assertFalse(inside.canPlaceBlockAt(world, BlockPos.ORIGIN));
        box.opening = true;
        assertTrue(inside.canPlaceBlockAt(world, BlockPos.ORIGIN));
    }

    @Test
    void theGamesOwnAnswerAsBefore() {
        Block inside = legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE;
        assertTrue(inside.canPlaceBlockAt(new Holding(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()), BlockPos.ORIGIN));
        assertFalse(inside.canPlaceBlockAt(new Holding(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState()), BlockPos.ORIGIN));
    }
}
