package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidTank;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A modern tank finds the fluid handler of a 1.12.2 item where Forge's own {@code FluidUtil} asked for it. */
class ItemFluid1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static final class Container extends Item {
        private final java.util.function.Function<ItemStack, ICapabilityProvider> provider;

        Container(java.util.function.Function<ItemStack, ICapabilityProvider> provider) {
            this.provider = provider;
        }

        @Override
        public ICapabilityProvider initCapabilities(ItemStack stack, NBTTagCompound nbt) {
            return provider.apply(stack);
        }
    }

    private static ItemStack of(java.util.function.Function<ItemStack, ICapabilityProvider> provider) {
        return new ItemStack(new Container(provider));
    }

    @Test
    void forgesTemplateIsFound() {
        var stack = of(s -> new FluidHandlerItemStack(s, 2000));
        assertNull(stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null), "the template answers the item capability only");
        assertSame(FluidHandlerItemStack.class, FluidBridge1122.handlerOf(stack).getClass());
    }

    @Test
    void anItemThatAnswersTheBlocksCapabilityIsStillFound() {
        var tank = new FluidTank(1000);
        var stack = of(s -> new ICapabilityProvider() {
            @Override
            public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
                return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
                return hasCapability(capability, facing) ? (T) tank : null;
            }
        });
        assertSame(tank, FluidBridge1122.handlerOf(stack));
        var modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
        assertSame(modern, FluidBridge1122.containerAfter(tank, modern));
    }

    @Test
    void anItemWithoutFluidHasNone() {
        assertNull(FluidBridge1122.handlerOf(new ItemStack(Items.STICK)));
    }

    @Test
    void aSwappedContainerIsHandedBack() {
        class Swap extends FluidHandlerItemStack.SwapEmpty {
            Swap(ItemStack full) {
                super(full, new ItemStack(Items.BOWL), 1000);
            }

            void empty() {
                setContainerToEmpty();
            }
        }
        var modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
        var view = Stacks1122.view(modern);
        view.setTagCompound(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound()); // a container that was filled has one
        var swap = new Swap(view);
        assertSame(modern, FluidBridge1122.containerAfter(swap, modern), "nothing was swapped");
        swap.empty();
        var after = FluidBridge1122.containerAfter(swap, modern);
        assertNotNull(after);
        assertEquals(net.minecraft.world.item.Items.BOWL, after.getItem());
        assertEquals(1, after.getCount());
    }
}
