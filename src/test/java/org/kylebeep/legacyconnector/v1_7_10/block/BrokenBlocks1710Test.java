package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.EnchantmentWorld;
import testmod1710.Broken1710;

/** What a mod's ice, glass, bed, torch and leaves inherit from 1.7.10's classes, and what breaking any block does (read from 1.7.10's bytecode). */
class BrokenBlocks1710Test {
    private final Broken1710.Yard yard = new Broken1710.Yard();

    @BeforeAll
    static void boot() {
        GameForTests.entities();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void enterWorld() {
        new EnchantmentWorld("minecraft:silk_touch", "minecraft:fortune").join();
        Broken1710.DROPS.clear();
    }

    @AfterEach
    void leaveWorld() {
        EnchantmentWorld.leave();
    }

    private static Broken1710.Sleeper with(Enchantment enchantment, int level) throws ReflectiveOperationException {
        var player = Broken1710.Sleeper.make(false);
        player.held = new ItemStack(Items.diamond_pickaxe);
        if (enchantment != null) player.held.addEnchantment(enchantment, level);
        return player;
    }

    /** What a mod's drops handler was shown, and what it does with it. */
    public static final class Pickaxe {
        final List<String> shown = new java.util.ArrayList<>();
        boolean takes;

        @legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void drops(legacyconnector.v1_7_10.net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent event) {
            for (ItemStack stack : event.drops) shown.add(stack.getItem() == legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(Blocks.iron_ore) ? "ore" : "other");
            if (!takes) return;
            event.drops.clear();
            event.drops.add(new ItemStack(Items.diamond));
        }
    }

    /** Notes the items that come into it. */
    private static final class Yard extends World {
        final List<net.minecraft.world.item.Item> items = new java.util.ArrayList<>();

        Yard(net.minecraft.world.level.LevelAccessor level) {
            super(level);
        }

        @Override
        public boolean spawnEntityInWorld(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
            return items.add(((legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem) entity).getEntityItem().mcc$modern().getItem());
        }
    }

    private static List<net.minecraft.world.item.Item> droppedBesides(Pickaxe pickaxe) throws ReflectiveOperationException {
        var at = new net.minecraft.core.BlockPos(0, 64, 0);
        var ore = net.minecraft.world.level.block.Blocks.IRON_ORE;
        var level = org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of(at, ore.defaultBlockState())).withWorldData()
                .withDrops(ore, net.minecraft.world.item.Items.RAW_IRON);
        var world = new Yard(level);
        legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(pickaxe);
        try {
            Blocks.iron_ore.dropBlockAsItemWithChance(world, 0, 64, 0, 0, 1.0F, 0);
        } finally {
            legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(pickaxe);
        }
        return world.items;
    }

    @Test
    void whatAModDropsOfTheGamesOreIsShownAsTheOre() throws ReflectiveOperationException {
        var looks = new Pickaxe();
        assertEquals(List.of(net.minecraft.world.item.Items.RAW_IRON), droppedBesides(looks), "nobody changed it: raw metal as the game has it now");
        assertEquals(List.of("ore"), looks.shown);
        var takes = new Pickaxe();
        takes.takes = true;
        assertEquals(List.of(net.minecraft.world.item.Items.DIAMOND), droppedBesides(takes));
        assertEquals(List.of("ore"), takes.shown);
    }

    @Test
    void fortuneAndSilkTouchCount() throws ReflectiveOperationException {
        var ore = new Broken1710.Ore();
        ore.harvestBlock(yard, with(null, 0), 0, 64, 0, 0);
        assertEquals(List.of("coal for a player"), Broken1710.DROPS);
        Broken1710.DROPS.clear();
        ore.harvestBlock(yard, with(Enchantment.fortune, 2), 0, 64, 0, 0);
        assertEquals(List.of("coal for a player", "coal for a player", "coal for a player"), Broken1710.DROPS);
        Broken1710.DROPS.clear();
        ore.harvestBlock(yard, with(Enchantment.silkTouch, 1), 0, 64, 0, 0);
        assertEquals(List.of("itself"), Broken1710.DROPS);
    }

