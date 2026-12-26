package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockButton;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTorch;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.BlockFluidFinite;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Trodden1122;

/** What a mod's block inherits from 1.12.2's: falls, arrows, boats and particles (read from 1.12.2's bytecode). */
class TroddenBlocks1122Test {
    private static final BlockPos AT = new BlockPos(0, 64, 0);
    private final Trodden1122.Yard yard = new Trodden1122.Yard();

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The damage of a fall comes from {@code Block.onFallenUpon}: a block that softens it calls the base method with less. */
    @Test
    void aFallHurtsAsMuchAsTheBlockSays() throws ReflectiveOperationException {
        var faller = Trodden1122.Faller.make();
        new Trodden1122.Pillow().onFallenUpon(yard, AT, faller, 8.0F);
        new Trodden1122.Bed().onFallenUpon(yard, AT, faller, 8.0F);
        assertEquals(List.of("2.0 x1.0", "4.0 x1.0"), faller.falls);
    }

    @Test
    void aBedBounces() throws ReflectiveOperationException {
        var bed = new Trodden1122.Bed();
        var faller = Trodden1122.Faller.make();
        Entity.mcc$set$motionY(faller, -1.0);
        bed.onLanded(yard, faller);
        assertEquals(0.6600000262260437 * 0.8, Entity.mcc$get$motionY(faller), 1e-9);
        faller.sneaks = true;
        bed.onLanded(yard, faller);
        assertEquals(0.0, Entity.mcc$get$motionY(faller));
    }

    @Test
    void farmlandIsTrampled() throws ReflectiveOperationException {
        var farmland = new Trodden1122.Farmland();
        yard.states.put(AT, farmland.getDefaultState());
        var faller = Trodden1122.Faller.make();
        farmland.onFallenUpon(yard, AT, faller, 3.0F);
        assertSame(farmland, yard.getBlockState(AT).getBlock());
        faller.tramples = true;
        farmland.onFallenUpon(yard, AT, faller, 3.0F);
        assertSame(Blocks.DIRT, yard.getBlockState(AT).getBlock());
        assertEquals(List.of("3.0 x1.0", "3.0 x1.0"), faller.falls);
    }

    @Test
    void aBoatBreaksALilyPad() throws ReflectiveOperationException {
        var pad = new Trodden1122.LilyPad();
        var boat = Allocated.of(Trodden1122.Boat.class);
        var faller = Trodden1122.Faller.make();
        var boxes = new ArrayList<AxisAlignedBB>();
        var around = new AxisAlignedBB(0, 64, 0, 1, 65, 1);
        pad.addCollisionBoxToList(pad.getDefaultState(), yard, AT, around, boxes, boat, false);
        assertEquals(0, boxes.size());
        pad.addCollisionBoxToList(pad.getDefaultState(), yard, AT, around, boxes, faller, false);
        assertEquals(1, boxes.size());
        pad.onEntityCollision(yard, AT, pad.getDefaultState(), faller);
        assertEquals(List.of(), yard.done);
        pad.onEntityCollision(yard, AT, pad.getDefaultState(), boat);
        assertEquals(List.of("destroyed true"), yard.done);
    }

    @Test
    void aBurningArrowLightsTnt() throws ReflectiveOperationException {
        var tnt = new Trodden1122.Tnt();
        yard.states.put(AT, tnt.getDefaultState());
        tnt.onEntityCollision(yard, AT, tnt.getDefaultState(), Trodden1122.Arrow.make(false));
        assertEquals(List.of(), tnt.lit);
        tnt.onEntityCollision(yard, AT, tnt.getDefaultState(), Trodden1122.Arrow.make(true));
        assertEquals(List.of("explode=true"), tnt.lit);
        assertSame(Material.AIR, yard.getBlockState(AT).getMaterial());
    }

    @Test
    void anArrowHoldsAWoodenButton() throws ReflectiveOperationException {
        var arrow = Trodden1122.Arrow.make(false);
        yard.entities.add(arrow);
        var stone = new Trodden1122.Button(false);
        stone.onEntityCollision(yard, AT, stone.getDefaultState(), arrow);
        assertEquals(List.of(), stone.sounds);
        var wood = new Trodden1122.Button(true);
        wood.onEntityCollision(yard, AT, wood.getDefaultState(), arrow);
        IBlockState down = yard.getBlockState(AT);
        assertTrue(down.getValue(BlockButton.POWERED));
        wood.updateTick(yard, AT, down, new Random(1));
        assertTrue(yard.getBlockState(AT).getValue(BlockButton.POWERED), "as long as the arrow sticks in it");
        assertEquals(List.of("again in 30", "again in 30"), yard.done);
        yard.entities.clear();
        wood.updateTick(yard, AT, down, new Random(1));
        assertFalse(yard.getBlockState(AT).getValue(BlockButton.POWERED));
        assertEquals(List.of("click", "release"), wood.sounds);
    }

