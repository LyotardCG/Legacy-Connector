package legacyconnector.v1_12_2.crafttweaker.api.liquid;

import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;

/** The CraftTweaker 4 liquid fields used by translated add-ons. */
public interface ILiquidDefinition {
    String getName();

    /** The Forge {@code Fluid}; null when none of that name exists. */
    default Object getInternal() {
        return FluidRegistry.getFluid(getName());
    }
}