    /** Forge asks {@code canSilkHarvest()} with the metadata set aside: only the base answer looks for a tile entity. */
    @Test
    void aMachineDecidesItselfWhetherItIsTakenWhole() {
        assertTrue(new Broken1710.Machine(true).canSilkHarvest(yard, null, 0, 64, 0, 1));
        assertFalse(new Broken1710.Machine(false).canSilkHarvest(yard, null, 0, 64, 0, 1));
        assertTrue(new Broken1710.Machine(false).canSilkHarvest(yard, null, 0, 64, 0, 0));
    }

    @Test
    void iceLeavesWater() throws ReflectiveOperationException {
        var ice = new Broken1710.Ice();
        var miner = with(null, 0);
        ice.harvestBlock(yard, miner, 0, 64, 0, 0);
        assertEquals(0.025F, miner.exhaustion, "once");
        assertEquals(List.of(), Broken1710.DROPS);
        assertSame(Blocks.flowing_water, yard.getBlock(0, 64, 0));
        yard.setBlock(3, 63, 0, Blocks.air, 0, 3); // nothing below
        yard.setBlock(3, 64, 0, Blocks.air, 0, 3);
        ice.harvestBlock(yard, with(null, 0), 3, 64, 0, 0);
        assertSame(Blocks.air, yard.getBlock(3, 64, 0));
        yard.setBlock(6, 64, 0, Blocks.air, 0, 3);
        ice.harvestBlock(yard, with(Enchantment.silkTouch, 1), 6, 64, 0, 0);
        assertEquals(List.of("itself"), Broken1710.DROPS);
        assertSame(Blocks.air, yard.getBlock(6, 64, 0));
    }

    @Test
    void iceMeltsBesideALamp() {
        var ice = new Broken1710.Ice();
        yard.setBlock(0, 64, 0, ice, 0, 3);
        yard.light = 11 - ice.getLightOpacity();
        ice.updateTick(yard, 0, 64, 0, new Random(1));
        assertSame(ice, yard.getBlock(0, 64, 0));
        yard.light++;
        ice.updateTick(yard, 0, 64, 0, new Random(1));
        assertSame(Blocks.water, yard.getBlock(0, 64, 0));
        World.mcc$get$provider(yard).isHellWorld = true;
        yard.setBlock(0, 64, 0, ice, 0, 3);
        ice.updateTick(yard, 0, 64, 0, new Random(1));
        assertSame(Blocks.air, yard.getBlock(0, 64, 0));
        assertEquals(1, ice.getRenderBlockPass());
        assertEquals(0, ice.getMobilityFlag());
    }

    @Test
    void glassIsGone() throws ReflectiveOperationException {
        var glass = new Broken1710.Glass();
        glass.harvestBlock(yard, with(null, 0), 0, 64, 0, 0);
        assertEquals(List.of(), Broken1710.DROPS);
        assertFalse(glass.renderAsNormalBlock());
        assertEquals(0, glass.getRenderBlockPass());
        assertTrue(glass.canSilkHarvest(yard, null, 0, 64, 0, 0));
    }

    /** A bed facing south: the foot at z 0, the head at z 1. */
    private Block bed() {
        var bed = new Broken1710.Bed();
        yard.setBlock(0, 64, 0, bed, 0, 3);
        yard.setBlock(0, 64, 1, bed, 8, 3);
        return bed;
    }

    @Test
    void halfABedGoes() {
        var bed = bed();
        bed.onNeighborBlockChange(yard, 0, 64, 0, bed);
        bed.onNeighborBlockChange(yard, 0, 64, 1, bed);
        assertSame(bed, yard.getBlock(0, 64, 0));
        assertSame(bed, yard.getBlock(0, 64, 1));
        yard.setBlock(0, 64, 1, Blocks.air, 0, 3);
        bed.onNeighborBlockChange(yard, 0, 64, 0, bed);
        assertSame(Blocks.air, yard.getBlock(0, 64, 0));
        assertEquals(List.of("bed"), Broken1710.DROPS);
        bed();
        yard.setBlock(0, 64, 0, Blocks.air, 0, 3);
        bed.onNeighborBlockChange(yard, 0, 64, 1, bed);
        assertEquals(List.of("bed"), Broken1710.DROPS, "the head leaves nothing");
    }

