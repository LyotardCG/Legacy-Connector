package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.TreeSet;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCommandBlock;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFlower;
import legacyconnector.v1_12_2.net.minecraft.block.material.EnumPushReaction;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityCommandBlock;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.HookEntity;
import testmod1122.MissingKinds1122;

/** The 1.12.2 block classes that were missing: a mod's subclass has the original's values and behaviour. */
class MissingKinds1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static MapColor colour(Block b) {
        return b.getMapColor(b.getDefaultState(), null, null);
    }

    /** The counts a block drops, over many tries. */
    private static TreeSet<Integer> counts(Block b, int fortune) {
        var seen = new TreeSet<Integer>();
        var random = new Random(1);
        for (int i = 0; i < 2000; i++) seen.add(b.quantityDroppedWithBonus(fortune, random));
        return seen;
    }

    private static void range(int from, int to, Block b, int fortune) {
        var seen = counts(b, fortune);
        assertEquals(from, seen.first(), b.getClass().getSimpleName());
        assertEquals(to, seen.last(), b.getClass().getSimpleName());
    }

    @Test
    void drops() {
        Block melon = new MissingKinds1122.Melon();
        range(3, 7, melon, 0);
        range(3, 9, melon, 3);
        assertSame(Items.MELON, melon.getItemDropped(melon.getDefaultState(), new Random(), 0));
        Block lantern = new MissingKinds1122.Lantern();
        range(2, 3, lantern, 0);
        range(2, 5, lantern, 3);
        Block ore = new MissingKinds1122.Ore();
        range(4, 5, ore, 0);
        range(4, 8, ore, 3);
        assertSame(Items.REDSTONE, ore.getItemDropped(ore.getDefaultState(), new Random(), 0));
        assertEquals(0, new MissingKinds1122.Command().quantityDropped(new Random()));
    }

    @Test
    void mapColours() {
        assertSame(MapColor.YELLOW, colour(new MissingKinds1122.Hay()));
        assertSame(MapColor.LIME, colour(new MissingKinds1122.Melon()));
        assertSame(MapColor.NETHERRACK, colour(new MissingKinds1122.Brick()));
        assertSame(MapColor.QUARTZ, colour(new MissingKinds1122.Lantern()));
        assertSame(MapColor.BROWN, colour(new MissingKinds1122.Sand()));
        assertSame(MapColor.BROWN, colour(new MissingKinds1122.Command()));
    }

    @Test
    void metadataComesBack() {
        Block stand = new MissingKinds1122.Stand();
        for (int meta = 0; meta < 8; meta++) assertEquals(meta, stand.getMetaFromState(stand.getStateFromMeta(meta)));
        Block glazed = new MissingKinds1122.Glazed();
        for (int meta = 0; meta < 4; meta++) assertEquals(meta, glazed.getMetaFromState(glazed.getStateFromMeta(meta)));
        Block command = new MissingKinds1122.Command();
        for (int meta = 0; meta < 6; meta++) {
            assertEquals(meta, command.getMetaFromState(command.getStateFromMeta(meta)));
            assertEquals(meta | 8, command.getMetaFromState(command.getStateFromMeta(meta | 8)));
        }
    }

    @Test
    void whatTheConstructorsSet() {
        Block glazed = new MissingKinds1122.Glazed();
        assertEquals("tile.glazedTerracottaLightBlue", glazed.getTranslationKey());
        assertSame(CreativeTabs.DECORATIONS, glazed.getCreativeTab());
        assertSame(EnumPushReaction.PUSH_ONLY, glazed.getPushReaction(glazed.getDefaultState()));
        assertEquals(1.4F, glazed.getBlockHardness(glazed.getDefaultState(), null, null));
        Block barrier = new MissingKinds1122.Barrier();
        assertEquals(-1.0F, barrier.getBlockHardness(barrier.getDefaultState(), null, null));
        assertFalse(barrier.isOpaqueCube(barrier.getDefaultState()));
        assertTrue(new MissingKinds1122.Ore().getTickRandomly());
        assertSame(BlockFlower.EnumFlowerColor.RED, new MissingKinds1122.Red().getBlockType());
        assertSame(BlockFlower.EnumFlowerColor.YELLOW, new MissingKinds1122.Yellow().getBlockType());
    }

    @Test
    void soulSandIsSunkIntoAndSlows() throws ReflectiveOperationException {
        Block sand = new MissingKinds1122.Sand();
        AxisAlignedBB box = sand.getCollisionBoundingBox(sand.getDefaultState(), null, null);
        assertEquals(0.875D, box.maxY);
        Entity walker = Allocated.of(HookEntity.class);
        Entity.mcc$set$motionX(walker, 1.0D);
        Entity.mcc$set$motionZ(walker, -2.0D);
        sand.onEntityCollision(null, null, sand.getDefaultState(), walker);
        assertEquals(0.4D, Entity.mcc$get$motionX(walker), 1.0E-9D);
        assertEquals(-0.8D, Entity.mcc$get$motionZ(walker), 1.0E-9D);
        Block nothing = new MissingKinds1122.Nothing();
        assertNull(nothing.getCollisionBoundingBox(nothing.getDefaultState(), null, null));
    }

    /** A chain runs on along the facing of each of the game's own chain blocks. */
    @Test
    void theGamesCommandBlocksSayWhereTheyFace() {
        for (Block b : new Block[] {Blocks.CHAIN_COMMAND_BLOCK, Blocks.REPEATING_COMMAND_BLOCK, Blocks.COMMAND_BLOCK}) {
            for (int meta = 0; meta < 6; meta++) {
                assertSame(EnumFacing.byIndex(meta), b.getStateFromMeta(meta).getValue(BlockCommandBlock.FACING), b.getRegistryName() + " " + meta);
                assertEquals(true, b.getStateFromMeta(meta | 8).getValue(BlockCommandBlock.CONDITIONAL));
            }
        }
        var placed = net.minecraft.world.level.block.Blocks.CHAIN_COMMAND_BLOCK.defaultBlockState()
                .setValue(net.minecraft.world.level.block.CommandBlock.FACING, net.minecraft.core.Direction.EAST);
        assertSame(EnumFacing.EAST, StatesBridge1122.toLegacy(placed).getValue(BlockCommandBlock.FACING));
    }

    @Test
    void theCommandBlockKeepsItsState() {
        var tile = new TileEntityCommandBlock();
        tile.setPowered(true);
        tile.setAuto(true);
        var tag = new NBTTagCompound();
        tag.setBoolean("powered", tile.isPowered());
        tag.setBoolean("auto", tile.isAuto());
        tag.setBoolean("conditionMet", true);
        var read = new TileEntityCommandBlock();
        read.readFromNBT(tag);
        assertTrue(read.isPowered());
        assertTrue(read.isAuto());
        assertTrue(read.isConditionMet());
        assertEquals(3, TileEntityCommandBlock.Mode.values().length);
    }
}
