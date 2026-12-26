package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.stats.Achievement;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.BlockFluidClassic;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;
import testmod1710.PlainKinds1710;

/** Blocks of vanilla kinds show the particles and give the light 1.7.10's classes gave them. */
class VanillaKindParticles1710Test {
    private GridWorld1710 world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
    }

    @Test
    void theHostAsksBlocksOfVanillaKindsForParticles() {
        assertTrue(LegacyBlockCore.showsParticles(new PlainKinds1710.Torch()));
        assertTrue(LegacyBlockCore.showsParticles(new PlainKinds1710.Leaves()));
        assertFalse(LegacyBlockCore.showsParticles(new PlainKinds1710.Plain()));
    }

    @Test
    void aTorchBurnsAtItsTip() {
        var torch = new PlainKinds1710.Torch();
        world.setBlock(0, 64, 0, torch, 5, 3);
        torch.randomDisplayTick(world, 0, 64, 0, new Random(1));
        assertEquals(List.of("smoke 0.50 64.70 0.50", "flame 0.50 64.70 0.50"), world.log);
        world.log.clear();
        world.setBlock(0, 64, 0, torch, 1, 3);
        torch.randomDisplayTick(world, 0, 64, 0, new Random(1));
        assertEquals(List.of("smoke 0.23 64.92 0.50", "flame 0.23 64.92 0.50"), world.log);
    }

    @Test
    void onlyABurningFurnaceSmokes() {
        world.setBlock(0, 64, 0, Blocks.stone, 4, 3);
        new PlainKinds1710.Oven(false).randomDisplayTick(world, 0, 64, 0, new Random(1));
        assertTrue(world.log.isEmpty());
        new PlainKinds1710.Oven(true).randomDisplayTick(world, 0, 64, 0, new Random(1));
        assertEquals(2, world.log.size());
        assertTrue(world.log.get(0).startsWith("smoke -0.02 64."), world.log.toString());
    }

    @Test
    void leavesDripOnlyInTheRain() {
        var leaves = new PlainKinds1710.Leaves();
        var random = new Random(3);
        for (int i = 0; i < 300; i++) leaves.randomDisplayTick(world, 0, 64, 0, random);
        assertTrue(world.log.isEmpty());
        world.raining = true;
        for (int i = 0; i < 300; i++) leaves.randomDisplayTick(world, 0, 64, 0, random);
        assertTrue(world.log.size() > 5 && world.log.size() < 50, "one in fifteen: " + world.log.size());
        assertTrue(world.log.get(0).startsWith("dripWater "));
        world.log.clear();
        world.setBlock(0, 63, 0, Blocks.stone);
        for (int i = 0; i < 300; i++) leaves.randomDisplayTick(world, 0, 64, 0, random);
        assertTrue(world.log.isEmpty(), "they lie on stone");
    }

    @Test
    void aPortalDrawsFourParticlesAcrossItsSheet() {
        var gate = new PlainKinds1710.Gate();
        for (int x = -1; x <= 1; x++) world.setBlock(x, 64, 0, gate, 1, 3);
        gate.randomDisplayTick(world, 0, 64, 0, new Random(5));
        var drawn = world.log.stream().filter(s -> s.startsWith("portal ")).toList();
        assertEquals(4, drawn.size());
        for (String s : drawn) assertTrue(s.endsWith(" 0.25") || s.endsWith(" 0.75"), s);
    }

    @Test
    void aGlowingFluidDimsAsItFlows() {
        var block = new BlockFluidClassic(new Fluid("glow").setLuminosity(15), Material.water);
        world.setBlock(0, 64, 0, block, 0, 3);
        assertEquals(13, block.getLightValue(world, 0, 64, 0));
        world.setBlock(0, 64, 0, block, 6, 3);
        assertEquals(1, block.getLightValue(world, 0, 64, 0));
        assertEquals(0, new BlockFluidClassic(new Fluid("dull"), Material.water).getLightValue(world, 0, 64, 0));
    }

    @Test
    void achievementNamesAreColoured() {
        var plain = new Achievement("a", "a", 0, 0, Blocks.stone, null);
        assertEquals(EnumChatFormatting.GREEN, plain.getStatName().getChatStyle().getColor());
        assertEquals(EnumChatFormatting.DARK_PURPLE, new Achievement("b", "b", 0, 0, Blocks.stone, null).setSpecial().getStatName().getChatStyle().getColor());
    }
}
