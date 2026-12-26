package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityHopper;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityPiston;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProviderHell;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;
import testmod1710.OwnVanillaKinds1710;

/** A mod's hopper, piston, cocoa pod, ice and glass do what 1.7.10's classes did, without a line of their own. */
class OwnVanillaKinds1710Test {
    private GridWorld1710 world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
        world.rand = new Random(7);
        provider(new WorldProviderSurface());
    }

    private void provider(WorldProvider provider) throws Exception {
        Allocated.set(world, World.class, "mcc$provider", provider);
    }

    private TileEntityHopper hopper(OwnVanillaKinds1710.Funnel block, int y, int meta) {
        world.setBlock(0, y, 0, block, meta, 3);
        var tile = (TileEntityHopper) block.createNewTileEntity(world, meta);
        world.setTileEntity(0, y, 0, tile);
        return tile;
    }

    @Test
    void aHopperPassesOneItemDownEveryEightTicks() {
        var block = new OwnVanillaKinds1710.Funnel();
        var top = hopper(block, 65, 0);
        var low = hopper(block, 64, 0);
        top.setInventorySlotContents(2, new ItemStack(Items.dye, 3, 3));
        top.updateEntity();
        assertEquals(2, top.getStackInSlot(2).mcc$count());
        assertEquals(1, low.getStackInSlot(0).mcc$count());
        assertEquals(3, low.getStackInSlot(0).getItemDamage());
        for (int i = 0; i < 7; i++) top.updateEntity();
        assertEquals(2, top.getStackInSlot(2).mcc$count());
        top.updateEntity();
        assertEquals(1, top.getStackInSlot(2).mcc$count());
    }

    @Test
    void aHopperTakesFromAboveAndStopsWhilePowered() {
        var block = new OwnVanillaKinds1710.Funnel();
        var top = hopper(block, 65, 8);
        var low = hopper(block, 64, 2);
        top.setInventorySlotContents(0, new ItemStack(Items.dye, 5, 1));
        world.powered = true;
        block.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(10, world.getBlockMetadata(0, 64, 0));
        low.blockMetadata = -1;
        low.updateEntity();
        assertNull(low.getStackInSlot(0));
        world.powered = false;
        block.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(2, world.getBlockMetadata(0, 64, 0));
        low.blockMetadata = -1;
        low.updateEntity();
        assertEquals(1, low.getStackInSlot(0).mcc$count());
        assertEquals(4, top.getStackInSlot(0).mcc$count());
    }

    @Test
    void aHopperIsABowl() {
        var block = new OwnVanillaKinds1710.Funnel();
        List<Object> boxes = new ArrayList<>();
        block.addCollisionBoxesToList(world, 0, 64, 0, AxisAlignedBB.getBoundingBox(0, 64, 0, 1, 65, 1), boxes, null);
        assertEquals(5, boxes.size());
        assertEquals(64.625, ((AxisAlignedBB) boxes.get(0)).maxY);
        assertEquals(0.875, ((AxisAlignedBB) boxes.get(3)).minX);
        assertEquals(38, block.getRenderType());
        assertEquals("hopper", block.getItemIconName());
        assertTrue(block.hasComparatorInputOverride());
    }

    @Test
    void aPistonPushesAndPulls() {
        var piston = new OwnVanillaKinds1710.Piston(true);
        world.setBlock(0, 64, 0, piston, 5, 3);
        world.setBlock(1, 64, 0, Blocks.dirt, 0, 3);
        world.powered = true;
        piston.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(List.of("event 0 5"), world.log);
        assertTrue(piston.onBlockEventReceived(world, 0, 64, 0, 0, 5));
        assertEquals(13, world.getBlockMetadata(0, 64, 0));
        assertTrue(world.log.contains("tile.piston.out 0.5"));
        assertSame(Blocks.piston_extension, world.getBlock(1, 64, 0));
        assertSame(Blocks.piston_extension, world.getBlock(2, 64, 0));
        assertSame(Blocks.dirt, ((TileEntityPiston) world.getTileEntity(2, 64, 0)).getStoredBlockID());
        assertSame(Blocks.piston_head, ((TileEntityPiston) world.getTileEntity(1, 64, 0)).getStoredBlockID());
        piston.setBlockBoundsBasedOnState(world, 0, 64, 0);
        assertEquals(0.75, piston.getBlockBoundsMaxX());
        // back, with the dirt at rest in front of the head
        world.setBlock(1, 64, 0, Blocks.piston_head, 13, 3);
        world.setBlock(2, 64, 0, Blocks.dirt, 0, 3);
        world.powered = false;
        world.log.clear();
        piston.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(List.of("meta 5 2", "event 1 5"), world.log);
        assertTrue(piston.onBlockEventReceived(world, 0, 64, 0, 1, 5));
        assertSame(Blocks.dirt, ((TileEntityPiston) world.getTileEntity(1, 64, 0)).getStoredBlockID());
        assertSame(piston, ((TileEntityPiston) world.getTileEntity(0, 64, 0)).getStoredBlockID());
        assertSame(Blocks.air, world.getBlock(2, 64, 0));
        assertTrue(world.log.contains("tile.piston.in 0.5"));
    }

    @Test
    void aPistonMovesTwelveBlocksNotThirteen() {
        var piston = new OwnVanillaKinds1710.Piston(false);
        world.setBlock(0, 64, 0, piston, 5, 3);
        for (int x = 1; x <= 12; x++) world.setBlock(x, 64, 0, Blocks.dirt, 0, 3);
        world.powered = true;
        piston.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(List.of("event 0 5"), world.log);
        world.log.clear();
        world.setBlock(13, 64, 0, Blocks.dirt, 0, 3);
        piston.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(List.of(), world.log);
    }

    @Test
    void aPodGrowsOnJungleWoodAndFallsWithoutIt() {
        var pod = new OwnVanillaKinds1710.Pod();
        world.setBlock(0, 64, 0, pod, 0, 3);
        world.setBlock(0, 64, 1, Blocks.log, 3, 3);
        assertTrue(pod.canBlockStay(world, 0, 64, 0));
        for (int i = 0; i < 200; i++) pod.updateTick(world, 0, 64, 0, new Random(i));
        assertEquals(8, world.getBlockMetadata(0, 64, 0));
        assertFalse(pod.canFertilize(world, 0, 64, 0, false));
        pod.setBlockBoundsBasedOnState(world, 0, 64, 0);
        assertEquals(0.25, pod.getBlockBoundsMinX());
        assertEquals(0.1875, pod.getBlockBoundsMinY());
        assertEquals(0.4375, pod.getBlockBoundsMinZ());
        assertEquals(0.9375, pod.getBlockBoundsMaxZ());
        var beans = pod.getDrops(world, 0, 64, 0, 8, 0);
        assertEquals(3, beans.size());
        assertEquals(3, beans.get(0).getItemDamage());
        assertEquals(1, pod.getDrops(world, 0, 64, 0, 4, 0).size());
        world.setBlock(0, 64, 1, Blocks.log, 0, 3);
        pod.onNeighborBlockChange(world, 0, 64, 0, Blocks.air);
        assertEquals(List.of("drop 8"), pod.dropped);
        assertSame(Blocks.air, world.getBlock(0, 64, 0));
    }

    @Test
    void iceMeltsByALightAndDropsNothing() throws Exception {
        var ice = new OwnVanillaKinds1710.Ice();
        ice.setLightOpacity(3);
        assertTrue(ice.getTickRandomly());
        assertEquals(0, ice.quantityDropped(new Random()));
        assertEquals(1, ice.getRenderBlockPass());
        world.setBlock(0, 64, 0, ice, 0, 3);
        world.blockLight = 8;
        ice.updateTick(world, 0, 64, 0, world.rand);
        assertSame(ice, world.getBlock(0, 64, 0));
        world.blockLight = 9;
        ice.updateTick(world, 0, 64, 0, world.rand);
        assertSame(Blocks.water, world.getBlock(0, 64, 0));
        world.setBlock(0, 64, 0, ice, 0, 3);
        var hell = new WorldProviderHell();
        hell.isHellWorld = true;
        provider(hell);
        ice.updateTick(world, 0, 64, 0, world.rand);
        assertSame(Blocks.air, world.getBlock(0, 64, 0));
        assertEquals(List.of(), ice.dropped);
    }

    @Test
    void glassBreaksToNothing() {
        assertEquals(0, new OwnVanillaKinds1710.Pane().quantityDropped(new Random()));
        assertTrue(new OwnVanillaKinds1710.Pane().canSilkHarvest());
    }
}
