package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockMagma;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.BlockFluidClassic;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.PlainKinds1122;

/** Blocks of vanilla kinds show the particles and give the light 1.12.2's classes gave them. */
class VanillaKindParticles1122Test {
    private static final BlockPos POS = new BlockPos(0, 64, 0);
    private PlainKinds1122.Notes world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void notes() throws Exception {
        world = Allocated.of(PlainKinds1122.Notes.class).reset();
    }

    @Test
    void theHostAsksBlocksOfVanillaKindsForParticles() {
        assertTrue(Legacy1122BlockCore.overrides(new PlainKinds1122.Torch(), "randomDisplayTick", IBlockState.class, World.class, BlockPos.class, Random.class));
    }

    @Test
    void aTorchBurnsAtItsTip() {
        var torch = new PlainKinds1122.Torch();
        torch.randomDisplayTick(torch.getDefaultState().withProperty(PlainKinds1122.Torch.FACING, EnumFacing.EAST), world, POS, new Random(1));
        assertEquals(List.of("SMOKE_NORMAL 0.23 64.92 0.50", "FLAME 0.23 64.92 0.50"), world.log);
        world.log.clear();
        torch.randomDisplayTick(torch.getDefaultState().withProperty(PlainKinds1122.Torch.FACING, EnumFacing.UP), world, POS, new Random(1));
        assertEquals(List.of("SMOKE_NORMAL 0.50 64.70 0.50", "FLAME 0.50 64.70 0.50"), world.log);
    }

    @Test
    void onlyABurningFurnaceSmokes() {
        var cold = new PlainKinds1122.Oven(false);
        cold.randomDisplayTick(cold.getDefaultState(), world, POS, new Random(1));
        assertTrue(world.log.isEmpty());
        var lit = new PlainKinds1122.Oven(true);
        lit.randomDisplayTick(lit.getDefaultState().withProperty(PlainKinds1122.Oven.FACING, EnumFacing.WEST), world, POS, new Random(1));
        var drawn = world.log.stream().filter(s -> !s.equals("sound")).toList();
        assertEquals(2, drawn.size());
        assertTrue(drawn.get(0).startsWith("SMOKE_NORMAL -0.02 64."), drawn.toString());
    }

    @Test
    void aHangingFallingBlockTricklesDust() {
        var dune = new PlainKinds1122.Dune();
        var random = new Random(3);
        for (int i = 0; i < 320; i++) dune.randomDisplayTick(dune.getDefaultState(), world, POS, random);
        assertTrue(world.log.size() > 5 && world.log.size() < 50, "one in sixteen: " + world.log.size());
        assertTrue(world.log.get(0).startsWith("FALLING_DUST "));
        world.log.clear();
        world.put(POS.down(), Blocks.STONE.getDefaultState());
        for (int i = 0; i < 320; i++) dune.randomDisplayTick(dune.getDefaultState(), world, POS, random);
        assertTrue(world.log.isEmpty(), "it stands on stone");
    }

    @Test
    void aGlowingFluidDimsAsItFlows() {
        var block = new BlockFluidClassic(new Fluid("glow", new ResourceLocation("test", "a"), new ResourceLocation("test", "b")).setLuminosity(15), Material.WATER);
        world.put(POS, block.getDefaultState());
        assertEquals(15, block.getLightValue(block.getDefaultState(), world, POS));
        var low = block.getStateFromMeta(6);
        world.put(POS, low);
        assertEquals(3, block.getLightValue(low, world, POS));
        assertTrue(Legacy1122BlockCore.positionalLight(block));
        var dull = new BlockFluidClassic(new Fluid("dull", new ResourceLocation("test", "a"), new ResourceLocation("test", "b")), Material.WATER);
        assertFalse(Legacy1122BlockCore.positionalLight(dull));
    }

    @Test
    void magmaIsDrawnInFullLight() {
        assertEquals(15728880, new BlockMagma().getPackedLightmapCoords(null, null, null));
    }
}
