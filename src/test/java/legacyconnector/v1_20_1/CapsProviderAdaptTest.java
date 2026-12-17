package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.junit.jupiter.api.Test;

/** Forge 1.20.1's fluid templates were capability providers; renamed to NeoForge's handler-only templates they must still provide. */
class CapsProviderAdaptTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final IFluidHandlerItem HANDLER = new IFluidHandlerItem() {
        @Override public ItemStack getContainer() { return ItemStack.EMPTY; }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 1000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack resource, IFluidHandler.FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) { return FluidStack.EMPTY; }
    };

    @Test
    void fluidItemHandlerAnswersTheItemFluidCapabilityWithItself() {
        var provider = Caps1201.asProvider(HANDLER);
        assertTrue(provider.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).isPresent());
        assertSame(HANDLER, provider.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).resolve().orElseThrow());
        assertFalse(provider.getCapability(ForgeCapabilities.ENERGY, null).isPresent());
    }

    @Test
    void aLegacySubclassOfTheStackTemplateAnswersItselfThroughSuper() {
        var handler = new net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack(() -> null, ItemStack.EMPTY, 1000) {};
        // what a legacy subclass's getCapability falls back to ("return super.getCapability(cap, side)")
        assertSame(handler, Caps1201.superGetCapability(handler, ForgeCapabilities.FLUID_HANDLER_ITEM, null).resolve().orElseThrow());
        assertFalse(Caps1201.superGetCapability(handler, ForgeCapabilities.ENERGY, null).isPresent());
    }

    @Test
    void aRealProviderIsKept() {
        var provider = Caps1201.asProvider(HANDLER);
        assertSame(provider, Caps1201.asProvider(provider));
    }

    @Test
    void otherObjectsProvideNothingInsteadOfFailing() {
        assertFalse(Caps1201.asProvider("not a provider").getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM, null).isPresent());
    }
}
