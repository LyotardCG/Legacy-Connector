package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidTank;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidUtil;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_10_2.bridge.Redirects1102;

/** {@code FluidUtil.getFluidHandler(stack)} works on the given stack; the methods that move fluid leave it alone and answer the result. */
class FluidHandlerOfStack1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static final class Cell extends Item {
        @Override
        public ICapabilityProvider initCapabilities(ItemStack stack, NBTTagCompound nbt) {
            return new FluidHandlerItemStack(stack, 2000);
        }
    }

    private static ItemStack cell(int count) {
        return new ItemStack(new Cell(), count);
    }

    private static FluidStack water(int amount) {
        return new FluidStack(FluidRegistry.WATER, amount);
    }

    private static int held(ItemStack stack) {
        var fluid = FluidUtil.getFluidContained(stack);
        return fluid == null ? 0 : fluid.amount;
    }

    @Test
    void whatTheHandlerDoesIsOnTheGivenStack() {
        var cell = cell(1);
        assertEquals(1500, FluidUtil.getFluidHandler(cell).fill(water(1500), true));
        assertEquals(1500, held(cell));
        assertSame(cell, FluidUtil.getFluidHandler(cell).getContainer());
        assertEquals(500, FluidUtil.getFluidHandler(cell).drain(500, true).amount);
        assertEquals(1000, held(cell));
    }

    /** The tag stays when the fluid goes: a mod's cell asks it whether it is empty right after. */
    @Test
    void anEmptiedContainerKeepsItsTag() {
        var cell = cell(1);
        FluidUtil.getFluidHandler(cell).fill(water(500), true);
        assertEquals(500, FluidUtil.getFluidHandler(cell).drain(500, true).amount);
        assertTrue(cell.getTagCompound().isEmpty());
        assertEquals(0, held(cell));
    }

    @Test
    void aStackOfSeveralTakesNothing() {
        assertEquals(0, FluidUtil.getFluidHandler(cell(3)).fill(water(1000), true));
        assertEquals(0, FluidUtil.getFluidHandler(new ItemStack(Items.BUCKET, 3)).fill(water(1000), true));
    }

    @Test
    void aBucketRemembersWhatItBecame() {
        var bucket = new ItemStack(Items.WATER_BUCKET);
        assertEquals(1000, FluidUtil.getFluidHandler(bucket).drain(1000, true).amount);
        assertEquals(Items.BUCKET, FluidUtil.getFluidHandler(bucket).getContainer().getItem());
        assertNull(FluidUtil.getFluidHandler(bucket).drain(1000, true), "drained once");
        assertEquals(Items.WATER_BUCKET, bucket.getItem(), "the caller puts the container in its place");
    }

    @Test
    void movingFluidChangesTheResultNotTheContainer() {
        var tank = new FluidTank(water(3000), 8000);
        var cells = cell(4);
        var filled = FluidUtil.tryFillContainer(cells, tank, Integer.MAX_VALUE, null, true);
        assertTrue(filled.isSuccess());
        assertEquals(1000, tank.getFluidAmount());
        assertEquals(1, filled.getResult().getCount());
        assertEquals(2000, held(filled.getResult()));
        assertEquals(4, cells.getCount());
        assertEquals(0, held(cells));

        var emptied = FluidUtil.tryEmptyContainer(filled.getResult(), tank, Integer.MAX_VALUE, null, true);
        assertEquals(3000, tank.getFluidAmount());
        assertEquals(0, held(emptied.getResult()));
        assertEquals(2000, held(filled.getResult()));

        FluidUtil.tryFillContainer(cells, tank, Integer.MAX_VALUE, null, false);
        assertEquals(3000, tank.getFluidAmount(), "simulated");
        assertEquals(0, held(cells));
    }

    /** 1.10.2's handler puts the changed container into the stack itself: once. */
    @Test
    void theOlderVersionsHandlerFillsOnce() {
        var bucket = new ItemStack(Items.BUCKET);
        assertEquals(1000, Redirects1102.fluidHandlerOf(bucket).fill(water(1000), true));
        assertEquals(Items.WATER_BUCKET, bucket.getItem());
        assertEquals(1, bucket.getCount());
        assertEquals(0, Redirects1102.fluidHandlerOf(bucket).fill(water(1000), true));
        assertEquals(1000, Redirects1102.fluidHandlerOf(bucket).drain(1000, true).amount);
        assertEquals(Items.BUCKET, bucket.getItem());

        var cell = cell(1); // the handler changes the stack it has: that is a copy, or the change would come twice
        Redirects1102.fluidHandlerOf(cell).fill(water(700), false);
        assertEquals(0, held(cell));
    }

    @Test
    void anItemWithoutFluidHasNoHandler() {
        assertNull(FluidUtil.getFluidHandler(new ItemStack(Items.STICK)));
        assertNull(FluidUtil.getFluidHandler(ItemStack.EMPTY));
        assertNull(FluidUtil.getFluidContained(ItemStack.EMPTY));
    }
}
