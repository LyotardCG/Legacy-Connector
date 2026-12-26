package legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.templates;

import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidTankInfo;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.IFluidTank;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidTankProperties;

/** Takes any amount of any fluid and destroys it; there is never anything to drain. */
public class VoidFluidHandler implements IFluidHandler, IFluidTank {
    /** Forge's constant is an {@link EmptyFluidHandler}, which takes nothing; kept, since mods link to this type. */
    public static final EmptyFluidHandler INSTANCE = new EmptyFluidHandler();

    @Override
    public IFluidTankProperties[] getTankProperties() {
        return EmptyFluidHandler.EMPTY_TANK_PROPERTIES_ARRAY;
    }

    @Override
    public FluidStack getFluid() {
        return null;
    }

    @Override
    public int getFluidAmount() {
        return 0;
    }

    @Override
    public int getCapacity() {
        return Integer.MAX_VALUE;
    }

    @Override
    public FluidTankInfo getInfo() {
        return EmptyFluidHandler.EMPTY_TANK_INFO;
    }

    @Override
    public int fill(FluidStack resource, boolean doFill) {
        return resource.amount;
    }

    @Override
    public FluidStack drain(FluidStack resource, boolean doDrain) {
        return null;
    }

    @Override
    public FluidStack drain(int maxDrain, boolean doDrain) {
        return null;
    }
}
