package legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.wrappers;

import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidTankProperties;
import org.kylebeep.legacyconnector.v1_12_2.bridge.OldFluidHandlers1122;

/**
 * Forge 1.10: one side of a tile with the old, side-taking {@code IFluidHandler} as the fluid handler capability (1.11 removed both). The layer offers such
 * tiles as the capability itself; this is the same view for mods that wrap a tile on their own.
 */
public class FluidHandlerWrapper implements IFluidHandler {
    protected final legacyconnector.v1_12_2.net.minecraftforge.fluids.IFluidHandler handler;
    protected final EnumFacing side;
    private final IFluidHandler view;

    public FluidHandlerWrapper(legacyconnector.v1_12_2.net.minecraftforge.fluids.IFluidHandler handler, EnumFacing side) {
        this.handler = handler;
        this.side = side;
        this.view = OldFluidHandlers1122.of(handler, side);
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        return view.getTankProperties();
    }

    @Override
    public int fill(FluidStack resource, boolean doFill) {
        return view.fill(resource, doFill);
    }

    @Override
    public FluidStack drain(FluidStack resource, boolean doDrain) {
        return view.drain(resource, doDrain);
    }

    @Override
    public FluidStack drain(int maxDrain, boolean doDrain) {
        return view.drain(maxDrain, doDrain);
    }
}
