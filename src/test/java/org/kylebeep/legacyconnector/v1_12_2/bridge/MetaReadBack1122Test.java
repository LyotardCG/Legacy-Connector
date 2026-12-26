package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.12 kept a block's state object in the world, so a getStateFromMeta that does not read back what getMetaFromState wrote only showed after a
 * reload; the layer reads every state through the metadata, so such a metadata answers with the valid state that writes it.
 */
class MetaReadBack1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    static final PropertyDirection FACING = PropertyDirection.create("facing");
    static final PropertyBool POWERED = PropertyBool.create("powered");

    /** A relay storing {@code facing | 8} when powered, read back with {@code byIndex(meta)} ({@code meta % 6}): powered metas 8-13 turn. */
    static class Relay extends Block {
        Relay() {
            super(Material.ROCK);
        }

        @Override
        public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, FACING, POWERED);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta)).withProperty(POWERED, (meta & 8) != 0);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? 8 : 0);
        }
    }

    /** A block whose metadata round-trips: every read is the mod's own. */
    static class Pillar extends Block {
        Pillar() {
            super(Material.ROCK);
        }

        @Override
        public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, FACING);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta));
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(FACING).getIndex();
        }
    }

    static final PropertyBool BOOK = PropertyBool.create("has_book");

    /** A block whose two directions are swapped: {@code true} writes 0, a metadata other than 0 reads {@code true}. */
    static class Inverted extends Block {
        Inverted() {
            super(Material.ROCK);
        }

        @Override
        public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, BOOK);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(BOOK, meta != 0);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(BOOK) ? 0 : 1;
        }

        @Override
        public boolean hasTileEntity(IBlockState state) {
            return state.getValue(BOOK);
        }
    }

    /** The host and the self test ask hasTileEntity of this state, not of the raw getStateFromMeta. */
    @Test void anInvertedPairHasItsTileEntityAtTheMetadataThatWroteIt() {
        Inverted block = new Inverted();
        assertTrue(block.hasTileEntity(StatesBridge1122.stateOfMeta(block, 0)));
        assertFalse(block.hasTileEntity(StatesBridge1122.stateOfMeta(block, 1)));
    }

    @Test void everyRelayStateComesBackFromItsMetadata() {
        Relay relay = new Relay();
        for (IBlockState state : relay.getBlockState().getValidStates()) {
            IBlockState read = StatesBridge1122.stateOfMeta(relay, relay.getMetaFromState(state));
            assertEquals(state.getValue(FACING), read.getValue(FACING), "facing of " + state);
            assertEquals(state.getValue(POWERED), read.getValue(POWERED), "powered of " + state);
            assertTrue(StatesBridge1122.metaHolds(state), state.toString());
        }
    }

    @Test void aPoweredDownRelayStaysDown() {
        Relay relay = new Relay();
        IBlockState read = StatesBridge1122.stateOfMeta(relay, 8);
        assertSame(EnumFacing.DOWN, read.getValue(FACING));
        assertEquals(Boolean.TRUE, read.getValue(POWERED));
    }

    @Test void aMetadataNoStateWritesKeepsTheModsAnswer() {
        Relay relay = new Relay();
        // 6, 7, 14 and 15 are written by no state: the mod's getStateFromMeta answers as before
        assertEquals(relay.getStateFromMeta(7), StatesBridge1122.stateOfMeta(relay, 7));
    }

    @Test void aBlockThatRoundTripsNeedsNoCorrection() {
        Pillar pillar = new Pillar();
        assertEquals(0, StatesBridge1122.metaFixes(pillar).length);
    }
}
