package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/** The item and block fields of a Tinkers' Construct 1.12.2 whose content does not run. Blocks 1.12.2 never had play the other Tinkers. */
class Content1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A block with a kind (its item's metadata) and a facing, as the original's seared blocks and drains are. */
    public static class Kinds extends Block {
        static final PropertyInteger KIND = PropertyInteger.create("kind", 0, 2);
        static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

        public Kinds() {
            super(Material.ROCK);
            setDefaultState(getBlockState().getBaseState().withProperty(KIND, 0).withProperty(FACING, EnumFacing.NORTH));
        }

        @Override
        public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, new IProperty[] {KIND, FACING});
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(KIND) | (state.getValue(FACING).getHorizontalIndex() << 2);
        }

        @Override
        public int damageDropped(IBlockState state) {
            return state.getValue(KIND);
        }
    }

    public static class Glow extends Kinds {}

    static class Commons {
        public static ItemStack matReinforcement, matMendingMoss = ItemStack.EMPTY, bacon, searedBrick;
        public static Glow blockGlow;
        public static Block blockClearGlass;
    }

    static class Smeltery {
        public static Kinds searedBlock, searedTank, castingBlock;
    }

    /** Knows these names; a block is the item's. */
    private static Content1122.Source source(Map<String, Item> known) {
        return new Content1122.Source() {
            @Override
            public net.minecraft.world.item.ItemStack stack(String name) {
                Item i = known.get(name);
                return i == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(i);
            }

            @Override
            public BlockState state(String name) {
                return known.get(name) instanceof net.minecraft.world.item.BlockItem b ? b.getBlock().defaultBlockState() : null;
            }
        };
    }

    private static Content1122.BlockField field(String name) {
        return Content1122.BLOCKS.stream().filter(f -> f.field().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void itemFieldsAreStacksOfTheRunningModsItems() throws Exception {
        ItemStack own = new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.STICK);
        Commons.searedBrick = own;
        Commons.matReinforcement = null;
        var known = source(Map.of("obsidian_reinforcement", Items.ECHO_SHARD, "seared_brick", Items.BRICK, "tools.TinkerTools.materials:6", Items.GLOW_BERRIES));
        assertEquals(1, Content1122.items(Commons.class, known, true));
        assertSame(Items.ECHO_SHARD, Stacks1122.toModern(Commons.matReinforcement).getItem());
        assertSame(own, Commons.searedBrick, "what the original's code made stays");
        assertTrue(Commons.matMendingMoss.isEmpty(), "a native Tinkers has no moss");
        assertNull(Commons.bacon, "an item the running mod does not have");
        // the stack in a player's hand is the same item to the add-on
        assertSame(Commons.matReinforcement.getItem(), Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(Items.ECHO_SHARD)).getItem());

        assertEquals(1, Content1122.items(Commons.class, known, false), "by 1.7.10's names");
        assertSame(Items.GLOW_BERRIES, Stacks1122.toModern(Commons.matMendingMoss).getItem());
    }

    @Test
    void aBlocksMetadataAreTheRunningModsItemsBothWays() throws Exception {
        assertTrue(Content1122.block(Smeltery.class, field("searedBlock"),
                source(Map.of("seared_stone", Items.POLISHED_TUFF, "seared_bricks", Items.TUFF_BRICKS)), true));
        Kinds block = Smeltery.searedBlock;
        assertSame(Items.POLISHED_TUFF, Stacks1122.toModern(new ItemStack(block, 1, 0)).getItem());
        assertSame(Items.TUFF_BRICKS, Stacks1122.toModern(new ItemStack(block, 1, 3)).getItem());
        ItemStack held = Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(Items.TUFF_BRICKS, 5));
        assertSame(new ItemStack(block).getItem(), held.getItem());
        assertEquals(3, held.getMetadata());
        assertEquals(5, held.getCount());
        assertFalse(Content1122.block(Smeltery.class, field("searedBlock"), source(Map.of()), true), "made once");
        assertSame(block, Smeltery.searedBlock);
    }

    @Test
    void aBlockTheRunningModDoesNotHaveStaysNullButTheGlowDoesNot() throws Exception {
        assertFalse(Content1122.block(Smeltery.class, field("searedTank"), source(Map.of()), true));
        assertNull(Smeltery.searedTank, "add-ons test it for null");
        assertFalse(Content1122.block(Commons.class, field("blockGlow"), source(Map.of()), false));
        assertNotNull(Commons.blockGlow, "its addGlow is called on every tick");
        assertTrue(new ItemStack(Commons.blockGlow).isEmpty());
    }

    @Test
    void aFieldOfNoClassOfItsOwnIsTheBlockOfTheWorld() throws Exception {
        assertTrue(Content1122.block(Commons.class, field("blockClearGlass"), source(Map.of("clear_glass", Items.TINTED_GLASS)), true));
        assertSame(StatesBridge1122.legacyBlock(net.minecraft.world.level.block.Blocks.TINTED_GLASS.defaultBlockState()), Commons.blockClearGlass);
        assertSame(Items.TINTED_GLASS, Stacks1122.toModern(new ItemStack(Commons.blockClearGlass)).getItem());
    }

    @Test
    void aStateIsPlacedAsTheBlockOfItsMetadataTurnedTheSameWay() {
        Kinds block = new Kinds();
        var pot = net.minecraft.world.level.block.Blocks.DECORATED_POT.defaultBlockState();
        var tuff = net.minecraft.world.level.block.Blocks.CHISELED_TUFF.defaultBlockState();
        StatesBridge1122.bindStates(block, Map.of(0, tuff, 1, pot));
        IBlockState state = block.getDefaultState().withProperty(Kinds.FACING, EnumFacing.WEST);
        assertSame(tuff, StatesBridge1122.toModern(state));
        assertSame(pot.setValue(BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.WEST), StatesBridge1122.toModern(state.withProperty(Kinds.KIND, 1)));
    }

    @Test
    void everyBlockHasAsManyNamesInBothVersions() {
        for (var f : Content1122.BLOCKS) {
            if (!f.in1710().isEmpty()) assertEquals(f.in1710().size(), f.inNative().size(), f.field());
            for (String name : f.in1710()) assertTrue(Content1122.meta(name) >= 0, name);
        }
        for (var f : Content1122.ITEMS) assertTrue(f.in1710() == null || Content1122.meta(f.in1710()) >= 0, f.field());
        assertEquals(List.of("smeltery.TinkerSmeltery.searedBlock:0", "smeltery.TinkerSmeltery.searedBlock:2"), field("castingBlock").in1710());
    }

    /** The running mod has one of the original's kinds only: the item is still one with kinds, or the others' metadata would mean that one. */
    @Test
    void aBlockWithOneKnownKindKeepsItsSubtypes() throws Exception {
        assertTrue(Content1122.block(Smeltery.class, field("castingBlock"), source(Map.of("seared_table", Items.POLISHED_TUFF)), true));
        assertTrue(new ItemStack(Smeltery.castingBlock).getItem().getHasSubtypes());
    }
}