    @Test
    void torchesSmokeAndBurn() {
        var torch = new Trodden1122.Torch();
        torch.randomDisplayTick(torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.UP), yard, AT, new Random(1));
        torch.randomDisplayTick(torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.EAST), yard, AT, new Random(1));
        assertEquals(List.of(EnumParticleTypes.SMOKE_NORMAL, EnumParticleTypes.FLAME, EnumParticleTypes.SMOKE_NORMAL, EnumParticleTypes.FLAME), yard.particles);
        assertArrayEquals(new double[] {0.5, 64.7, 0.5}, yard.places.get(0), 1e-9);
        assertArrayEquals(new double[] {0.23, 64.92, 0.5}, yard.places.get(2), 1e-9);
        yard.particles.clear();
        var dark = new Trodden1122.RedTorch(false);
        dark.randomDisplayTick(dark.getDefaultState(), yard, AT, new Random(1));
        assertEquals(List.of(), yard.particles);
        var lit = new Trodden1122.RedTorch(true);
        lit.randomDisplayTick(lit.getDefaultState(), yard, AT, new Random(1));
        assertEquals(List.of(EnumParticleTypes.REDSTONE), yard.particles);
    }

    private int of(EnumParticleTypes type) {
        int n = (int) yard.particles.stream().filter(p -> p == type).count();
        yard.particles.clear();
        return n;
    }

    @Test
    void sandShedsDustAndLeavesDrip() {
        var random = new Random(7);
        var sand = new Trodden1122.Sand();
        var leaves = new Trodden1122.Leaves();
        yard.rain = true;
        for (int i = 0; i < 1600; i++) sand.randomDisplayTick(sand.getDefaultState(), yard, AT, random);
        for (int i = 0; i < 1500; i++) leaves.randomDisplayTick(leaves.getDefaultState(), yard, AT, random);
        assertEquals(List.of(), yard.particles, "stone below");
        yard.states.put(AT.down(), Blocks.AIR.getDefaultState());
        for (int i = 0; i < 1600; i++) sand.randomDisplayTick(sand.getDefaultState(), yard, AT, random);
        assertEquals(100, of(EnumParticleTypes.FALLING_DUST), 40);
        for (int i = 0; i < 1500; i++) leaves.randomDisplayTick(leaves.getDefaultState(), yard, AT, random);
        assertEquals(100, of(EnumParticleTypes.DRIP_WATER), 40);
        yard.rain = false;
        for (int i = 0; i < 1500; i++) leaves.randomDisplayTick(leaves.getDefaultState(), yard, AT, random);
        assertEquals(0, of(EnumParticleTypes.DRIP_WATER));
    }

    @Test
    void fireSmokesOnTheGround() {
        var fire = new Trodden1122.Fire();
        var random = new Random(3) {
            @Override
            public int nextInt(int bound) {
                return 1; // no crackling: the sound needs a game
            }
        };
        fire.randomDisplayTick(fire.getDefaultState(), yard, AT, random);
        assertEquals(3, of(EnumParticleTypes.SMOKE_LARGE));
        for (double[] at : yard.places) assertTrue(at[1] >= 64.5 && at[1] <= 65, "above the ground: " + at[1]);
    }

    /** 1000 fills the block; less gives whole levels, on top of what is there. */
    @Test
    void aFiniteFluidIsPlacedByLevels() {
        var honey = new BlockFluidFinite(new Fluid("placedhoney", null, null), Material.WATER);
        int full = honey.getMaxRenderHeightMeta() + 1;
        float level = 1000F / full;
        yard.states.put(AT, Blocks.AIR.getDefaultState());
        var fluid = new FluidStack(honey.getFluid(), 1000);
        assertEquals(1000, honey.place(yard, AT, fluid, false));
        assertSame(Material.AIR, yard.getBlockState(AT).getMaterial());
        fluid.amount = (int) (3 * level) + 1;
        assertEquals((int) (3 * level), honey.place(yard, AT, fluid, true));
        assertEquals(2, yard.getBlockState(AT).getValue(BlockFluidFinite.LEVEL));
        fluid.amount = 1000;
        assertEquals((int) ((full - 3) * level), honey.place(yard, AT, fluid, true));
        assertEquals(full - 1, yard.getBlockState(AT).getValue(BlockFluidFinite.LEVEL));
        fluid.amount = (int) level - 1;
        yard.states.put(AT, Blocks.AIR.getDefaultState());
        assertEquals(0, honey.place(yard, AT, fluid, true));
    }
}
