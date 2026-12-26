package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A Forge fluid stack subclass reaches Forge's {@code FluidStack.fluidDelegate} (a {@code Holder.Reference<Fluid>}) by reflection and calls Forge's
 * protected {@code updateEmpty()}. The lookup answers NeoForge's {@code fluid} field: a holder written through it becomes the fluid, a read gives the
 * fluid's holder back (only for the copy handed out under the Forge name), and {@code updateEmpty} has nothing to refresh.
 */
class FluidDelegate1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theForgeDelegateFieldWritesAndReadsHolders() throws ReflectiveOperationException {
        Field delegate = Early1201.classGetDeclaredField(FluidStack.class, "fluidDelegate");
        delegate.setAccessible(true);
        FluidStack stack = new FluidStack(Fluids.WATER, 1000);
        Early1201.fieldSet(delegate, stack, Fluids.LAVA.builtInRegistryHolder());
        assertSame(Fluids.LAVA, stack.getFluid());
        assertSame(Fluids.LAVA.builtInRegistryHolder(), Early1201.fieldGet(delegate, stack));
        // the same field asked for under its own name keeps answering the fluid
        Field fluid = FluidStack.class.getDeclaredField("fluid");
        fluid.setAccessible(true);
        assertSame(Fluids.LAVA, Early1201.fieldGet(fluid, stack));
    }

    @Test
    void updateEmptyHasNothingToRefresh() {
        FluidStack stack = new FluidStack(Fluids.WATER, 1000);
        ForgeApiTail1201.fluidUpdateEmpty(stack);
        assertFalse(stack.isEmpty());
        stack.setAmount(0);
        ForgeApiTail1201.fluidUpdateEmpty(stack);
        assertTrue(stack.isEmpty());
    }
}