    @Test
    void creativeTakesBothHalves() throws ReflectiveOperationException {
        var bed = bed();
        bed.onBlockHarvested(yard, 0, 64, 1, 8, Broken1710.Sleeper.make(false));
        assertSame(bed, yard.getBlock(0, 64, 0));
        bed.onBlockHarvested(yard, 0, 64, 1, 8, Broken1710.Sleeper.make(true));
        assertSame(Blocks.air, yard.getBlock(0, 64, 0));
    }

    @Test
    void aClickOnTheFootSleepsInTheHead() throws ReflectiveOperationException {
        var bed = bed();
        var player = Broken1710.Sleeper.make(false);
        assertTrue(bed.onBlockActivated(yard, 0, 64, 0, player, 1, 0, 0, 0));
        assertEquals(1, player.slept.posZ);
        assertEquals(12, yard.getBlockMetadata(0, 64, 1), "occupied");
        // nobody lies in it: the mark is taken off again
        player.answer = EntityPlayer.EnumStatus.NOT_POSSIBLE_NOW;
        bed.onBlockActivated(yard, 0, 64, 1, player, 1, 0, 0, 0);
        assertEquals(8, yard.getBlockMetadata(0, 64, 1));
        player.answer = EntityPlayer.EnumStatus.NOT_SAFE;
        bed.onBlockActivated(yard, 0, 64, 1, player, 1, 0, 0, 0);
        assertEquals(List.of("tile.bed.noSleep", "tile.bed.notSafe"), player.told);
    }

    @Test
    void whereNobodyRespawnsItBlowsUp() throws ReflectiveOperationException {
        var bed = bed();
        World.mcc$get$provider(yard).dimensionId = -1;
        var player = Broken1710.Sleeper.make(false);
        assertTrue(bed.onBlockActivated(yard, 0, 64, 1, player, 1, 0, 0, 0));
        assertNull(player.slept);
        assertEquals(1, yard.blasts.size());
        assertTrue(yard.blasts.get(0).endsWith(" 5.0 true true"), yard.blasts.get(0));
        assertSame(Blocks.air, yard.getBlock(0, 64, 1));
    }

    @Test
    void torchesSmokeAndBurn() {
        var torch = new Broken1710.Torch();
        double[][] tips = {{0.5, 0.7, 0.5}, {0.23, 0.92, 0.5}, {0.77, 0.92, 0.5}, {0.5, 0.92, 0.23}, {0.5, 0.92, 0.77}, {0.5, 0.7, 0.5}};
        for (int meta = 0; meta < tips.length; meta++) {
            yard.particles.clear();
            yard.places.clear();
            yard.metas.put(List.of(0, 64, 0), meta);
            torch.randomDisplayTick(yard, 0, 64, 0, new Random(1));
            assertEquals(List.of("smoke", "flame"), yard.particles);
            assertArrayEquals(new double[] {tips[meta][0], 64 + tips[meta][1], tips[meta][2]}, yard.places.get(0), 1e-5, "metadata " + meta);
        }
    }

    @Test
    void aRedstoneTorchGlowsWhileLit() {
        new Broken1710.RedTorch(false).randomDisplayTick(yard, 0, 64, 0, new Random(1));
        assertEquals(List.of(), yard.particles);
        new Broken1710.RedTorch(true).randomDisplayTick(yard, 0, 64, 0, new Random(1));
        assertEquals(List.of("reddust"), yard.particles);
        assertArrayEquals(new double[] {0.5, 64.7, 0.5}, yard.places.get(0), 0.1);
    }

    @Test
    void leavesDripInTheRain() {
        var leaves = new Broken1710.Leaves();
        yard.setBlock(0, 63, 0, Blocks.air, 0, 3);
        for (int i = 0; i < 200; i++) leaves.randomDisplayTick(yard, 0, 64, 0, yard.rand);
        assertEquals(List.of(), yard.particles);
        yard.rain = true;
        for (int i = 0; i < 200; i++) leaves.randomDisplayTick(yard, 5, 64, 0, yard.rand);
        assertEquals(List.of(), yard.particles, "stone below");
        for (int i = 0; i < 2000; i++) leaves.randomDisplayTick(yard, 0, 64, 0, yard.rand);
        assertTrue(yard.particles.size() > 60 && yard.particles.size() < 260, "one in 15: " + yard.particles.size());
        assertEquals("dripWater", yard.particles.get(0));
    }
}
